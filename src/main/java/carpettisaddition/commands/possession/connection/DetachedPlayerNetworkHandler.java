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

package carpettisaddition.commands.possession.connection;

import carpettisaddition.commands.possession.PossessionSession;
import carpettisaddition.commands.possession.interfaces.ServerGamePacketListenerImplWithPossession;
import carpettisaddition.mixins.network.ServerPlayNetworkHandlerAccessor;
import carpettisaddition.utils.PlayerUtils;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.jetbrains.annotations.Nullable;

import java.net.SocketAddress;
import java.util.Set;

//#if MC >= 1.21.2
//$$ import net.minecraft.world.entity.PositionMoveRotation;
//#endif

//#if MC >= 1.21
//$$ import net.minecraft.network.DisconnectionDetails;
//#else
import net.minecraft.network.chat.Component;
//#endif

//#if MC >= 1.19.4
//$$ import net.minecraft.world.entity.RelativeMovement;
//#else
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
//#endif

//#if MC >= 1.19.3
//$$ import net.minecraft.network.chat.PlayerChatMessage;
//#endif

//#if MC >= 1.21.6
//$$ import carpettisaddition.mixins.command.possession.connection.ConnectionAccessor;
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
	//#if MC >= 1.19.3
	//$$ private static final ThreadLocal<ServerGamePacketListenerImpl> accountChatListener = new ThreadLocal<>();
	//#endif

	private final PossessionSession attachment;

	public DetachedPlayerNetworkHandler(PossessionSession attachment)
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

	public static void completeDiscardedPacketSend(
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
	//$$ 	ServerGamePacketListenerImpl gameListener = this.getClientListener();
		//#if MC >= 1.20.2
		//$$ PossessionReconfiguration configuration = ((ServerGamePacketListenerImplWithPossession)gameListener).getPossessionState$TISCM().getReconfiguration();
		//$$ if (configuration != null)
		//$$ {
		//$$ 	configuration.deferPlayerChat(() -> DetachedPlayerNetworkHandler.sendAccountPlayerChat(gameListener, message, type));
		//$$ 	return;
		//$$ }
		//#endif
	//$$ 	DetachedPlayerNetworkHandler.sendAccountPlayerChat(gameListener, message, type);
	//$$ }
	//$$
	//$$ public static boolean isSendingAccountPlayerChat(ServerGamePacketListenerImpl gameListener)
	//$$ {
	//$$ 	return accountChatListener.get() == gameListener;
	//$$ }
	//$$
	//$$ public static void sendAccountPlayerChat(ServerGamePacketListenerImpl gameListener, PlayerChatMessage message, ChatType.Bound type)
	//$$ {
	//$$ 	ServerGamePacketListenerImpl previousListener = accountChatListener.get();
	//$$ 	accountChatListener.set(gameListener);
	//$$ 	try
	//$$ 	{
	//$$ 		gameListener.sendPlayerChatMessage(message, type);
	//$$ 	}
	//$$ 	finally
	//$$ 	{
	//$$ 		if (previousListener == null)
	//$$ 		{
	//$$ 			accountChatListener.remove();
	//$$ 		}
	//$$ 		else
	//$$ 		{
	//$$ 			accountChatListener.set(previousListener);
	//$$ 		}
	//$$ 	}
	//$$ }
	//$$
	//#endif
	public ServerGamePacketListenerImpl getClientListener()
	{
		return this.attachment.getClientListener();
	}

	//#if MC >= 1.17.1
	//$$ private static class DiscardingConnection extends FakeClientConnection
	//#else
	private static class DiscardingConnection extends NetworkManagerFake
	//#endif
	{
		private final Connection realConnection;
		private final PossessionSession attachment;

		private DiscardingConnection(PossessionSession attachment)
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
			PossessionOutboundFilter.DetachedDelivery delivery = PossessionOutboundFilter.getRoute(packet).detachedDelivery;
			if (delivery == PossessionOutboundFilter.DetachedDelivery.SEND_THROUGH_GAME_LISTENER)
			{
				// Preserve the real listener's flush decision for live samples.
				this.attachment.getClientListener().send(packet, listener);
				return;
			}
			if (delivery == PossessionOutboundFilter.DetachedDelivery.FORWARD_TO_ACCOUNT)
			{
				//#if MC >= 1.20.2
				//$$ PossessionReconfiguration configuration = ((ServerGamePacketListenerImplWithPossession)this.attachment.getClientListener()).getPossessionState$TISCM().getReconfiguration();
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
				completeDiscardedPacketSend(this.realConnection, listener);
			}
		}
	}
}
