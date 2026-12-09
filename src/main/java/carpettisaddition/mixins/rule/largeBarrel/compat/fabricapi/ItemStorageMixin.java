/*
 * This file is part of the Carpet TIS Addition project, licensed under the
 * GNU Lesser General Public License v3.0
 *
 * Copyright (C) 2023  Fallen_Breath and contributors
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

package carpettisaddition.mixins.rule.largeBarrel.compat.fabricapi;

import carpettisaddition.helpers.rule.largeBarrel.compat.fabricapi.LargeBarrelFabricAPIHack;
import me.fallenbreath.conditionalmixin.api.annotation.Condition;
import me.fallenbreath.conditionalmixin.api.annotation.Restriction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Restriction(require = @Condition(value = "fabric-transfer-api-v1", versionPredicates = ">=1.5.0 <8.0.40"))
@Pseudo
@Mixin(targets = "net.fabricmc.fabric.api.transfer.v1.item.ItemStorage")
public abstract class ItemStorageMixin
{
	@SuppressWarnings("UnresolvedMixinReference")
	@Inject(
			method = "lambda$static$2",  // lambda method in clinit, Register Inventory fallback.
			at = @At("HEAD"),
			remap = false,
			cancellable = true
	)
	private static void TISCM_largeBarrelLookupLogic(Level world, BlockPos pos, BlockState state, BlockEntity blockEntity, Direction direction, CallbackInfoReturnable<Object> cir)
	{
		LargeBarrelFabricAPIHack.largeBarrelLookupLogicInject(
				//#if MC >= 26.1
				//$$ "net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage",
				//#else
				"net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage",
				//#endif
				world, pos, state, blockEntity, direction, cir
		);
	}
}
