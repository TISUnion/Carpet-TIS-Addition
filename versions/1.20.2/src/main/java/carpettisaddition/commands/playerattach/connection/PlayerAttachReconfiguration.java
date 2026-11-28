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

package carpettisaddition.commands.playerattach.connection;

import carpettisaddition.commands.playerattach.interfaces.ServerGamePacketListenerImplWithPlayerAttachChat;

import carpettisaddition.commands.playerattach.interfaces.ServerGamePacketListenerImplWithPlayerAttach;

import carpettisaddition.commands.playerattach.client.PlayerAttachClientInitializer;

import carpettisaddition.commands.playerattach.PlayerAttachCommand;

import carpettisaddition.mixins.network.ServerPlayNetworkHandlerAccessor;
import carpettisaddition.utils.PlayerUtils;
import net.minecraft.Util;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketUtils;
import net.minecraft.network.protocol.common.ServerboundClientInformationPacket;
import net.minecraft.network.protocol.common.ServerboundKeepAlivePacket;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundTabListPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;

//#if MC >= 1.21.6
//$$ import io.netty.channel.ChannelFutureListener;
//#else
import net.minecraft.network.PacketSendListener;
//#endif

//#if MC >= 1.21
//$$ import net.minecraft.network.DisconnectionDetails;
//#else
import net.minecraft.network.chat.Component;
//#endif

//#if MC >= 1.20.5
//$$ import net.minecraft.network.RegistryFriendlyByteBuf;
//$$ import net.minecraft.network.protocol.game.GameProtocols;
//#endif

//#if MC >= 1.20.3
//$$ import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
//#endif

/**
 * Keep both players in the world while the client temporarily replaces its play listener.
 */
public final class PlayerAttachReconfiguration extends ServerConfigurationPacketListenerImpl
{
	private static final int MAX_PENDING_DELIVERIES = 256;

	private final ServerPlayer account;
	private final ServerGamePacketListenerImpl game;
	private final ClientboundPlayerInfoUpdatePacket initialPlayers;
	private final long startedAt = Util.getMillis();
	private final Set<UUID> addedPlayerIds = new HashSet<>();
	@Nullable private Queue<Runnable> pendingMessages = new ArrayDeque<>();
	private boolean needsPlayerListSync;
	private long droppedMessages;
	@Nullable private Runnable lastTabListDelivery;
	//#if MC >= 1.21.6
	//$$ @Nullable private ChannelFutureListener lastTabListListener;
	//#else
	@Nullable private PacketSendListener lastTabListListener;
	//#endif

	public PlayerAttachReconfiguration(ServerPlayer account, ServerGamePacketListenerImpl game, Connection connection)
	{
		super(PlayerUtils.getServerFromPlayer(account), connection, ((ServerPlayNetworkHandlerAccessor)game).invokeCreateCookie$TISCM(account.clientInformation()));
		this.account = account;
		this.game = game;
		this.initialPlayers = ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(this.server.getPlayerList().getPlayers());
	}

	@Override
	public void tick()
	{
		// The retained play listener owns player ticks, idle time and the outstanding keep-alive challenge.
		this.game.tick();
	}

	@Override
	public void handleKeepAlive(ServerboundKeepAlivePacket packet)
	{
		this.game.handleKeepAlive(packet);
	}

	//#if MC >= 1.20.3
	//$$ @Override
	//$$ public void handleResourcePackResponse(ServerboundResourcePackPacket packet)
	//$$ {
	//$$ 	// No pack task was started. Handle replies for the existing stack as in play.
	//$$ 	this.game.handleResourcePackResponse(packet);
	//$$ }
	//$$
	//#endif
	@Override
	public void handleClientInformation(ServerboundClientInformationPacket packet)
	{
		//#if MC >= 1.21.9
		//$$ PacketUtils.ensureRunningOnSameThread(packet, this, this.server.packetProcessor());
		//#else
		PacketUtils.ensureRunningOnSameThread(packet, this, this.server);
		//#endif
		//#if MC >= 1.21.4
		//$$ // The play handler also broadcasts changes to the account's player-list hat.
		//$$ this.game.handleClientInformation(packet);
		//#else
		this.account.updateOptions(packet.information());
		//#endif
	}

	@Override
	public void onDisconnect(
			//#if MC >= 1.21
			//$$ DisconnectionDetails reason
			//#else
			Component reason
			//#endif
	)
	{
		this.game.onDisconnect(reason);
	}

