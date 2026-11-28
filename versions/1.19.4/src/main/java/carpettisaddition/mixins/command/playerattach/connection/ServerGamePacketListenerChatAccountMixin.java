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

import carpet.patches.EntityPlayerMPFake;
import carpettisaddition.commands.playerattach.PlayerAttachmentManager;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * mc >= 1.19.4: subproject 1.19.4                 <--------
 * mc <  1.19.4: subproject 1.15.2 (main project)
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerChatAccountMixin
{
	@ModifyExpressionValue(
			method = {
					"tryHandleChat",
					"filterTextPacket(Ljava/lang/Object;Ljava/util/function/BiFunction;)Ljava/util/concurrent/CompletableFuture;",
					"handleChatSessionUpdate",
					"resetPlayerChatState"
			},
			at = @At(
					value = "FIELD",
					target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;player:Lnet/minecraft/server/level/ServerPlayer;"
			)
	)
	private ServerPlayer playerAttach_readChatAccount(ServerPlayer player)
	{
		return this.getChatAccount$TISCM(player);
	}

	@ModifyExpressionValue(
			//#if MC >= 26.1
			//$$ method = "lambda$handleChat$0",
			//#else
			method = "method_44900",
			//#endif
			at = @At(
					value = "FIELD",
					target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;player:Lnet/minecraft/server/level/ServerPlayer;"
			),
			require = 1
	)
	private ServerPlayer playerAttach_decorateChatAsAccount(ServerPlayer player)
	{
		return this.getChatAccount$TISCM(player);
	}

	@ModifyExpressionValue(
			//#if MC >= 26.1
			//$$ method = "lambda$resetPlayerChatState$0",
			//#elseif MC >= 1.20.3
			//$$ method = "method_54439",
			//#else
			method = "method_46366",
			//#endif
			at = @At(
					value = "FIELD",
					target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;player:Lnet/minecraft/server/level/ServerPlayer;"
			),
			require = 2
	)
	private ServerPlayer playerAttach_publishAccountChatSession(ServerPlayer player)
	{
		return this.getChatAccount$TISCM(player);
	}

	@Unique
	private ServerPlayer getChatAccount$TISCM(ServerPlayer player)
	{
		if (player instanceof EntityPlayerMPFake)
		{
			return PlayerAttachmentManager.getInstance().getAccountPlayer((ServerGamePacketListenerImpl)(Object)this);
		}
		return player;
	}
}
