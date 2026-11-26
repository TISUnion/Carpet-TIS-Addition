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

import carpettisaddition.mixins.command.playerattach.connection.ServerGamePacketListenerAccessor;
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

public final class PlayerAttachmentManager
{
	private static final PlayerAttachmentManager INSTANCE = new PlayerAttachmentManager();

	private final Map<ServerGamePacketListenerImpl, PlayerAttachmentSession> sessionsByConnection = new IdentityHashMap<>();
	private final Map<ServerPlayer, PlayerAttachmentSession> sessionsByPlayer = new IdentityHashMap<>();
	private final Set<ServerGamePacketListenerImpl> pendingClientSwitches = Collections.newSetFromMap(new IdentityHashMap<>());
	private final Map<MinecraftServer, Deque<Runnable>> pendingRequests = new IdentityHashMap<>();
	private final Set<ServerPlayer> reservedPlayers = Collections.newSetFromMap(new IdentityHashMap<>());

	private PlayerAttachmentManager()
	{
	}

	public static PlayerAttachmentManager getInstance()
	{
		return INSTANCE;
	}

	enum AttachmentRequestResult
	{
		ATTACHED, CANCELLED
	}

	/**
	 * Reference: {@link net.minecraft.client.player.LocalPlayer#tick} and {@link Mob#isControlledByLocalInstance}
	 */
	boolean isDrivingVehicle(ServerPlayer player)
	{
		Entity vehicle = player.getRootVehicle();
		//#if MC >= 1.19.4
		//$$ return vehicle != player && vehicle.getControllingPassenger() == player;
		//#else
		return vehicle != player && vehicle.getControllingPassenger() == player && (!(vehicle instanceof Mob) || ((Mob)vehicle).canBeControlledByRider());
		//#endif
	}

	void scheduleAttachment(ServerPlayer originalPlayer, ServerPlayer fakePlayer, Consumer<AttachmentRequestResult> reportResult)
	{
		ServerGamePacketListenerImpl clientListener = originalPlayer.connection;

		this.reservedPlayers.add(originalPlayer);
		this.reservedPlayers.add(fakePlayer);
		this.enqueueAttachmentRequest(originalPlayer.server, () -> {
			try
			{
				if (!((ServerGamePacketListenerAccessor)clientListener).getConnection$TISCM().isConnected() || originalPlayer.hasDisconnected() || fakePlayer.hasDisconnected()
						|| !originalPlayer.isAlive() || !fakePlayer.isAlive() || this.sessionsByPlayer.containsKey(fakePlayer)
						|| this.isDrivingVehicle(originalPlayer))
				{
					reportResult.accept(AttachmentRequestResult.CANCELLED);
					return;
				}

				PlayerAttachmentSession session = new PlayerAttachmentSession(originalPlayer, fakePlayer);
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
		PlayerAttachmentSession session = this.findSessionByPlayer(player);
		if (session != null && session.markDetachRequested())
		{
			this.enqueueAttachmentRequest(player.server, () -> {
				if (this.findSessionByConnection(session.getClientListener()) == session)
				{
					if (((ServerGamePacketListenerAccessor)session.getClientListener()).getConnection$TISCM().isConnected())
					{
						session.detachAndResynchronizeOriginalPlayer();
						PlayerAttachCommand.sendFeedback(session.getOriginalPlayer(), "Detached from " + session.getFakePlayer().getGameProfile().getName() + ".");
					}
					else
					{
						session.restorePlayerConnections();
					}
				}
			});
		}
	}

	public void scheduleKickAfterDetach(ServerPlayer target, Runnable kick)
	{
		this.scheduleDetachForPlayer(target);
		this.enqueueAttachmentRequest(target.server, () -> {
			if (target.server.getPlayerList().getPlayer(target.getUUID()) == target)
			{
				kick.run();
			}
		});
	}

	public void scheduleFakePlayerRemovalAfterDetach(ServerPlayer fakePlayer, Runnable removeFakePlayer)
	{
		PlayerAttachmentSession session = this.findSessionByPlayer(fakePlayer);
		if (session == null || session.markFakePlayerRemovalScheduled())
		{
			this.scheduleDetachForPlayer(fakePlayer);
			this.enqueueAttachmentRequest(fakePlayer.server, removeFakePlayer);
		}
	}

	@Nullable
	public PlayerAttachmentSession findSessionByConnection(ServerGamePacketListenerImpl listener)
	{
		return this.sessionsByConnection.get(listener);
	}

	@Nullable
	public PlayerAttachmentSession findSessionByPlayer(ServerPlayer player)
	{
		return this.sessionsByPlayer.get(player);
	}

	public boolean isClientSwitchPending(ServerGamePacketListenerImpl listener)
	{
		return this.pendingClientSwitches.contains(listener);
	}

	public boolean isOriginalPlayerOfAttachment(ServerPlayer player)
	{
		PlayerAttachmentSession session = this.findSessionByPlayer(player);
		return session != null && session.getOriginalPlayer() == player;
	}

	public boolean isClientControlledFakePlayer(ServerPlayer player)
	{
		PlayerAttachmentSession session = this.findSessionByPlayer(player);
		return session != null && session.getFakePlayer() == player;
	}

	public ServerPlayer getAccountPlayer(ServerPlayer player)
	{
		PlayerAttachmentSession session = this.findSessionByPlayer(player);
		return session == null ? player : session.getOriginalPlayer();
	}

	// Particle packets do not carry a dimension.
	@Nullable
	public ServerPlayer getLoggerParticleRecipient(ServerPlayer subscriber)
	{
		PlayerAttachmentSession session = this.findSessionByPlayer(subscriber);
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

	boolean isPlayerReservedForAttachment(ServerPlayer player)
	{
		return this.reservedPlayers.contains(player);
	}

	void registerSession(PlayerAttachmentSession session)
	{
		this.sessionsByConnection.put(session.getClientListener(), session);
		this.sessionsByPlayer.put(session.getOriginalPlayer(), session);
		this.sessionsByPlayer.put(session.getFakePlayer(), session);
	}

	void unregisterSession(PlayerAttachmentSession session)
	{
		this.sessionsByConnection.remove(session.getClientListener());
		this.sessionsByPlayer.remove(session.getOriginalPlayer());
		this.sessionsByPlayer.remove(session.getFakePlayer());
	}

	void registerPendingClientSwitch(ServerGamePacketListenerImpl listener)
	{
		this.pendingClientSwitches.add(listener);
	}

	public void clearPendingClientSwitch(ServerGamePacketListenerImpl listener)
	{
		this.pendingClientSwitches.remove(listener);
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
		for (PlayerAttachmentSession session : new ArrayList<>(this.sessionsByConnection.values()))
		{
			if (session.getOriginalPlayer().server == server)
			{
				session.restorePlayerConnections();
			}
		}

		this.pendingRequests.remove(server);
		this.reservedPlayers.removeIf(player -> player.server == server);
		this.pendingClientSwitches.removeIf(listener -> listener.player.server == server);
	}

	private void enqueueAttachmentRequest(MinecraftServer server, Runnable request)
	{
		this.pendingRequests.computeIfAbsent(server, key -> new ArrayDeque<>()).addLast(request);
	}
}
