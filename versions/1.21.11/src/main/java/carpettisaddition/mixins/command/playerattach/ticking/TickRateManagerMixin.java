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

package carpettisaddition.mixins.command.playerattach.ticking;

import carpettisaddition.commands.playerattach.PlayerAttachmentManager;
import carpettisaddition.commands.playerattach.PlayerAttachmentSession;
import com.bawnorton.mixinsquared.TargetHandler;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * mc >= 1.21.11: subproject 1.21.11                <--------
 * mc <  1.21.11: subproject 1.15.2 (main project)
 */
@Mixin(value = TickRateManager.class, priority = 1500)
public abstract class TickRateManagerMixin
{
	// Carpet uses this predicate for both the entity and its indirect passengers.
	@TargetHandler(
			mixin = "carpet.mixins.TickRateManager_fakePlayersMixin",
			name = "isActualPlayer"
	)
	@ModifyReturnValue(method = "@MixinSquared:Handler", at = @At("RETURN"))
	private static boolean playerAttach_countControlledPlayer(boolean original, Entity entity)
	{
		if (entity instanceof ServerPlayer)
		{
			PlayerAttachmentSession session = PlayerAttachmentManager.getInstance().findSessionByPlayer((ServerPlayer)entity);
			if (session != null)
			{
				return session.getFakePlayer() == entity;
			}
		}
		return original;
	}
}
