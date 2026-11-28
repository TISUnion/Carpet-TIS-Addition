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

import carpettisaddition.commands.playerattach.interfaces.ServerGamePacketListenerImplWithPlayerAttach;
import carpettisaddition.commands.playerattach.PlayerAttachManager;
import carpettisaddition.commands.playerattach.PlayerAttachSession;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;

//#if MC >= 1.21
//$$ import net.minecraft.network.DisconnectionDetails;
//#endif

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin
{
	// Wrap the method body, including Carpet's onPlayerLoggedOut and scarpet HEAD injections.
	@WrapMethod(method = "onDisconnect")
	private void playerAttach_restoreBeforeLogout(
			//#if MC >= 1.21
			//$$ DisconnectionDetails reason,
			//#else
			Component reason,
			//#endif
			Operation<Void> original
	)
	{
		ServerGamePacketListenerImpl listener = (ServerGamePacketListenerImpl)(Object)this;
		PlayerAttachSession session = PlayerAttachManager.getInstance().findSessionByConnection(listener);
		if (session != null)
		{
			session.detachWithoutClientSync();
		}
		((ServerGamePacketListenerImplWithPlayerAttach)listener).getPlayerAttachState$TISCM().finishClientSwitch(listener);
		original.call(reason);
	}
}
