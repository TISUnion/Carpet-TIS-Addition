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

package carpettisaddition.mixins.command.playerattach.connection;

import carpettisaddition.commands.playerattach.connection.DetachedPlayerNetworkHandler;
import carpettisaddition.commands.playerattach.interfaces.ServerGamePacketListenerImplWithPlayerAttach;
import carpettisaddition.commands.playerattach.PlayerAttachManager;
import carpettisaddition.commands.playerattach.connection.PlayerAttachReconfiguration;
import carpettisaddition.commands.playerattach.PlayerAttachSession;
import carpettisaddition.commands.playerattach.packet.PlayerAttachPacketRewriter;
import carpettisaddition.mixins.network.ServerPlayNetworkHandlerAccessor;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundKeepAlivePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//#if MC >= 1.21.6
//$$ import io.netty.channel.ChannelFutureListener;
//#else
import net.minecraft.network.PacketSendListener;
//#endif

//#if MC >= 1.20.5
//$$ import com.llamalad7.mixinextras.injector.ModifyReceiver;
//#endif

/**
 * mc >= 1.20.2: subproject 1.20.2                 <--------
 * mc <  1.20.2: subproject 1.15.2 (main project)
 */
@Mixin(ServerCommonPacketListenerImpl.class)
public abstract class ServerCommonPacketListenerImplMixin
{
	//#if MC >= 1.20.5
	//$$ // FinishConfiguration removes the encoder until the client acknowledges. Use the active listener's terminal-packet check.
	//$$ @ModifyReceiver(
	//$$ 		method = "keepConnectionAlive",
	//$$ 		at = @At(
	//$$ 				value = "INVOKE",
	//$$ 				target = "Lnet/minecraft/server/network/ServerCommonPacketListenerImpl;checkIfClosed(J)Z"
	//$$ 		)
	//$$ )
	//$$ private ServerCommonPacketListenerImpl playerAttach_checkConfigurationBeforeKeepAlive(ServerCommonPacketListenerImpl listener, long now)
	//$$ {
	//$$ 	if (listener instanceof ServerGamePacketListenerImpl game)
	//$$ 	{
	//$$ 		PlayerAttachReconfiguration configuration = ((ServerGamePacketListenerImplWithPlayerAttach)game).getReconfiguration$TISCM();
	//$$ 		if (configuration != null)
	//$$ 		{
	//$$ 			return configuration;
	//$$ 		}
	//$$ 	}
	//$$ 	return listener;
	//$$ }
	//$$
	//#endif
	@Inject(
			//#if MC >= 1.21.6
			//$$ method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;)V",
			//#else
			method = "send(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketSendListener;)V",
			//#endif
			at = @At("HEAD"),
			cancellable = true
	)
	private void playerAttach_filterOutgoingPacket(
			Packet<?> packet,
			//#if MC >= 1.21.6
			//$$ @Nullable ChannelFutureListener callback,
			//#else
			@Nullable PacketSendListener callback,
			//#endif
			CallbackInfo ci
	)
	{
		if (!((Object)this instanceof ServerGamePacketListenerImpl game))
		{
			return;
		}
		PlayerAttachSession session = PlayerAttachManager.getInstance().findSessionByConnection(game);
		if (session != null && DetachedPlayerNetworkHandler.isAccountMessage(packet))
		{
			DetachedPlayerNetworkHandler.completeDiscardedPacket(((ServerPlayNetworkHandlerAccessor)game).getConnection$TISCM(), callback);
			ci.cancel();
			return;
		}

		PlayerAttachReconfiguration configuration = ((ServerGamePacketListenerImplWithPlayerAttach)game).getReconfiguration$TISCM();
		if (configuration != null && !(packet instanceof ClientboundKeepAlivePacket))
		{
			if (packet instanceof ClientboundPlayerInfoUpdatePacket || packet instanceof ClientboundPlayerInfoRemovePacket)
			{
				configuration.deferPlayerListPacket(packet, callback);
			}
			else if (DetachedPlayerNetworkHandler.isAccountMessage(packet))
			{
				configuration.deferAccountPacket(packet, callback, true);
			}
			else
			{
				DetachedPlayerNetworkHandler.completeDiscardedPacket(((ServerPlayNetworkHandlerAccessor)game).getConnection$TISCM(), callback);
			}
			ci.cancel();
		}
	}

	@ModifyVariable(
			//#if MC >= 1.21.6
			//$$ method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;)V",
			//#else
			method = "send(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketSendListener;)V",
			//#endif
			at = @At("HEAD"),
			argsOnly = true
	)
	private Packet<?> playerAttach_rewritePacketForClient(Packet<?> packet)
	{
		if ((Object)this instanceof ServerGamePacketListenerImpl game && ((ServerGamePacketListenerImplWithPlayerAttach)game).getReconfiguration$TISCM() == null)
		{
			PlayerAttachSession session = PlayerAttachManager.getInstance().findSessionByConnection(game);
			return session == null ? packet : PlayerAttachPacketRewriter.rewriteForClient(packet, session);
		}
		return packet;
	}
}
