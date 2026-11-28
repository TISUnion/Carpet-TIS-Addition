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
import com.llamalad7.mixinextras.injector.ModifyReceiver;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

//#if MC >= 1.19.4
//$$ import org.spongepowered.asm.mixin.injection.Inject;
//$$ import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#endif

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin
{
	//#if MC >= 1.19.4
	//$$ // Skip the fake recipient before vanilla packs and records a signed message on the real connection.
	//$$ @Inject(method = "sendChatMessage", at = @At("HEAD"), cancellable = true)
	//$$ private void playerAttach_skipFakeChatRecipient(CallbackInfo ci)
	//$$ {
	//$$ 	if (PlayerAttachmentManager.getInstance().isClientControlledFakePlayer((ServerPlayer)(Object)this))
	//$$ 	{
	//$$ 		ci.cancel();
	//$$ 	}
	//$$ }
	//$$
	//#endif
	//#if MC >= 1.17
	//$$ @ModifyReceiver(
	//$$ 		method = "isTextFilteringEnabled",
	//$$ 		at = @At(
	//$$ 				value = "FIELD",
	//$$ 				target = "Lnet/minecraft/server/level/ServerPlayer;textFilteringEnabled:Z"
	//$$ 		)
	//$$ )
	//$$ private ServerPlayer playerAttach_readAccountTextFiltering(ServerPlayer player)
	//$$ {
	//$$ 	return PlayerAttachmentManager.getInstance().getAccountPlayer(player);
	//$$ }
	//$$
	//#endif
	@ModifyReceiver(
			method = "resetLastActionTime",
			at = @At(
					value = "FIELD",
					target = "Lnet/minecraft/server/level/ServerPlayer;lastActionTime:J"
			)
	)
	private ServerPlayer playerAttach_recordAccountActivity(ServerPlayer player, long time)
	{
		return PlayerAttachmentManager.getInstance().getAccountPlayer(player);
	}

	@ModifyReceiver(
			//#if MC >= 1.21.11
			//$$ method = "permissions",
			//#else
			method = "getPermissionLevel",
			//#endif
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
