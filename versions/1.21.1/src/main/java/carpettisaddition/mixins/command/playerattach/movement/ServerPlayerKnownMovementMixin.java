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

package carpettisaddition.mixins.command.playerattach.movement;

import carpettisaddition.commands.playerattach.PlayerAttachmentManager;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 *         mc >= 26.2: subproject 26.2
 * 1.21 <= mc <  26.2: subproject 1.21.1                 <--------
 *         mc <  1.21: subproject 1.15.2 (main project)
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerKnownMovementMixin extends Entity
{
	protected ServerPlayerKnownMovementMixin(EntityType<?> type, Level level)
	{
		super(type, level);
	}

	// Keep vanilla's vehicle branch. Carpet uses Entity.getKnownMovement for both getters.
	@ModifyExpressionValue(
			//#if MC >= 1.21.11
			//$$ method = {"getKnownMovement", "getKnownSpeed"},
			//$$ require = 2,
			//$$ allow = 2,
			//#else
			method = "getKnownMovement",
			allow = 1,
			//#endif
			at = @At(
					value = "FIELD",
					target = "Lnet/minecraft/server/level/ServerPlayer;lastKnownClientMovement:Lnet/minecraft/world/phys/Vec3;",
					opcode = Opcodes.GETFIELD
			)
	)
	private Vec3 playerAttach_useServerMovement(Vec3 original)
	{
		return PlayerAttachmentManager.getInstance().isOriginalPlayerOfAttachment((ServerPlayer)(Object)this) ? super.getKnownMovement() : original;
	}
}
