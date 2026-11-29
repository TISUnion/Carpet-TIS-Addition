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

package carpettisaddition.mixins.command.possession.reconfiguration;

import carpettisaddition.commands.possession.connection.PossessionReconfiguration;
import carpettisaddition.commands.possession.interfaces.ServerGamePacketListenerImplWithPossession;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

//#if MC >= 1.20.5
//$$ import com.llamalad7.mixinextras.injector.ModifyReceiver;
//#endif

/**
 * mc >= 1.20.2: subproject 1.20.2                 <--------
 * mc <  1.20.2: subproject 1.15.2 (main project)
 */
@Mixin(ServerCommonPacketListenerImpl.class)
public abstract class ServerCommonPacketListenerImplMixin
{
	//#if MC >= 1.20.5
	//$$ // FinishConfiguration removes the encoder until the client acknowledges. Use the active listener's terminal-packet check.
	//$$ @ModifyReceiver(
	//$$ 		method = "keepConnectionAlive",
	//$$ 		at = @At(
	//$$ 				value = "INVOKE",
	//$$ 				target = "Lnet/minecraft/server/network/ServerCommonPacketListenerImpl;checkIfClosed(J)Z"
	//$$ 		)
	//$$ )
	//$$ private ServerCommonPacketListenerImpl possession_useConfigurationListenerForClosedCheck(ServerCommonPacketListenerImpl listener, long now)
	//$$ {
	//$$ 	if (listener instanceof ServerGamePacketListenerImpl gameListener)
	//$$ 	{
	//$$ 		PossessionReconfiguration configuration = ((ServerGamePacketListenerImplWithPossession)gameListener).getPossessionState$TISCM().getReconfiguration();
	//$$ 		if (configuration != null)
	//$$ 		{
	//$$ 			return configuration;
	//$$ 		}
	//$$ 	}
	//$$ 	return listener;
	//$$ }
	//$$
	//#endif
}
