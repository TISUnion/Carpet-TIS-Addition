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
import com.bawnorton.mixinsquared.TargetHandler;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * mc >= 1.16.5: subproject 1.16.5                 <--------
 * mc <  1.16.5: subproject 1.15.2 (main project)
 */
@Mixin(value = PistonMovingBlockEntity.class, priority = 1500)
public abstract class PistonMovingBlockEntityMixin
{
	// Carpet supplies the slime block impulse for players without a client.
	@TargetHandler(
			//#if MC >= 1.18.2
			//$$ mixin = "carpet.mixins.PistonMovingBlockEntity_playerHandlingMixin",
			//#else
			mixin = "carpet.mixins.PistonBlockEntity_playerHandlingMixin",
			//#endif
			name = "moveFakePlayers"
	)
	@ModifyExpressionValue(
			method = "@MixinSquared:Handler",
			at = @At(
					value = "CONSTANT",
					args = "classValue=carpet.patches.EntityPlayerMPFake"
			),
			allow = 1
	)
	private static boolean playerAttach_shouldApplyFakePlayerImpulse(boolean original, Entity entity)
	{
		//#if MC >= 26.3
		//$$ // Vanilla now applies the impulse to the original player on the server.
		//$$ return original && !(entity instanceof ServerPlayer && PlayerAttachmentManager.getInstance().isClientControlledFakePlayer((ServerPlayer)entity));
		//#else
		return entity instanceof ServerPlayer ? PlayerAttachmentManager.getInstance().usesFakePlayerMovement((ServerPlayer)entity, original) : original;
		//#endif
	}
}
