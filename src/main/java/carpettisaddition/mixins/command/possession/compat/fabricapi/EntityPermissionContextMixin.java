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

package carpettisaddition.mixins.command.possession.compat.fabricapi;

import carpettisaddition.commands.possession.PossessionAccess;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import me.fallenbreath.conditionalmixin.api.annotation.Condition;
import me.fallenbreath.conditionalmixin.api.annotation.Restriction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Restriction(require = @Condition("fabric-permission-api-v1"))
@Pseudo
@Mixin(targets = "net.fabricmc.fabric.impl.permission.EntityPermissionContext", remap = false)
public abstract class EntityPermissionContextMixin
{
	@ModifyExpressionValue(
			method = {"uuid", "get", "permissionLevel"},
			at = @At(
					value = "FIELD",
					target = "entity",
					opcode = Opcodes.GETFIELD
			)
	)
	private Entity possession_useAccountForPermission(Entity entity)
	{
		return entity instanceof ServerPlayer ? PossessionAccess.getAccountPlayer((ServerPlayer)entity) : entity;
	}
}
