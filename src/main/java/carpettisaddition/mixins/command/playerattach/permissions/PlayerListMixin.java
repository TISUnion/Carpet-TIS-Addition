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

package carpettisaddition.mixins.command.playerattach.permissions;

import carpettisaddition.commands.playerattach.PlayerAttachmentManager;
import carpettisaddition.commands.playerattach.PlayerAttachmentSession;
import com.llamalad7.mixinextras.injector.ModifyReceiver;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(PlayerList.class)
public abstract class PlayerListMixin
{
	@ModifyVariable(
			method = "sendPlayerPermissionLevel(Lnet/minecraft/server/level/ServerPlayer;)V",
			at = @At("HEAD"),
			argsOnly = true
	)
	private ServerPlayer playerAttach_selectPermissionRecipient(ServerPlayer player)
	{
		PlayerAttachmentSession session = PlayerAttachmentManager.getInstance().findSessionByPlayer(player);
		return session == null ? player : session.getFakePlayer();
	}

	@ModifyReceiver(
			method = "sendPlayerPermissionLevel(Lnet/minecraft/server/level/ServerPlayer;)V",
			at = @At(
					value = "INVOKE",
					//#if MC >= 1.21.9
					//$$ target = "Lnet/minecraft/server/level/ServerPlayer;nameAndId()Lnet/minecraft/server/players/NameAndId;"
					//#else
					target = "Lnet/minecraft/server/level/ServerPlayer;getGameProfile()Lcom/mojang/authlib/GameProfile;"
					//#endif
			)
	)
	private ServerPlayer playerAttach_useControllingAccountPermissions(ServerPlayer player)
	{
		return PlayerAttachmentManager.getInstance().getAccountPlayer(player);
	}
}
