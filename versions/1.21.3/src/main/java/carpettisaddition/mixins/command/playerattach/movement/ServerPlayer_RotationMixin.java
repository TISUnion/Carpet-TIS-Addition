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

import carpettisaddition.commands.playerattach.connection.DetachedPlayerNetworkHandler;
import carpettisaddition.commands.playerattach.interfaces.ServerGamePacketListenerImplWithPlayerAttach;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 *           mc >= 1.21.9: subproject 1.21.10
 * 1.21.2 <= mc <  1.21.9: subproject 1.21.3                 <--------
 *           mc <  1.21.2: subproject 1.15.2 (main project)
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayer_RotationMixin extends Entity
{
	@Shadow public ServerGamePacketListenerImpl connection;

	protected ServerPlayer_RotationMixin(EntityType<?> type, Level level)
	{
		super(type, level);
	}

	@Inject(method = "forceSetRotation", at = @At("HEAD"), cancellable = true)
	private void playerAttach_applyRotationWithoutClient(float yaw, float pitch, CallbackInfo ci)
	{
		// ServerPlayer normally waits for the play client to report its new rotation.
		if (this.connection instanceof DetachedPlayerNetworkHandler || ((ServerGamePacketListenerImplWithPlayerAttach)this.connection).getPlayerAttachState$TISCM().getReconfiguration() != null)
		{
			super.forceSetRotation(yaw, pitch);
			ci.cancel();
		}
	}
}
