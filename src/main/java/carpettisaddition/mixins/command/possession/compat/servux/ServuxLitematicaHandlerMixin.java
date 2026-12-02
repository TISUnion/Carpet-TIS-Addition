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

package carpettisaddition.mixins.command.possession.compat.servux;

import carpettisaddition.commands.possession.PossessionAccess;
import carpettisaddition.commands.possession.compat.servux.ServuxLitematicaUploadHelper;
import carpettisaddition.utils.ModIds;
import com.llamalad7.mixinextras.sugar.Local;
import me.fallenbreath.conditionalmixin.api.annotation.Condition;
import me.fallenbreath.conditionalmixin.api.annotation.Restriction;
import net.minecraft.server.level.ServerPlayer;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;
import java.util.Map;

@Restriction(require = @Condition(ModIds.servux))
@Pseudo
@Mixin(targets = "fi.dy.masa.servux.network.packet.ServuxLitematicaHandler", remap = false)
public abstract class ServuxLitematicaHandlerMixin
{
	@Inject(method = "<init>", at = @At("RETURN"))
	private void possession_bindUploadSessions(CallbackInfo ci) throws ReflectiveOperationException
	{
		// The field descriptor changed from Map to ConcurrentHashMap between Servux releases.
		Field readingSessionKeys = ServuxLitematicaHandlerMixin.class.getDeclaredField("readingSessionKeys");
		readingSessionKeys.setAccessible(true);
		ServuxLitematicaUploadHelper.setReadingSessionKeys((Map<?, ?>)readingSessionKeys.get(this));
	}

	@Inject(
			method = "decodeServerData",
			at = @At(
					value = "FIELD",
					target = "readingSessionKeys",
					opcode = Opcodes.GETFIELD,
					ordinal = 0
			),
			cancellable = true
	)
	private void possession_skipUploadDuringSwitch(CallbackInfo ci, @Local(argsOnly = true) ServerPlayer player)
	{
		if (PossessionAccess.isClientSwitchPending(player.connection))
		{
			ci.cancel();
		}
	}
}
