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

import carpet.patches.EntityPlayerMPFake;
import carpettisaddition.commands.playerattach.PlayerAttachmentManager;
import carpettisaddition.commands.playerattach.PlayerAttachmentSession;
import com.bawnorton.mixinsquared.TargetHandler;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;

//#if MC >= 1.21.4 && MC < 26.2
//$$ import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
//$$ import org.spongepowered.asm.mixin.injection.At;
//$$ import org.spongepowered.asm.mixin.injection.Slice;
//#endif

/**
 * mc >= 1.16.5: subproject 1.16.5                 <--------
 * mc <  1.16.5: subproject 1.15.2 (main project)
 */
@Mixin(value = Entity.class, priority = 1500)
public abstract class EntityMixin
{
	// Carpet tests the controlling passenger and, since 26.2, the entity itself.
	@TargetHandler(
			mixin = "carpet.mixins.EntityMixin",
			name = "isFakePlayer"
	)
	@WrapOperation(
			method = "@MixinSquared:Handler",
			constant = @Constant(classValue = EntityPlayerMPFake.class),
			//#if MC >= 26.2
			//$$ require = 2,
			//$$ allow = 2
			//#else
			allow = 1
			//#endif
	)
	private boolean playerAttach_checkMovementController(Object entity, Operation<Boolean> original)
	{
		if (entity instanceof ServerPlayer)
		{
			PlayerAttachmentSession session = PlayerAttachmentManager.getInstance().findSessionByPlayer((ServerPlayer)entity);
			if (session != null)
			{
				return session.getOriginalPlayer() == entity;
			}
		}
		return original.call(entity);
	}

	//#if MC >= 1.21.4 && MC < 26.2
	//$$ @ModifyExpressionValue(
	//$$ 		method = "move",
	//$$ 		slice = @Slice(
	//$$ 				from = @At(
	//$$ 						value = "INVOKE",
	//$$ 						target = "Lnet/minecraft/world/entity/Entity;getOnPosLegacy()Lnet/minecraft/core/BlockPos;"
	//$$ 				),
	//$$ 				to = @At(
	//$$ 						value = "INVOKE",
	//$$ 						target = "Lnet/minecraft/world/entity/Entity;checkFallDamage(DZLnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)V"
	//$$ 				)
	//$$ 		),
	//$$ 		at = @At(
	//$$ 				value = "INVOKE",
	//$$ 				//#if MC >= 1.21.5
	//$$ 				//$$ target = "Lnet/minecraft/world/entity/Entity;isLocalInstanceAuthoritative()Z"
	//$$ 				//#else
	//$$ 				target = "Lnet/minecraft/world/entity/Entity;isControlledByClient()Z"
	//$$ 				//#endif
	//$$ 		),
	//$$ 		allow = 1
	//$$ )
	//$$ private boolean playerAttach_checkOriginalPlayerFallDamage(boolean original)
	//$$ {
	//$$ 	if ((Object)this instanceof ServerPlayer && PlayerAttachmentManager.getInstance().isOriginalPlayerOfAttachment((ServerPlayer)(Object)this))
	//$$ 	{
	//$$ 		//#if MC >= 1.21.5
	//$$ 		//$$ return true;
	//$$ 		//#else
	//$$ 		return false;
	//$$ 		//#endif
	//$$ 	}
	//$$ 	return original;
	//$$ }
	//#endif
}
