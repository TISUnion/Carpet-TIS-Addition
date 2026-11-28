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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * mc >= 1.21.11: subproject 1.21.11                <--------
 * mc <  1.21.11: subproject 1.15.2 (main project)
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerRidingMixin
{
	// Match Carpet's EntityPlayerMPFake.startRiding when no client handles the passenger packet.
	@Inject(method = "startRiding(Lnet/minecraft/world/entity/Entity;ZZ)Z", at = @At("RETURN"))
	private void playerAttach_faceBoatWithoutClient(Entity vehicle, boolean force, boolean sendEventAndTriggers, CallbackInfoReturnable<Boolean> cir)
	{
		ServerPlayer player = (ServerPlayer)(Object)this;
		if (cir.getReturnValueZ() && vehicle instanceof AbstractBoat && PlayerAttachmentManager.getInstance().isOriginalPlayerOfAttachment(player))
		{
			float yaw = vehicle.getYRot();
			player.yRotO = yaw;
			player.setYRot(yaw);
			player.setYHeadRot(yaw);
		}
	}
}
