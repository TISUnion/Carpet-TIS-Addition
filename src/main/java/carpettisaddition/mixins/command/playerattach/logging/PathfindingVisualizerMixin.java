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

package carpettisaddition.mixins.command.playerattach.logging;

import org.spongepowered.asm.mixin.Mixin;

//#if MC >= 1.15.2 && MC <= 1.17.1
import carpet.logging.logHelpers.PathfindingVisualizer;
import carpettisaddition.commands.playerattach.PlayerAttachmentManager;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PathfindingVisualizer.class)
public abstract class PathfindingVisualizerMixin
{
	// slowPath's logger callback has already checked the subscriber's distance.
	@WrapOperation(
			method = "*",
			at = @At(value = "INVOKE", target = "Lcarpet/helpers/ParticleDisplay;drawParticleLine(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Ljava/lang/String;Ljava/lang/String;ID)V")
	)
	private static void playerAttach_sendPathToSubscriber(ServerPlayer subscriber, Vec3 from, Vec3 to, String main, String accent, int count, double spread, Operation<Void> original)
	{
		ServerPlayer recipient = PlayerAttachmentManager.getInstance().getLoggerParticleRecipient(subscriber);
		if (recipient != null)
		{
			original.call(recipient, from, to, main, accent, count, spread);
		}
	}
}
//#else
//$$ import carpettisaddition.utils.compat.DummyClass;
//$$
//$$ @Mixin(DummyClass.class)
//$$ public abstract class PathfindingVisualizerMixin {}
//#endif
