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

package carpettisaddition.mixins.command.possession.compat.fabricpermissionsapiv0;

import carpettisaddition.commands.possession.PossessionAccess;
import me.fallenbreath.conditionalmixin.api.annotation.Condition;
import me.fallenbreath.conditionalmixin.api.annotation.Restriction;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Restriction(require = @Condition("fabric-permissions-api-v0"))
@Pseudo
@Mixin(targets = "me.lucko.fabric.api.permissions.v0.Permissions", remap = false)
public interface PermissionsMixin
{
	@ModifyArg(
			method = "getPermissionValue",
			at = @At(
					value = "INVOKE",
					target = "Lme/lucko/fabric/api/permissions/v0/PermissionCheckEvent;onPermissionCheck"
			),
			index = 0
	)
	//#if MC >= 1.17
	//$$ private static SharedSuggestionProvider possession_checkAccountPermissions(SharedSuggestionProvider source)
	//#else
	static SharedSuggestionProvider possession_checkAccountPermissions(SharedSuggestionProvider source)
	//#endif
	{
		// Older API versions also accept client-side suggestion providers.
		if (source instanceof CommandSourceStack)
		{
			return PossessionAccess.getAccountCommandSource((CommandSourceStack)source);
		}
		return source;
	}
}
