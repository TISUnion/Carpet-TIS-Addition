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

package carpettisaddition.mixins.command.possession.account;

import carpettisaddition.commands.possession.PossessionManager;
import carpettisaddition.commands.possession.PossessionSession;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReceiver;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.UUID;

//#if MC >= 1.21.5
//$$ import org.spongepowered.asm.mixin.injection.Slice;
//#endif

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin
{
	@ModifyExpressionValue(
			method = {
					"handleClientInformation",
					//#if MC >= 26.4
					//$$ "performSignedChatCommand",
					//#endif
					//#if MC < 26.3
					"handleCustomCommandSuggestions",
					//#endif
					//#if MC >= 1.20.5
					//$$ "handleDebugSampleSubscription",
					//$$ "performUnsignedChatCommand",
					//#endif
					//#if MC >= 1.20.2
					//$$ "playerProfile",
					//#else
					"isSingleplayerOwner",
					//#endif
					//#if MC >= 1.19.4
					//$$ "parseCommand",
					//$$ "broadcastChatMessage",
					//$$ "detectRateSpam",
					//$$ "handleMessageDecodeFailure"
					//#else
					"handleCommand",
					//#if MC >= 1.17.1
					//$$ // method_33798 selects the filtered chat message for each recipient.
					//$$ "method_33798",
					//$$ "handleChat(Lnet/minecraft/server/network/TextFilter$FilteredText;)V"
					//#elseif MC >= 1.16.5
					//$$ "handleChat(Ljava/lang/String;)V"
					//#else
					"handleChat"
					//#endif
					//#endif
			},
			at = @At(
					value = "FIELD",
					target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;player:Lnet/minecraft/server/level/ServerPlayer;"
			)
	)
	private ServerPlayer possession_useAccountIdentity(ServerPlayer player)
	{
		return PossessionManager.getInstance().getAccountPlayer(player);
	}

	@ModifyReceiver(
			method = "tick",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/server/level/ServerPlayer;getLastActionTime()J"
			)
	)
	private ServerPlayer possession_checkAccountIdleTime(ServerPlayer player)
	{
		return PossessionManager.getInstance().getAccountPlayer(player);
	}

	@ModifyReceiver(
			//#if MC >= 1.19.4
			//$$ method = "tryHandleChat",
			//#elseif MC >= 1.17.1
			//$$ method = "handleChat(Lnet/minecraft/server/network/TextFilter$FilteredText;)V",
			//#elseif MC >= 1.16.5
			//$$ method = "handleChat(Ljava/lang/String;)V",
			//#else
			method = "handleChat(Lnet/minecraft/network/protocol/game/ServerboundChatPacket;)V",
			//#endif
			at = @At(
					value = "INVOKE",
					// The call site keeps this owner after send moves to ServerCommonPacketListenerImpl.
					//#disable-remap
					target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;send(Lnet/minecraft/network/protocol/Packet;)V"
					//#enable-remap
			)
	)
	private ServerGamePacketListenerImpl possession_sendHiddenChatFeedbackToAccount(ServerGamePacketListenerImpl listener, Packet<?> packet)
	{
		PossessionSession session = PossessionManager.getInstance().findSessionByGameListener(listener);
		return session == null ? listener : session.getOriginalPlayer().connection;
	}

	@ModifyReceiver(
			method = {"handleSetCommandBlock", "handleSetCommandMinecart"},
			at = @At(
					value = "INVOKE",
					//#if MC >= 1.19
					//$$ target = "Lnet/minecraft/server/level/ServerPlayer;sendSystemMessage(Lnet/minecraft/network/chat/Component;)V"
					//#elseif MC >= 1.16.5
					//$$ target = "Lnet/minecraft/server/level/ServerPlayer;sendMessage(Lnet/minecraft/network/chat/Component;Ljava/util/UUID;)V"
					//#else
					target = "Lnet/minecraft/server/level/ServerPlayer;sendMessage(Lnet/minecraft/network/chat/Component;)V"
					//#endif
			)
	)
	private ServerPlayer possession_sendOperationFeedbackToOriginalPlayer(
			ServerPlayer player,
			Component message
			//#if MC >= 1.16.5 && MC < 1.19
			//$$ , UUID sender
			//#endif
	)
	{
		return PossessionManager.getInstance().getAccountPlayer(player);
	}

	@ModifyReceiver(
			method = "handleSetStructureBlock",
			//#if MC >= 26.1
			//$$ require = 8,
			//#endif
			at = @At(
					value = "INVOKE",
					//#if MC >= 26.1
					//$$ target = "Lnet/minecraft/server/level/ServerPlayer;sendSystemMessage(Lnet/minecraft/network/chat/Component;)V"
					//#else
					target = "Lnet/minecraft/server/level/ServerPlayer;displayClientMessage(Lnet/minecraft/network/chat/Component;Z)V"
					//#endif
			)
	)
	private ServerPlayer possession_sendStructureBlockFeedbackToAccount(
			ServerPlayer player,
			Component message
			//#if MC < 26.1
			, boolean overlay
			//#endif
	)
	{
		//#if MC < 26.1
		if (overlay)
		{
			return player;
		}
		//#endif
		return PossessionManager.getInstance().getAccountPlayer(player);
	}

	//#if MC >= 1.21.5
	//$$ // These four actions capture player::sendSystemMessage for their result.
	//$$ @ModifyExpressionValue(
	//$$ 		method = "handleTestInstanceBlockAction",
	//$$ 		at = @At(
	//$$ 				value = "FIELD",
	//$$ 				target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;player:Lnet/minecraft/server/level/ServerPlayer;"
	//$$ 		),
	//$$ 		slice = @Slice(
	//$$ 				from = @At(
	//$$ 						value = "INVOKE",
	//$$ 						target = "Lnet/minecraft/world/level/block/entity/TestInstanceBlockEntity;set(Lnet/minecraft/world/level/block/entity/TestInstanceBlockEntity$Data;)V"
	//$$ 				),
	//$$ 				to = @At(
	//$$ 						value = "INVOKE",
	//$$ 						target = "Lnet/minecraft/world/level/block/entity/TestInstanceBlockEntity;runTest(Ljava/util/function/Consumer;)V"
	//$$ 				)
	//$$ 		),
	//$$ 		require = 4
	//$$ )
	//$$ private ServerPlayer possession_sendTestFeedbackToAccount(ServerPlayer player)
	//$$ {
	//$$ 	return PossessionManager.getInstance().getAccountPlayer(player);
	//$$ }
	//$$
	//#endif
}
