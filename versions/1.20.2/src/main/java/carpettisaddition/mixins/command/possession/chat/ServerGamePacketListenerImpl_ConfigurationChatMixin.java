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

package carpettisaddition.mixins.command.possession.chat;

import carpettisaddition.commands.possession.connection.DetachedPlayerNetworkHandler;
import carpettisaddition.commands.possession.connection.PossessionReconfiguration;
import carpettisaddition.commands.possession.interfaces.ServerGamePacketListenerImplWithPossession;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * mc >= 1.20.2: subproject 1.20.2                 <--------
 * mc <  1.20.2: subproject 1.15.2 (main project)
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImpl_ConfigurationChatMixin
{
	@Inject(method = "sendPlayerChatMessage", at = @At("HEAD"), cancellable = true)
	private void possession_deferPlayerChat(PlayerChatMessage message, ChatType.Bound type, CallbackInfo ci)
	{
		ServerGamePacketListenerImpl gameListener = (ServerGamePacketListenerImpl)(Object)this;
		PossessionReconfiguration configuration = ((ServerGamePacketListenerImplWithPossession)gameListener).getPossessionState$TISCM().getReconfiguration();
		if (configuration != null)
		{
			// Configuration may have started since the detached listener checked it on another thread.
			Runnable send = DetachedPlayerNetworkHandler.isSendingAccountPlayerChat(gameListener)
					? () -> DetachedPlayerNetworkHandler.sendAccountPlayerChat(gameListener, message, type)
					: () -> gameListener.sendPlayerChatMessage(message, type);
			configuration.deferPlayerChat(send);
			ci.cancel();
		}
	}
}
