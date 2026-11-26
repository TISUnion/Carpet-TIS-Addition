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
//#if MC >= 1.19.1
//$$ import net.minecraft.network.PacketSendListener;
//#else
import io.netty.util.concurrent.Future;
import io.netty.util.concurrent.GenericFutureListener;
import io.netty.util.concurrent.ImmediateEventExecutor;
//#endif
import net.minecraft.network.Connection;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
//#if MC >= 1.19.3
//$$ import net.minecraft.network.chat.PlayerChatMessage;
//$$ import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
//$$ import net.minecraft.network.protocol.game.ClientboundDisguisedChatPacket;
//#else
import net.minecraft.network.protocol.game.ClientboundChatPacket;
//#endif
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundTabListPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.jetbrains.annotations.Nullable;

//#if MC >= 1.19.4
//$$ import net.minecraft.world.entity.RelativeMovement;
//#endif

import java.net.SocketAddress;
import java.util.Set;

//#if MC >= 1.17.1
//$$ import carpet.patches.FakeClientConnection;
//#else
import carpet.patches.NetworkManagerFake;
//#endif

public final class DetachedPlayerNetworkHandler extends ServerGamePacketListenerImpl
{
	private final PlayerAttachmentSession attachment;

	DetachedPlayerNetworkHandler(PlayerAttachmentSession attachment)
	{
		super(attachment.getOriginalPlayer().server, new DiscardingConnection(attachment), attachment.getOriginalPlayer());
		this.attachment = attachment;
	}

	@Override
	public void disconnect(Component reason)
	{
		this.attachment.disconnectControllingClient(reason);
	}

	@Override
	public void onDisconnect(Component reason)
	{
		this.attachment.disconnectControllingClient(reason);
	}

	@Override
	//#if MC >= 1.19.4
	//$$ public void teleport(double x, double y, double z, float yaw, float pitch, Set<RelativeMovement> relatives)
	//$$ {
	//$$ 	super.teleport(x, y, z, yaw, pitch, relatives);
	//#elseif MC >= 1.17.1
	//$$ public void teleport(double x, double y, double z, float yaw, float pitch, Set<ClientboundPlayerPositionPacket.RelativeArgument> relatives, boolean dismount)
	//$$ {
	//$$ 	super.teleport(x, y, z, yaw, pitch, relatives, dismount);
	//#else
	public void teleport(double x, double y, double z, float yaw, float pitch, Set<ClientboundPlayerPositionPacket.RelativeArgument> relatives)
	{
		super.teleport(x, y, z, yaw, pitch, relatives);
	//#endif
		this.resetPosition();
		this.player.hasChangedDimension();
		this.player.getLevel().getChunkSource().move(this.player);
	}

	//#if MC >= 1.19.1
	//$$ public static void completeDiscardedPacket(@Nullable PacketSendListener listener)
	//#else
	public static void completeDiscardedPacket(@Nullable GenericFutureListener<? extends Future<? super Void>> listener)
	//#endif
	{
		if (listener != null)
		{
			//#if MC >= 1.19.1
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
	ServerGamePacketListenerImpl getClientListener()
	{
		return this.attachment.getClientListener();
	}

	public static boolean isAccountMessage(Packet<?> packet)
	{
		//#if MC >= 1.19.3
		//$$ return packet instanceof ClientboundTabListPacket || packet instanceof ClientboundDisguisedChatPacket || packet instanceof ClientboundSystemChatPacket && !((ClientboundSystemChatPacket)packet).overlay();
		//#else
		return packet instanceof ClientboundTabListPacket || packet instanceof ClientboundChatPacket && ((ClientboundChatPacket)packet).getType() != ChatType.GAME_INFO;
		//#endif
	}

	//#if MC >= 1.17.1
	//$$ private static class DiscardingConnection extends FakeClientConnection
	//#else
	private static class DiscardingConnection extends NetworkManagerFake
	//#endif
	{
		private final Connection realConnection;
		private final PlayerAttachmentSession attachment;

		private DiscardingConnection(PlayerAttachmentSession attachment)
		{
			super(PacketFlow.SERVERBOUND);
			this.realConnection = ((ServerGamePacketListenerAccessor)attachment.getClientListener()).getConnection$TISCM();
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
		public void disconnect(Component reason)
		{
			this.attachment.disconnectControllingClient(reason);
		}

		@Override
		public void send(Packet<?> packet)
		{
			this.send(packet, null);
		}

		@Override
		//#if MC >= 1.19.1
		//$$ public void send(Packet<?> packet, @Nullable PacketSendListener listener)
		//#else
		public void send(Packet<?> packet, @Nullable GenericFutureListener<? extends Future<? super Void>> listener)
		//#endif
		{
			if (isAccountMessage(packet) || packet instanceof ClientboundCommandsPacket)
			{
				this.realConnection.send(packet, listener);
			}
			else
			{
				completeDiscardedPacket(listener);
			}
		}
	}
}
