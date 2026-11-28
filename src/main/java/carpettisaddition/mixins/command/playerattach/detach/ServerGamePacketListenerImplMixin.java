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

package carpettisaddition.mixins.command.playerattach.detach;

import carpettisaddition.commands.playerattach.PlayerAttachManager;
import carpettisaddition.commands.playerattach.PlayerAttachSession;
import carpettisaddition.commands.playerattach.interfaces.ServerGamePacketListenerImplWithPlayerAttach;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// smaller priority to make this execute before Carpet's logout callback
@Mixin(value = ServerGamePacketListenerImpl.class, priority = 900)
public abstract class ServerGamePacketListenerImplMixin
{
	@Inject(method = "onDisconnect", at = @At("HEAD"))
	private void playerAttach_restoreBeforeLogout(CallbackInfo ci)
	{
		ServerGamePacketListenerImpl listener = (ServerGamePacketListenerImpl)(Object)this;
		PlayerAttachSession session = PlayerAttachManager.getInstance().findSessionByConnection(listener);
		if (session != null)
		{
			session.detachWithoutClientSync();
		}
		else
		{
			((ServerGamePacketListenerImplWithPlayerAttach)listener).getPlayerAttachState$TISCM().finishClientSwitch(listener);
		}
	}
}
