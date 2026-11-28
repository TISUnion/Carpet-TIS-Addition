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

import carpettisaddition.commands.playerattach.interfaces.ServerGamePacketListenerImplWithPlayerAttach;

import carpettisaddition.commands.playerattach.PlayerAttachSession;

import carpettisaddition.mixins.network.ServerPlayNetworkHandlerAccessor;
import carpettisaddition.utils.PlayerUtils;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import net.minecraft.network.protocol.game.ClientboundTabListPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.jetbrains.annotations.Nullable;

import java.net.SocketAddress;
import java.util.Set;

//#if MC >= 26.1
//$$ import net.minecraft.network.protocol.game.ClientboundLowDiskSpaceWarningPacket;
//#endif

//#if MC >= 1.21.2
//$$ import net.minecraft.world.entity.PositionMoveRotation;
//#endif

//#if MC >= 1.21
//$$ import net.minecraft.network.DisconnectionDetails;
//#else
import net.minecraft.network.chat.Component;
//#endif

//#if MC >= 1.20.5
//$$ import net.minecraft.network.protocol.game.ClientboundDebugSamplePacket;
//#endif

//#if MC >= 1.19.4
//$$ import net.minecraft.world.entity.RelativeMovement;
//#else
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
//#endif

//#if MC >= 1.19.3
//$$ import net.minecraft.network.chat.PlayerChatMessage;
//$$ import net.minecraft.network.protocol.game.ClientboundDisguisedChatPacket;
//$$ import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
//#else
import net.minecraft.network.protocol.game.ClientboundChatPacket;
//#endif

//#if MC >= 1.21.6
//$$ import carpettisaddition.mixins.command.playerattach.connection.ConnectionAccessor;
//$$ import io.netty.channel.ChannelFutureListener;
//#elseif MC >= 1.19.1
//$$ import net.minecraft.network.PacketSendListener;
//#else
import io.netty.util.concurrent.Future;
import io.netty.util.concurrent.GenericFutureListener;
import io.netty.util.concurrent.ImmediateEventExecutor;
//#endif

//#if MC >= 1.17.1
//$$ import carpet.patches.FakeClientConnection;
//#else
import carpet.patches.NetworkManagerFake;
//#endif

public final class DetachedPlayerNetworkHandler extends ServerGamePacketListenerImpl
{
	private final PlayerAttachSession attachment;

	public DetachedPlayerNetworkHandler(PlayerAttachSession attachment)
	{
		super(PlayerUtils.getServerFromPlayer(attachment.getOriginalPlayer()), new DiscardingConnection(attachment), attachment.getOriginalPlayer()
				//#if MC >= 1.20.2
				//$$ , ((ServerPlayNetworkHandlerAccessor)attachment.getClientListener()).invokeCreateCookie$TISCM(attachment.getOriginalPlayer().clientInformation())
				//#endif
		);
		this.attachment = attachment;
	}

	@Override
	public void disconnect(
			//#if MC >= 1.21
			//$$ DisconnectionDetails reason
			//#else
			Component reason
			//#endif
	)
	{
		this.getClientListener().disconnect(reason);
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
		this.getClientListener().disconnect(reason);
	}

	@Override
	public void teleport(
			//#if MC >= 1.21.2
			//$$ PositionMoveRotation change,
			//#else
			double x,
			double y,
			double z,
			float yaw,
			float pitch,
			//#endif
			//#if MC >= 1.19.4
			//$$ Set<RelativeMovement> relatives
			//#else
			Set<ClientboundPlayerPositionPacket.RelativeArgument> relatives
			//#endif
			//#if MC >= 1.17.1 && MC < 1.19.4
			//$$ , boolean dismount
			//#endif
	)
	{
		super.teleport(
				//#if MC >= 1.21.2
				//$$ change, relatives
				//#else
				x, y, z, yaw, pitch, relatives
				//#endif
				//#if MC >= 1.17.1 && MC < 1.19.4
				//$$ , dismount
				//#endif
		);
		this.resetPosition();
		this.player.hasChangedDimension();
		this.player.getLevel().getChunkSource().move(this.player);
	}

