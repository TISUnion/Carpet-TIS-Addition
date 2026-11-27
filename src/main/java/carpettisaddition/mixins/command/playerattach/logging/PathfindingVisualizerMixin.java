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

import carpet.logging.logHelpers.PathfindingVisualizer;
import carpettisaddition.commands.playerattach.PlayerAttachmentManager;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

//#if MC >= 1.21.5
//$$ import net.minecraft.core.particles.ParticleOptions;
//#endif

@Mixin(PathfindingVisualizer.class)
public abstract class PathfindingVisualizerMixin
{
	// slowPath's logger callback has already checked the subscriber's distance.
	@ModifyArg(
			method = "lambda$slowPath$0",
			at = @At(
					value = "INVOKE",
					//#if MC >= 1.21.5
					//$$ target = "Lcarpet/helpers/ParticleDisplay;drawParticleLine(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/core/particles/ParticleOptions;Lnet/minecraft/core/particles/ParticleOptions;ID)V",
					//#else
					target = "Lcarpet/helpers/ParticleDisplay;drawParticleLine(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Ljava/lang/String;Ljava/lang/String;ID)V",
					//#endif
					remap = true
			),
			index = 0,
			remap = false
	)
	private static ServerPlayer playerAttach_routePathParticles(ServerPlayer subscriber)
	{
		return PlayerAttachmentManager.getInstance().getLoggerParticleRecipient(subscriber);
	}

	@WrapWithCondition(
			method = "lambda$slowPath$0",
			at = @At(
					value = "INVOKE",
					//#if MC >= 1.21.5
					//$$ target = "Lcarpet/helpers/ParticleDisplay;drawParticleLine(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/core/particles/ParticleOptions;Lnet/minecraft/core/particles/ParticleOptions;ID)V",
					//#else
					target = "Lcarpet/helpers/ParticleDisplay;drawParticleLine(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Ljava/lang/String;Ljava/lang/String;ID)V",
					//#endif
					remap = true
			),
			remap = false
	)
	private static boolean playerAttach_hasPathParticleRecipient(
			ServerPlayer recipient,
			Vec3 from,
			Vec3 to,
			//#if MC >= 1.21.5
			//$$ ParticleOptions main,
			//$$ ParticleOptions accent,
			//#else
			String main,
			String accent,
			//#endif
			int count,
			double spread
	)
	{
		return recipient != null;
	}
}
