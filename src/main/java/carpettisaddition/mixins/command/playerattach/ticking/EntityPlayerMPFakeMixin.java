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

package carpettisaddition.mixins.command.playerattach.ticking;

import carpet.patches.EntityPlayerMPFake;
import carpettisaddition.commands.playerattach.PlayerAttachManager;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityPlayerMPFake.class)
public abstract class EntityPlayerMPFakeMixin
{
	@WrapWithCondition(
			method = "tick",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;resetPosition()V"
			)
	)
	private boolean playerAttach_allowFakePositionReset(ServerGamePacketListenerImpl listener)
	{
		return !PlayerAttachManager.getInstance().isClientControlledFakePlayer((ServerPlayer)(Object)this);
	}

	@WrapWithCondition(
			method = "tick",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/server/level/ServerChunkCache;move(Lnet/minecraft/server/level/ServerPlayer;)V"
			)
	)
	private boolean playerAttach_allowFakeTrackingUpdate(ServerChunkCache chunks, ServerPlayer player)
	{
		return !PlayerAttachManager.getInstance().isClientControlledFakePlayer(player);
	}

	//#if MC >= 1.17.1 && MC < 1.19.4
	//$$ // The real listener clears the dimension-change flag when the client confirms its teleport.
	//$$ @WrapWithCondition(
	//$$ 		method = "tick",
	//$$ 		at = @At(
	//$$ 				value = "INVOKE",
	//$$ 				target = "Lcarpet/patches/EntityPlayerMPFake;hasChangedDimension()V"
	//$$ 		)
	//$$ )
	//$$ private boolean playerAttach_allowFakeDimensionChangeCompletion(EntityPlayerMPFake player)
	//$$ {
	//$$ 	return !PlayerAttachManager.getInstance().isClientControlledFakePlayer(player);
	//$$ }
	//$$
	//#endif
}