	public static void completeDiscardedPacket(
			Connection connection,
			//#if MC >= 1.21.6
			//$$ @Nullable ChannelFutureListener listener
			//#elseif MC >= 1.19.1
			//$$ @Nullable PacketSendListener listener
			//#else
			@Nullable GenericFutureListener<? extends Future<? super Void>> listener
			//#endif
	)
	{
		if (listener != null)
		{
			//#if MC >= 1.21.6
			//$$ ((ConnectionAccessor)connection).getChannel$TISCM().newSucceededFuture().addListener(listener);
			//#elseif MC >= 1.19.1
			//$$ listener.onSuccess();
			//#else
			ImmediateEventExecutor.INSTANCE.<Void>newSucceededFuture(null).addListener(listener);
			//#endif
		}
	}

	//#if MC >= 1.19.3
	//$$ @Override
	//$$ public void sendPlayerChatMessage(PlayerChatMessage message, ChatType.Bound type)
	//$$ {
	//$$ 	this.getClientListener().sendPlayerChatMessage(message, type);
	//$$ }
	//$$
	//#endif
	public ServerGamePacketListenerImpl getClientListener()
	{
		return this.attachment.getClientListener();
	}

	public static boolean isAccountMessage(Packet<?> packet)
	{
		return packet instanceof ClientboundTabListPacket
				//#if MC >= 26.1
				//$$ || packet instanceof ClientboundLowDiskSpaceWarningPacket
				//#endif
				//#if MC >= 1.19.3
				//$$ || packet instanceof ClientboundDisguisedChatPacket || packet instanceof ClientboundSystemChatPacket && !((ClientboundSystemChatPacket)packet).overlay();
				//#else
				|| packet instanceof ClientboundChatPacket && ((ClientboundChatPacket)packet).getType() != ChatType.GAME_INFO;
				//#endif
	}

	//#if MC >= 1.17.1
	//$$ private static class DiscardingConnection extends FakeClientConnection
	//#else
	private static class DiscardingConnection extends NetworkManagerFake
	//#endif
	{
		private final Connection realConnection;
		private final PlayerAttachSession attachment;

		private DiscardingConnection(PlayerAttachSession attachment)
		{
			super(PacketFlow.SERVERBOUND);
			this.realConnection = ((ServerPlayNetworkHandlerAccessor)attachment.getClientListener()).getConnection$TISCM();
			this.attachment = attachment;
		}

		@Override
		public SocketAddress getRemoteAddress()
		{
			return this.realConnection.getRemoteAddress();
		}

		@Override
		public boolean isConnected()
		{
			return this.realConnection.isConnected();
		}

		@Override
		public boolean isMemoryConnection()
		{
			return this.realConnection.isMemoryConnection();
		}

		@Override
		public void disconnect(
				//#if MC >= 1.21
				//$$ DisconnectionDetails reason
				//#else
				Component reason
				//#endif
		)
		{
			this.attachment.getClientListener().disconnect(reason);
		}

		@Override
		public void send(Packet<?> packet)
		{
			this.send(packet, null);
		}

		@Override
		public void send(
				Packet<?> packet,
				//#if MC >= 1.21.6
				//$$ @Nullable ChannelFutureListener listener
				//#elseif MC >= 1.19.1
				//$$ @Nullable PacketSendListener listener
				//#else
				@Nullable GenericFutureListener<? extends Future<? super Void>> listener
				//#endif
				//#if MC >= 1.20.2
				//$$ , boolean flush
				//#endif
		)
		{
			//#if MC >= 1.20.5
			//$$ if (packet instanceof ClientboundDebugSamplePacket)
			//$$ {
			//$$ 	// The real play listener drops live samples while the client is in configuration.
			//$$ 	this.attachment.getClientListener().send(packet, listener);
			//$$ 	return;
			//$$ }
			//#endif
			// Forward the account's command tree. Client initialization also sends one through the controlled player.
			if (isAccountMessage(packet) || packet instanceof ClientboundCommandsPacket)
			{
				//#if MC >= 1.20.2
				//$$ PlayerAttachReconfiguration configuration = ((ServerGamePacketListenerImplWithPlayerAttach)this.attachment.getClientListener()).getPlayerAttachState$TISCM().getReconfiguration();
				//$$ if (configuration != null)
				//$$ {
				//$$ 	configuration.deferAccountPacket(packet, listener, flush);
				//$$ }
				//$$ else
				//$$ {
				//$$ 	this.realConnection.send(packet, listener, flush);
				//$$ }
				//#else
				this.realConnection.send(packet, listener);
				//#endif
			}
			else
			{
				completeDiscardedPacket(this.realConnection, listener);
			}
		}
	}
}
