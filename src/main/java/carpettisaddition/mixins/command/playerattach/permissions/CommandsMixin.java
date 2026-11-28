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
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

//#if MC >= 26.4
//$$ import org.spongepowered.asm.mixin.injection.ModifyArg;
//#else
import com.llamalad7.mixinextras.injector.ModifyReceiver;
//#endif

@Mixin(Commands.class)
public abstract class CommandsMixin
{
	//#if MC >= 26.4
	//$$ @ModifyArg(
	//#else
	@ModifyReceiver(
	//#endif
			method = "sendCommands",
			at = @At(
					value = "INVOKE",
					//#if MC >= 26.4
					//$$ target = "Lnet/minecraft/commands/SuggestionBox;toPacket(Lnet/minecraft/server/level/ServerPlayer;)Lnet/minecraft/network/protocol/game/ClientboundCommandsPacket;"
					//#else
					// In 1.21.2 the command source moved to ServerPlayer; Entity's mapped method only resolves names.
					//#disable-remap
					target = "Lnet/minecraft/server/level/ServerPlayer;createCommandSourceStack()Lnet/minecraft/commands/CommandSourceStack;"
					//#enable-remap
					//#endif
			)
	)
	private ServerPlayer playerAttach_buildCommandTreeForOriginalPlayer(ServerPlayer player)
	{
		return PlayerAttachmentManager.getInstance().getAccountPlayer(player);
	}
}
