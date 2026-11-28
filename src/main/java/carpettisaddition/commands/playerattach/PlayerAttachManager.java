/*
 * This file is part of the Carpet TIS Addition project, licensed under the
 * GNU Lesser General Public License v3.0
 *
 * Copyright (C) 2026  Fallen_Breath and contributors
 *
 * Carpet TIS Addition is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Carpet TIS Addition is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Carpet TIS Addition.  If not, see <https://www.gnu.org/licenses/>.
 */

package carpettisaddition.commands.playerattach;

import carpettisaddition.CarpetTISAdditionServer;
import carpettisaddition.commands.playerattach.interfaces.ServerGamePacketListenerImplWithPlayerAttach;
import carpettisaddition.mixins.network.ServerPlayNetworkHandlerAccessor;
import carpettisaddition.utils.PlayerUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

public final class PlayerAttachManager
{
	private static final PlayerAttachManager INSTANCE = new PlayerAttachManager();

	private final Map<ServerGamePacketListenerImpl, PlayerAttachSession> sessionsByConnection = Collections.synchronizedMap(new IdentityHashMap<>());
	private final Map<ServerPlayer, PlayerAttachSession> sessionsByPlayer = Collections.synchronizedMap(new IdentityHashMap<>());
	private final Map<MinecraftServer, Deque<Runnable>> pendingRequests = new IdentityHashMap<>();
	private final Set<ServerPlayer> reservedPlayers = Collections.newSetFromMap(new IdentityHashMap<>());

	private PlayerAttachManager()
	{
	}

	public static PlayerAttachManager getInstance()
	{
		return INSTANCE;
	}

	public enum AttachmentRequestResult
	{
		ATTACHED, CANCELLED
	}

	/**
	 * Reference: {@link net.minecraft.client.player.LocalPlayer#tick} and {@link Mob#isControlledByLocalInstance}
	 */
	public boolean isDrivingVehicle(ServerPlayer player)
	{
		Entity vehicle = player.getRootVehicle();
		//#if MC >= 1.19.4
		//$$ return vehicle != player && vehicle.getControllingPassenger() == player;
		//#else
		return vehicle != player && vehicle.getControllingPassenger() == player && (!(vehicle instanceof Mob) || ((Mob)vehicle).canBeControlledByRider());
		//#endif
	}

	public PlayerAttachCheckResult checkAttachmentState(ServerPlayer originalPlayer, ServerPlayer fakePlayer)
	{
		if (this.findSessionByPlayer(fakePlayer) != null)
		{
			return PlayerAttachCheckResult.FAKE_PLAYER_ATTACHED;
		}
		if (!originalPlayer.isAlive() || !fakePlayer.isAlive())
		{
			return PlayerAttachCheckResult.PLAYER_NOT_ALIVE;
		}
		if (this.isDrivingVehicle(originalPlayer))
		{
			return PlayerAttachCheckResult.DRIVING_VEHICLE;
		}
		return PlayerAttachCheckResult.OK;
	}

	public void scheduleAttachment(ServerPlayer originalPlayer, ServerPlayer fakePlayer, Consumer<AttachmentRequestResult> reportResult)
	{
		ServerGamePacketListenerImpl clientListener = originalPlayer.connection;

		this.reservedPlayers.add(originalPlayer);
		this.reservedPlayers.add(fakePlayer);
		this.enqueueAttachmentRequest(PlayerUtils.getServerFromPlayer(originalPlayer), () -> {
			try
			{
				if (!((ServerPlayNetworkHandlerAccessor)clientListener).getConnection$TISCM().isConnected() || originalPlayer.hasDisconnected() || fakePlayer.hasDisconnected()
						|| this.checkAttachmentState(originalPlayer, fakePlayer) != PlayerAttachCheckResult.OK)
				{
					reportResult.accept(AttachmentRequestResult.CANCELLED);
					return;
				}

				PlayerAttachSession session = new PlayerAttachSession(originalPlayer, fakePlayer);
				session.attachToFakePlayer();
				reportResult.accept(AttachmentRequestResult.ATTACHED);
			}
			finally
			{
				this.reservedPlayers.remove(originalPlayer);
				this.reservedPlayers.remove(fakePlayer);
			}
		});
	}

	public void scheduleDetachForPlayer(ServerPlayer player)
	{
		PlayerAttachSession session = this.findSessionByPlayer(player);
		if (session != null)
		{
			this.runOnServerThread(player, "detach", () -> {
				if (this.findSessionByPlayer(player) == session)
				{
					this.scheduleDetach(session);
				}
			});
		}
	}

	private void scheduleDetach(PlayerAttachSession session)
	{
		if (session.markDetachRequested())
		{
			this.enqueueAttachmentRequest(PlayerUtils.getServerFromPlayer(session.getOriginalPlayer()), () -> {
				if (this.findSessionByConnection(session.getClientListener()) == session)
				{
					if (((ServerPlayNetworkHandlerAccessor)session.getClientListener()).getConnection$TISCM().isConnected())
					{
						session.detachAndResynchronizeOriginalPlayer();
						PlayerAttachTexts.detached(session.getOriginalPlayer(), session.getFakePlayer());
					}
					else
					{
						session.detachWithoutClientSync();
					}
				}
			});
		}
	}

	public void scheduleKickAfterDetach(ServerPlayer target, Runnable kick)
	{
		this.runOnServerThread(target, "kick", () -> {
			PlayerAttachSession session = this.findSessionByPlayer(target);
			if (session == null)
			{
				kick.run();
				return;
			}
			this.scheduleDetach(session);
			this.enqueuePlayerAction(target, kick);
		});
	}

