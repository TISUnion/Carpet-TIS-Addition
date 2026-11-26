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

package carpettisaddition.mixins.command.playerattach.connection;

import carpet.patches.EntityPlayerMPFake;
import carpettisaddition.commands.playerattach.PlayerAttachmentManager;
import com.bawnorton.mixinsquared.TargetHandler;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 *         mc >= 1.19.4: subproject 1.19.4
 * 1.15 <= mc <  1.19.4: subproject 1.15.2 (main project)  <--------
 *         mc <  1.15:   subproject 1.14.4
 */
@Mixin(value = ServerGamePacketListenerImpl.class, priority = 1500)
public abstract class CarpetCustomPayloadMixin
{
	@TargetHandler(
			//#if MC >= 1.18.2
			//$$ mixin = "carpet.mixins.ServerGamePacketListenerImplMixin",
			//#else
			mixin = "carpet.mixins.ServerPlayNetworkHandlerMixin",
			//#endif
			name = "onCustomCarpetPayload"
	)
	@ModifyExpressionValue(
			method = "@MixinSquared:Handler",
			at = @At(
					value = "FIELD",
					target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;player:Lnet/minecraft/server/level/ServerPlayer;"
			)
	)
	private ServerPlayer playerAttach_useAccountForCarpetPayload(ServerPlayer player)
	{
		if (player instanceof EntityPlayerMPFake)
		{
			return PlayerAttachmentManager.getInstance().getAccountPlayer((ServerGamePacketListenerImpl)(Object)this);
		}
		return player;
	}
}
