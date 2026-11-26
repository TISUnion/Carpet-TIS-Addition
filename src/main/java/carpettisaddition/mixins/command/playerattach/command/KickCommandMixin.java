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

package carpettisaddition.mixins.command.playerattach.command;

import org.spongepowered.asm.mixin.Mixin;

//#if MC >= 1.15.2 && MC <= 1.17.1
import carpettisaddition.commands.playerattach.PlayerAttachmentManager;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.network.chat.Component;
import net.minecraft.server.commands.KickCommand;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(KickCommand.class)
public abstract class KickCommandMixin
{
	@WrapOperation(method = "kickPlayers", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;disconnect(Lnet/minecraft/network/chat/Component;)V"))
	private static void playerAttach_kickAfterDetach(ServerGamePacketListenerImpl listener, Component reason, Operation<Void> original, @Local ServerPlayer target)
	{
		PlayerAttachmentManager manager = PlayerAttachmentManager.getInstance();
		if (manager.findSessionByPlayer(target) == null)
		{
			original.call(listener, reason);
			return;
		}

		// KickCommand must read the named player's listener after both references have been restored.
		manager.scheduleKickAfterDetach(target, () -> original.call(target.connection, reason));
	}
}
//#else
//$$ import carpettisaddition.utils.compat.DummyClass;
//$$
//$$ @Mixin(DummyClass.class)
//$$ public abstract class KickCommandMixin {}
//#endif
