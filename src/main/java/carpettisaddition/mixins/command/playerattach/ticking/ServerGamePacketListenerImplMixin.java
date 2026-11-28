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

import carpettisaddition.commands.playerattach.PlayerAttachManager;
import carpettisaddition.commands.playerattach.PlayerAttachSession;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin
{
	// Finish the controlled player's movement checks before ticking the original player.
	@Inject(method = "tick", at = @At("RETURN"))
	private void playerAttach_tickOriginalPlayer(CallbackInfo ci)
	{
		PlayerAttachSession session = PlayerAttachManager.getInstance().findSessionByConnection((ServerGamePacketListenerImpl)(Object)this);
		if (session != null)
		{
			//#if MC >= 1.21.9
			//$$ if (session.getOriginalPlayer().level().getServer().isPaused())
			//$$ {
			//$$ 	return;
			//$$ }
			//#endif
			session.tickOriginalPlayer();
		}
	}
}
