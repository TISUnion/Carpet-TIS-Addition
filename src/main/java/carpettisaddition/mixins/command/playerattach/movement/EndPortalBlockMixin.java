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
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EndPortalBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//#if MC < 1.16
import net.minecraft.world.level.dimension.DimensionType;
//#endif

@Mixin(EndPortalBlock.class)
public abstract class EndPortalBlockMixin
{
	// Let vanilla recheck the portal on the next collision, after the connection has returned to its owner.
	@Inject(method = "entityInside",
			//#if MC >= 1.21
			//$$ // Before vanilla chooses between showing the credits and entering the portal.
			//$$ at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;dimension()Lnet/minecraft/resources/ResourceKey;"),
			//#elseif MC >= 1.16
			//$$ at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;changeDimension(Lnet/minecraft/server/level/ServerLevel;)Lnet/minecraft/world/entity/Entity;"),
			//#else
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;changeDimension(Lnet/minecraft/world/level/dimension/DimensionType;)Lnet/minecraft/world/entity/Entity;"),
			//#endif
			cancellable = true)
	private void playerAttach_detachBeforeLeavingEnd(CallbackInfo ci, @Local(argsOnly = true) Level level, @Local(argsOnly = true) Entity entity)
	{
		//#if MC >= 1.16
		//$$ if (entity instanceof ServerPlayer && level.dimension() == Level.END)
		//#else
		if (entity instanceof ServerPlayer && level.dimension.getType() == DimensionType.THE_END)
		//#endif
		{
			ServerPlayer player = (ServerPlayer)entity;
			PlayerAttachmentManager manager = PlayerAttachmentManager.getInstance();
			if (manager.findSessionByPlayer(player) != null)
			{
				manager.scheduleDetachForPlayer(player);
				ci.cancel();
			}
			else if (manager.isClientSwitchPending(player.connection))
			{
				ci.cancel();
			}
		}
	}
}