	public void returnToControlledPlayer()
	{
		PlayerAttachClientInitializer.removePlayerFromEntityTracking(this.game.player);
		((ServerGamePacketListenerImplWithPlayerAttachChat)this.game).resetChatForLogin$TISCM(this.account);
		//#if MC >= 1.21.5
		//$$ this.connection.setupInboundProtocol(GameProtocols.SERVERBOUND_TEMPLATE.bind(RegistryFriendlyByteBuf.decorator(this.server.registryAccess()), this.game), this.game);
		//#elseif MC >= 1.20.5
		//$$ this.connection.setupInboundProtocol(GameProtocols.SERVERBOUND.bind(RegistryFriendlyByteBuf.decorator(this.server.registryAccess())), this.game);
		//#else
		this.connection.setListener(this.game);
		//#endif
		((ServerGamePacketListenerImplWithPlayerAttach)this.game).finishReconfiguration$TISCM();
		PlayerAttachClientInitializer.initializeClientForControlledPlayer(this.game.player, this);
		//#if MC < 1.20.5
		this.connection.resumeInboundAfterProtocolChange();
		//#endif
	}

	public synchronized void deferAccountPacket(
			Packet<?> packet,
			//#if MC >= 1.21.6
			//$$ @Nullable ChannelFutureListener listener,
			//#else
			@Nullable PacketSendListener listener,
			//#endif
			boolean flush
	)
	{
		Runnable send = () -> this.connection.send(packet, listener, flush);
		if (this.tryDefer(send))
		{
			return;
		}
		if (packet instanceof ClientboundTabListPacket)
		{
			var previous = this.lastTabListListener;
			this.lastTabListDelivery = send;
			this.lastTabListListener = listener;
			DetachedPlayerNetworkHandler.completeDiscardedPacket(this.connection, previous);
			return;
		}
		if (!(packet instanceof ClientboundCommandsPacket))
		{
			this.droppedMessages++;
		}
		DetachedPlayerNetworkHandler.completeDiscardedPacket(this.connection, listener);
	}

	public synchronized void deferPlayerChat(PlayerChatMessage message, ChatType.Bound type)
	{
		// Pack signatures against the new client's cache when delivering the message.
		if (!this.tryDefer(() -> this.game.sendPlayerChatMessage(message, type)))
		{
			this.droppedMessages++;
		}
	}

	public synchronized void deferPlayerListPacket(
			Packet<?> packet,
			//#if MC >= 1.21.6
			//$$ @Nullable ChannelFutureListener listener
			//#else
			@Nullable PacketSendListener listener
			//#endif
	)
	{
		if (!this.tryDefer(() -> this.game.send(packet, listener)))
		{
			this.needsPlayerListSync = true;
			DetachedPlayerNetworkHandler.completeDiscardedPacket(this.connection, listener);
		}
		else if (this.pendingMessages != null && packet instanceof ClientboundPlayerInfoUpdatePacket update)
		{
			update.newEntries().forEach(entry -> this.addedPlayerIds.add(entry.profileId()));
		}
	}

	private boolean tryDefer(Runnable send)
	{
		if (this.pendingMessages == null)
		{
			send.run();
			return true;
		}
		if (this.pendingMessages.size() >= PlayerAttachReconfiguration.MAX_PENDING_DELIVERIES)
		{
			return false;
		}
		this.pendingMessages.add(send);
		return true;
	}

	public synchronized void sendPlayerListAndMessages()
	{
		Queue<Runnable> deliveries = this.pendingMessages;
		this.pendingMessages = null;
		this.game.send(this.initialPlayers);
		deliveries.forEach(Runnable::run);
		if (this.needsPlayerListSync)
		{
			// ADD_PLAYER does not replace an existing profile. Remove every ID the replay could have added.
			this.initialPlayers.entries().forEach(entry -> this.addedPlayerIds.add(entry.profileId()));
			this.game.send(new ClientboundPlayerInfoRemovePacket(List.copyOf(this.addedPlayerIds)));
			this.game.send(ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(this.server.getPlayerList().getPlayers()));
		}
		if (this.lastTabListDelivery != null)
		{
			this.lastTabListDelivery.run();
		}
		if (this.droppedMessages > 0)
		{
			PlayerAttachCommand.sendFeedback(this.account, "Player control switch took " + (Util.getMillis() - this.startedAt) + " ms. Undelivered chat messages and notifications: " + this.droppedMessages + ".");
		}
	}
}