	public void scheduleFakePlayerRemovalAfterDetach(ServerPlayer fakePlayer, Runnable removeFakePlayer)
	{
		this.runOnServerThread(fakePlayer, "fake player removal", () -> {
			PlayerAttachSession session = this.findSessionByPlayer(fakePlayer);
			if (session != null)
			{
				this.scheduleDetach(session);
				if (!session.markFakePlayerRemovalScheduled())
				{
					return;
				}
			}
			this.enqueuePlayerAction(fakePlayer, removeFakePlayer);
		});
	}

	private void enqueuePlayerAction(ServerPlayer player, Runnable action)
	{
		MinecraftServer server = PlayerUtils.getServerFromPlayer(player);
		this.enqueueAttachmentRequest(server, () -> {
			if (server.getPlayerList().getPlayer(player.getUUID()) == player)
			{
				action.run();
			}
		});
	}

	private void runOnServerThread(ServerPlayer player, String operation, Runnable action)
	{
		MinecraftServer server = PlayerUtils.getServerFromPlayer(player);
		if (server.isSameThread())
		{
			action.run();
			return;
		}
		PlayerAttachManager.warnOffThreadRequest(operation, player.getGameProfile().getName());
		server.execute(() -> {
			if (server.getPlayerList().getPlayer(player.getUUID()) == player)
			{
				action.run();
			}
		});
	}

	public static void warnOffThreadRequest(String operation, String playerName)
	{
		CarpetTISAdditionServer.LOGGER.warn("Moving {} for player {} from thread '{}' to the server thread", operation, playerName, Thread.currentThread().getName());
	}

	@Nullable
	public PlayerAttachSession findSessionByConnection(ServerGamePacketListenerImpl listener)
	{
		return this.sessionsByConnection.get(listener);
	}

	public ServerPlayer getAccountPlayer(ServerGamePacketListenerImpl listener)
	{
		// The session must exist whenever listener.player points to the controlled fake player.
		synchronized (this.sessionsByConnection)
		{
			PlayerAttachSession session = this.sessionsByConnection.get(listener);
			return session == null ? listener.player : session.getOriginalPlayer();
		}
	}

	@Nullable
	public PlayerAttachSession findSessionByPlayer(ServerPlayer player)
	{
		return this.sessionsByPlayer.get(player);
	}

	public boolean isClientSwitchPending(ServerGamePacketListenerImpl listener)
	{
		return ((ServerGamePacketListenerImplWithPlayerAttach)listener).getPlayerAttachState$TISCM().isClientSwitchPending();
	}

	public boolean isOriginalPlayerOfAttachment(ServerPlayer player)
	{
		PlayerAttachSession session = this.findSessionByPlayer(player);
		return session != null && session.getOriginalPlayer() == player;
	}

	public boolean isClientControlledFakePlayer(ServerPlayer player)
	{
		PlayerAttachSession session = this.findSessionByPlayer(player);
		return session != null && session.getFakePlayer() == player;
	}

	public boolean usesFakePlayerMovement(ServerPlayer player, boolean carpetResult)
	{
		PlayerAttachSession session = this.findSessionByPlayer(player);
		return session == null ? carpetResult : session.getOriginalPlayer() == player;
	}

	public ServerPlayer getAccountPlayer(ServerPlayer player)
	{
		PlayerAttachSession session = this.findSessionByPlayer(player);
		return session == null ? player : session.getOriginalPlayer();
	}

	// Particle packets do not carry a dimension.
	@Nullable
	public ServerPlayer getLoggerParticleRecipient(ServerPlayer subscriber)
	{
		PlayerAttachSession session = this.findSessionByPlayer(subscriber);
		if (session == null)
		{
			return subscriber;
		}
		if (subscriber == session.getOriginalPlayer() && subscriber.getLevel() == session.getFakePlayer().getLevel())
		{
			return session.getFakePlayer();
		}
		return null;
	}

	public boolean isPlayerReservedForAttachment(ServerPlayer player)
	{
		return this.reservedPlayers.contains(player);
	}

	public void registerSession(PlayerAttachSession session)
	{
		// Publish the session before the listener starts controlling the fake player.
		this.sessionsByConnection.put(session.getClientListener(), session);
		this.sessionsByPlayer.put(session.getOriginalPlayer(), session);
		this.sessionsByPlayer.put(session.getFakePlayer(), session);
	}

	public void unregisterSession(PlayerAttachSession session)
	{
		// The original player must already be back on the listener.
		this.sessionsByConnection.remove(session.getClientListener());
		this.sessionsByPlayer.remove(session.getOriginalPlayer());
		this.sessionsByPlayer.remove(session.getFakePlayer());
	}

	public void tick(MinecraftServer server)
	{
		Deque<Runnable> requests = this.pendingRequests.get(server);
		if (requests == null)
		{
			return;
		}
		try
		{
			int count = requests.size();
			while (count-- > 0)
			{
				requests.removeFirst().run();
			}
		}
		finally
		{
			if (requests.isEmpty())
			{
				this.pendingRequests.remove(server);
			}
		}
	}

	public void onServerClosed(MinecraftServer server)
	{
		for (PlayerAttachSession session : new ArrayList<>(this.sessionsByConnection.values()))
		{
			if (PlayerUtils.getServerFromPlayer(session.getOriginalPlayer()) == server)
			{
				session.detachWithoutClientSync();
			}
		}

		this.pendingRequests.remove(server);
		this.reservedPlayers.removeIf(player -> PlayerUtils.getServerFromPlayer(player) == server);
	}

	private void enqueueAttachmentRequest(MinecraftServer server, Runnable request)
	{
		this.pendingRequests.computeIfAbsent(server, key -> new ArrayDeque<>()).addLast(request);
	}
}
