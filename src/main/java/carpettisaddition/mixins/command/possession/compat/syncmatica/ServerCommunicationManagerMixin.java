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

package carpettisaddition.mixins.command.possession.compat.syncmatica;

import carpettisaddition.commands.possession.connection.DetachedPlayerNetworkHandler;
import carpettisaddition.utils.ModIds;
import me.fallenbreath.conditionalmixin.api.annotation.Condition;
import me.fallenbreath.conditionalmixin.api.annotation.Restriction;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Restriction(require = {
		@Condition(value = "syncmatica", versionPredicates = ">=0.3.20"),
		@Condition(value = ModIds.minecraft, versionPredicates = ">=1.21.11")
})
@Pseudo
@Mixin(targets = "ch.endte.syncmatica.communication.ServerCommunicationManager", remap = false)
public abstract class ServerCommunicationManagerMixin
{
	@Inject(method = "onPlayerJoin", at = @At("HEAD"), cancellable = true)
	private void possession_skipDetachedListener(@Coerce Object target, ServerPlayer player, CallbackInfo ci)
	{
		if (player.connection instanceof DetachedPlayerNetworkHandler)
		{
			ci.cancel();
		}
	}
}
