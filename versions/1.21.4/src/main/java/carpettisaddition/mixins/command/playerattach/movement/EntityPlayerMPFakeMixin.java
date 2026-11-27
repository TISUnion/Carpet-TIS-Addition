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

import carpet.patches.EntityPlayerMPFake;
import carpettisaddition.commands.playerattach.PlayerAttachmentManager;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * mc >= 1.21.4: subproject 1.21.4                 <--------
 * mc <  1.21.4: subproject 1.15.2 (main project)
 */
@Mixin(EntityPlayerMPFake.class)
public abstract class EntityPlayerMPFakeMixin extends ServerPlayer
{
	protected EntityPlayerMPFakeMixin(MinecraftServer server, ServerLevel level, GameProfile profile, ClientInformation information)
	{
		super(server, level, profile, information);
	}

	@Inject(method = "checkFallDamage", at = @At("HEAD"), cancellable = true)
	private void playerAttach_checkControlledPlayerFallDamage(double deltaY, boolean onGround, BlockState state, BlockPos pos, CallbackInfo ci)
	{
		if (PlayerAttachmentManager.getInstance().isClientControlledFakePlayer(this))
		{
			// The movement listener already called Entity.doCheckFallDamage. Carpet would call it again here.
			super.checkFallDamage(deltaY, onGround, state, pos);
			ci.cancel();
		}
	}
}
