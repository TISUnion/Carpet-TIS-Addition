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

import carpettisaddition.commands.playerattach.PlayerAttachManager;
import com.bawnorton.mixinsquared.TargetHandler;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 *         mc >= 26.2: subproject 26.2                   <--------
 * 1.21 <= mc <  26.2: subproject 1.21.1
 *         mc <  1.21: subproject 1.15.2 (main project)
 */
@Mixin(value = ServerPlayer.class, priority = 1500)
public abstract class ServerPlayer_KnownMovementMixin
{
	// Carpet already replaces the client movement field read in both getters.
	@TargetHandler(
			mixin = "carpet.mixins.ServerPlayer_fakeLastMovementMixin",
			name = "bypassClientMovementInfo"
	)
	@ModifyExpressionValue(
			method = "@MixinSquared:Handler",
			at = @At(
					value = "CONSTANT",
					args = "classValue=carpet.patches.EntityPlayerMPFake"
			),
			allow = 1
	)
	private boolean playerAttach_useServerMovement(boolean original)
	{
		return PlayerAttachManager.getInstance().usesFakePlayerMovement((ServerPlayer)(Object)this, original);
	}
}
