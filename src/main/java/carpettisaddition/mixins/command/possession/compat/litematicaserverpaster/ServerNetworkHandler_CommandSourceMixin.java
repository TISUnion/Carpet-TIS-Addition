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

package carpettisaddition.mixins.command.possession.compat.litematicaserverpaster;

import carpettisaddition.commands.possession.PossessionAccess;
import carpettisaddition.utils.ModIds;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import me.fallenbreath.conditionalmixin.api.annotation.Condition;
import me.fallenbreath.conditionalmixin.api.annotation.Restriction;
import net.minecraft.commands.CommandSourceStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Restriction(require = {
		@Condition(ModIds.litematica_server_paster),
		@Condition(value = ModIds.minecraft, versionPredicates = ">=1.19")
})
@Pseudo
@Mixin(targets = "me.fallenbreath.lmspaster.network.ServerNetworkHandler", remap = false)
public abstract class ServerNetworkHandler_CommandSourceMixin
{
	@ModifyExpressionValue(
			method = "/^lambda\\$triggerCommand\\$[0-9]+$/",
			at = @At(
					value = "INVOKE",
					// Keep the same method as Paster across the 1.21.1 to 1.21.3 mapping change.
					//#disable-remap
					target = "Lnet/minecraft/server/level/ServerPlayer;createCommandSourceStack()Lnet/minecraft/commands/CommandSourceStack;",
					//#enable-remap
					remap = true
			)
	)
	private static CommandSourceStack possession_useAccountForCommand(CommandSourceStack source)
	{
		return PossessionAccess.getAccountCommandSource(source);
	}
}
