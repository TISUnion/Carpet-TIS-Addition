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

import carpet.network.ServerNetworkHandler;
import carpettisaddition.commands.playerattach.PlayerAttachmentAccess;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

//#if MC >= 1.19.4
//$$ import org.spongepowered.asm.mixin.injection.ModifyVariable;
//#endif

/**
 * mc >= 1.15: subproject 1.15.2 (main project)  <--------
 * mc <  1.15: subproject 1.14.4
 */
@Mixin(ServerNetworkHandler.class)
public abstract class CarpetServerNetworkHandlerMixin
{
	//#if MC >= 1.19.4
	//$$ @ModifyVariable(method = {"onHello", "handleClientCommand"}, at = @At("HEAD"), argsOnly = true, remap = false)
	//$$ private static ServerPlayer playerAttach_useAccountForCarpetRequest(ServerPlayer player)
	//$$ {
	//$$ 	return PlayerAttachmentAccess.getAccountPlayer(player);
	//$$ }
	//#endif

	@ModifyExpressionValue(
			//#if MC >= 1.16.5
			//$$ method = {
			//$$ 		"onHello",
			//$$ 		"handleClientCommand",
			//$$ 		"updateRuleWithConnectedClients",
			//$$ 		"updateTickSpeedToConnectedPlayers",
			//$$ 		"updateFrozenStateToConnectedPlayers",
			//$$ 		"updateSuperHotStateToConnectedPlayers",
			//$$ 		"updateTickPlayerActiveTimeoutToConnectedPlayers"
			//$$ },
			//#else
			method = {"onHello", "handleClientCommand", "updateRuleWithConnectedClients", "updateTickSpeedToConnectedPlayers"},
			//#endif
			at = @At(
					value = "FIELD",
					target = "Lnet/minecraft/server/level/ServerPlayer;connection:Lnet/minecraft/server/network/ServerGamePacketListenerImpl;"
			)
	)
	private static ServerGamePacketListenerImpl playerAttach_deliverCarpetProtocolUpdate(ServerGamePacketListenerImpl listener)
	{
		return PlayerAttachmentAccess.getClientListener(listener);
	}

	@ModifyExpressionValue(
			method = "sendCustomCommand",
			at = @At(
					value = "FIELD",
					target = "Lnet/minecraft/server/level/ServerPlayer;connection:Lnet/minecraft/server/network/ServerGamePacketListenerImpl;"
			)
	)
	private static ServerGamePacketListenerImpl playerAttach_deliverAccountShapes(ServerGamePacketListenerImpl listener, @Local(argsOnly = true) String command)
	{
		return "scShapes".equals(command) ? PlayerAttachmentAccess.getClientListener(listener) : listener;
	}

	@WrapWithCondition(
			method = "sendCustomCommand",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;send(Lnet/minecraft/network/protocol/Packet;)V"
			)
	)
	private static boolean playerAttach_allowShapeDelivery(
			ServerGamePacketListenerImpl listener,
			Packet<?> packet,
			@Local(argsOnly = true) ServerPlayer player,
			@Local(argsOnly = true) String command
	)
	{
		return !"scShapes".equals(command) || !PlayerAttachmentAccess.isClientControlledFakePlayer(player);
	}
}
