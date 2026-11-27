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

package carpettisaddition.mixins.command.playerattach.tracking;

import carpet.patches.EntityPlayerMPFake;
import carpettisaddition.commands.playerattach.PlayerAttachmentManager;
import com.llamalad7.mixinextras.injector.ModifyReceiver;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * mc >= 1.20.2: subproject 1.20.2                 <--------
 * mc <  1.20.2: subproject 1.15.2 (main project)
 */
@Mixin(ChunkMap.class)
public abstract class ChunkMapMixin
{
	@ModifyReceiver(
			method = "getPlayerViewDistance",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/server/level/ServerPlayer;requestedViewDistance()I"
			)
	)
	private ServerPlayer playerAttach_useAccountViewDistance(ServerPlayer player)
	{
		return player instanceof EntityPlayerMPFake ? PlayerAttachmentManager.getInstance().getAccountPlayer(player) : player;
	}
}
