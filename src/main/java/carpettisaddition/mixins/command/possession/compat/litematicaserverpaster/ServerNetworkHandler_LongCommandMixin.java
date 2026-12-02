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

package carpettisaddition.mixins.command.possession.compat.litematicaserverpaster;

import carpettisaddition.commands.possession.PossessionAccess;
import carpettisaddition.utils.ModIds;
import com.llamalad7.mixinextras.sugar.Cancellable;
import com.llamalad7.mixinextras.sugar.Local;
import me.fallenbreath.conditionalmixin.api.annotation.Condition;
import me.fallenbreath.conditionalmixin.api.annotation.Restriction;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Restriction(require = @Condition(value = ModIds.litematica_server_paster, versionPredicates = ">=1.1.0"))
@Pseudo
@Mixin(targets = "me.fallenbreath.lmspaster.network.ServerNetworkHandler", remap = false)
public abstract class ServerNetworkHandler_LongCommandMixin
{
	@ModifyVariable(method = "handleClientPacket", at = @At("STORE"), ordinal = 0)
	private static int possession_filterLongCommandFragment(int packetId, @Local(argsOnly = true) ServerPlayer player, @Cancellable CallbackInfo ci)
	{
		// Paster uses IDs 2, 3 and 4 for START, CONTENT and END.
		if (packetId >= 2 && packetId <= 4 && PossessionAccess.isClientSwitchPending(player.connection))
		{
			ci.cancel();
		}
		return packetId;
	}
}
