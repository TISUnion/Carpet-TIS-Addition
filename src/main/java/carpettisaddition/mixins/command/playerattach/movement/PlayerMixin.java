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
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = Player.class, priority = 100)
public abstract class PlayerMixin
{
	@ModifyExpressionValue(
			//#if MC >= 1.21.11
			//$$ method = "causeExtraKnockback",
			//#else
			method = "attack",
			//#endif
			at = @At(
					value = "FIELD",
					target = "Lnet/minecraft/world/entity/Entity;hurtMarked:Z",
					ordinal = 0
			)
	)
	private boolean playerAttach_preserveOriginalPlayerKnockback(
			boolean original,
			@Local(argsOnly = true) Entity target
			//#if MC >= 26.4
			//$$ , @Local ServerPlayer controller
			//#endif
	)
	{
		//#if MC >= 26.4
		//$$ // Vanilla also sends vehicle knockback to the controlling passenger.
		//$$ if (PlayerAttachmentManager.getInstance().isOriginalPlayerOfAttachment(controller))
		//#else
		if (target instanceof ServerPlayer && PlayerAttachmentManager.getInstance().isOriginalPlayerOfAttachment((ServerPlayer)target))
		//#endif
		{
			return false;
		}
		//#if MC >= 1.16.5
		//$$ // Carpet makes this field read return false for fake players even when their velocity needs syncing.
		//$$ if (target instanceof ServerPlayer && PlayerAttachmentManager.getInstance().isClientControlledFakePlayer((ServerPlayer)target))
		//$$ {
		//$$ 	return target.hurtMarked;
		//$$ }
		//#endif
		return original;
	}
}
