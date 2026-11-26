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

import carpet.script.utils.ShapeDispatcher;
import carpettisaddition.commands.playerattach.PlayerAttachmentManager;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

//#if MC >= 1.19.4
//$$ import java.util.function.Consumer;
//#else
import java.util.List;
//#endif

/**
 * mc >= 1.15: subproject 1.15.2 (main project)  <--------
 * mc <  1.15: subproject 1.14.4
 */
@Mixin(ShapeDispatcher.class)
public abstract class ShapeDispatcherMixin
{
	@ModifyArg(
			//#if MC >= 1.19.4
			//$$ // Carpet visits the vanilla recipients after partitioning the player list.
			//$$ method = "lambda$sendShape$4",
			//#else
			method = "sendShape",
			//#endif
			at = @At(
					value = "INVOKE",
					//#if MC >= 1.19.4
					//$$ target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V"
					//#else
					target = "Ljava/util/List;add(Ljava/lang/Object;)Z",
					ordinal = 1  // The first add is for modded clients, the second is for vanilla clients.
					//#endif
			),
			index = 0,
			remap = false
	)
	private static Object playerAttach_routeVanillaParticles(Object subscriber)
	{
		return PlayerAttachmentManager.getInstance().getLoggerParticleRecipient((ServerPlayer)subscriber);
	}

	@WrapWithCondition(
			//#if MC >= 1.19.4
			//$$ method = "lambda$sendShape$4",
			//#else
			method = "sendShape",
			//#endif
			at = @At(
					value = "INVOKE",
					//#if MC >= 1.19.4
					//$$ target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V"
					//#else
					// Carpet discards the result immediately, so the condition can skip this call.
					target = "Ljava/util/List;add(Ljava/lang/Object;)Z",
					ordinal = 1
					//#endif
			),
			remap = false
	)
	//#if MC >= 1.19.4
	//$$ private static boolean playerAttach_hasVanillaParticleRecipient(Consumer<?> particles, Object recipient)
	//#else
	private static boolean playerAttach_hasVanillaParticleRecipient(List<?> list, Object recipient)
	//#endif
	{
		return recipient != null;
	}
}
