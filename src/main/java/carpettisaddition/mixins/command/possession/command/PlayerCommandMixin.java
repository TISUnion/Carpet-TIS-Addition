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

package carpettisaddition.mixins.command.possession.command;

import carpet.commands.PlayerCommand;
import carpettisaddition.CarpetTISAdditionSettings;
import carpettisaddition.commands.possession.PossessionCommand;
import carpettisaddition.utils.command.CommandNodeUtils;
import com.llamalad7.mixinextras.injector.ModifyReceiver;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import static net.minecraft.commands.Commands.literal;

@Mixin(PlayerCommand.class)
public abstract class PlayerCommandMixin
{
	@ModifyReceiver(
			method = "register",
			at = @At(
					value = "INVOKE",
					target = "Lcom/mojang/brigadier/builder/RequiredArgumentBuilder;suggests(Lcom/mojang/brigadier/suggestion/SuggestionProvider;)Lcom/mojang/brigadier/builder/RequiredArgumentBuilder;",
					ordinal = 0,
					remap = false
			),
			remap = false
	)
	private static RequiredArgumentBuilder<CommandSourceStack, ?> possession_registerAttachCommand(RequiredArgumentBuilder<CommandSourceStack, ?> node, SuggestionProvider<?> provider)
	{
		return node.then(literal("attach").
				requires(CommandNodeUtils.commandPermission(() -> CarpetTISAdditionSettings.commandPossession)).
				executes(PossessionCommand.getInstance()::attach)
		);
	}
}
