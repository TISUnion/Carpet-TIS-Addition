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
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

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
	//#if MC >= 1.19.4
	//$$ // Carpet 1.4.101 visits the vanilla recipients after partitioning the player list.
	//$$ @WrapOperation(
	//$$ 		method = "lambda$sendShape$4",
	//$$ 		at = @At(
	//$$ 				value = "INVOKE",
	//$$ 				target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V"
	//$$ 		),
	//$$ 		remap = false
	//$$ )
	//$$ private static void playerAttach_routeVanillaParticles(Consumer<ServerPlayer> particles, Object value, Operation<Void> original)
	//$$ {
	//$$ 	ServerPlayer recipient = PlayerAttachmentManager.getInstance().getLoggerParticleRecipient((ServerPlayer)value);
	//$$ 	if (recipient != null)
	//$$ 	{
	//$$ 		original.call(particles, recipient);
	//$$ 	}
	//$$ }
	//#else
	// Carpet splits recipients into modded clients (first add) and vanilla particle recipients (second add).
	@WrapOperation(
			method = "sendShape",
			at = @At(
					value = "INVOKE",
					target = "Ljava/util/List;add(Ljava/lang/Object;)Z",
					ordinal = 1
			),
			remap = false
	)
	private static boolean playerAttach_routeVanillaParticles(List<ServerPlayer> list, Object value, Operation<Boolean> original)
	{
		ServerPlayer recipient = PlayerAttachmentManager.getInstance().getLoggerParticleRecipient((ServerPlayer)value);
		return recipient != null && original.call(list, recipient);
	}
	//#endif
}
