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
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

//#if MC < 1.21.2 || MC >= 1.21.11
import net.minecraft.world.entity.Entity;
//#endif

//#if MC < 26.2
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#endif

//#if MC >= 1.21.2
//$$ import net.minecraft.world.level.portal.TeleportTransition;
//#elseif MC >= 1.21
//$$ import net.minecraft.world.level.portal.DimensionTransition;
//#endif

//#if MC >= 1.20.2
//$$ import net.minecraft.server.level.ClientInformation;
//#endif

/**
 * mc >= 1.19.4: subproject 1.19.4                 <--------
 * mc <  1.19.4: subproject 1.15.2 (main project)
 */
@Mixin(EntityPlayerMPFake.class)
public abstract class EntityPlayerMPFakeMixin extends ServerPlayer
{
	protected EntityPlayerMPFakeMixin(
			MinecraftServer server,
			ServerLevel level,
			GameProfile profile
			//#if MC >= 1.20.2
			//$$ , ClientInformation information
			//#endif
	)
	{
		super(server, level, profile
				//#if MC >= 1.20.2
				//$$ , information
				//#endif
		);
	}

	//#if MC < 26.2
	@Inject(method = "checkFallDamage", at = @At("HEAD"), cancellable = true)
	private void playerAttach_checkControlledPlayerFallDamage(double deltaY, boolean onGround, BlockState state, BlockPos pos, CallbackInfo ci)
	{
		if (PlayerAttachmentManager.getInstance().isClientControlledFakePlayer(this))
		{
			// The real movement listener handles fall damage. Since 1.21.4 Carpet would recurse here.
			super.checkFallDamage(deltaY, onGround, state, pos);
			ci.cancel();
		}
	}
	//#endif

	// The real client acknowledges dimension changes and sends its own respawn request.
	@Inject(
			//#if MC >= 1.21.2
			//$$ method = "teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/server/level/ServerPlayer;",
			//#elseif MC >= 1.21
			//$$ method = "changeDimension(Lnet/minecraft/world/level/portal/DimensionTransition;)Lnet/minecraft/world/entity/Entity;",
			//#else
			method = "changeDimension(Lnet/minecraft/server/level/ServerLevel;)Lnet/minecraft/world/entity/Entity;",
			//#endif
			at = @At("HEAD"),
			cancellable = true
	)
	//#if MC >= 1.21.2
	//$$ private void playerAttach_teleportControlledPlayer(TeleportTransition destination, CallbackInfoReturnable<ServerPlayer> cir)
	//#elseif MC >= 1.21
	//$$ private void playerAttach_teleportControlledPlayer(DimensionTransition destination, CallbackInfoReturnable<Entity> cir)
	//#else
	private void playerAttach_teleportControlledPlayer(ServerLevel destination, CallbackInfoReturnable<Entity> cir)
	//#endif
	{
		if (PlayerAttachmentManager.getInstance().isClientControlledFakePlayer(this))
		{
			//#if MC >= 1.21.2
			//$$ cir.setReturnValue(super.teleport(destination));
			//#else
			cir.setReturnValue(super.changeDimension(destination));
			//#endif
		}
	}

	//#if MC >= 1.21.11
	//$$ @Inject(method = "startRiding(Lnet/minecraft/world/entity/Entity;ZZ)Z", at = @At("HEAD"), cancellable = true)
	//$$ private void playerAttach_mountControlledPlayer(Entity vehicle, boolean force, boolean sendEventAndTriggers, CallbackInfoReturnable<Boolean> cir)
	//$$ {
	//$$ 	if (PlayerAttachmentManager.getInstance().isClientControlledFakePlayer(this))
	//$$ 	{
	//$$ 		cir.setReturnValue(super.startRiding(vehicle, force, sendEventAndTriggers));
	//$$ 	}
	//$$ }
	//#endif
}
