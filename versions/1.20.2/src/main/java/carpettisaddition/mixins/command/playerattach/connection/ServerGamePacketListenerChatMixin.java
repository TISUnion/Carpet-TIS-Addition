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
import carpettisaddition.commands.playerattach.PlayerAttachmentChat;
import carpettisaddition.commands.playerattach.PlayerAttachmentManager;
import carpettisaddition.utils.PlayerUtils;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.network.chat.LastSeenMessagesValidator;
import net.minecraft.network.chat.MessageSignatureCache;
import net.minecraft.network.chat.RemoteChatSession;
import net.minecraft.network.chat.SignedMessageChain;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.FutureChain;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.EnumSet;
import java.util.List;

//#if MC < 1.20.3
import java.util.concurrent.CompletableFuture;
//#endif

/**
 *          mc >= 1.20.2: subproject 1.20.2                 <--------
 * 1.19.4 <= mc < 1.20.2: subproject 1.19.4
 *          mc <  1.19.4: subproject 1.15.2 (main project)
 *
 * The configuration handshake separates the old and new acknowledgement windows.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerChatMixin implements PlayerAttachmentChat
{
	@Shadow @Final @Mutable private LastSeenMessagesValidator lastSeenMessages;
	@Shadow @Final @Mutable private MessageSignatureCache messageSignatureCache;
	@Shadow @Final private FutureChain chatMessageChain;
	@Shadow private SignedMessageChain.Decoder signedMessageDecoder;
	@Shadow @Nullable private RemoteChatSession chatSession;
	//#if MC >= 1.21.5
	//$$ @Shadow private int nextChatIndex;
	//#endif

	@Override
	public void resetChatForLogin$TISCM(ServerPlayer account)
	{
		MinecraftServer server = PlayerUtils.getServerFromPlayer(account);
		this.lastSeenMessages = new LastSeenMessagesValidator(20);
		this.messageSignatureCache = MessageSignatureCache.createDefault();
		//#if MC >= 1.21.5
		//$$ this.nextChatIndex = 0;
		//#endif
		if (this.chatSession != null)
		{
			this.chatSession = null;
			//#if MC >= 1.20.3
			//$$ this.chatMessageChain.append(() -> {
			//#else
			this.chatMessageChain.append(executor -> {
			//#endif
				account.setChatSession(null);
				server.getPlayerList().broadcastAll(new ClientboundPlayerInfoUpdatePacket(EnumSet.of(ClientboundPlayerInfoUpdatePacket.Action.INITIALIZE_CHAT), List.of(account)));
				//#if MC < 1.20.3
				return CompletableFuture.completedFuture(null);
				//#endif
			});
		}
		//#if MC >= 1.20.3
		//$$ this.signedMessageDecoder = SignedMessageChain.Decoder.unsigned(account.getUUID(), server::enforceSecureProfile);
		//#else
		this.signedMessageDecoder = server.enforceSecureProfile() ? SignedMessageChain.Decoder.REJECT_ALL : SignedMessageChain.Decoder.unsigned(account.getUUID());
		//#endif
	}

	// Include the callbacks that decorate public messages and publish the validated session.
	@ModifyExpressionValue(
			method = {
					"tryHandleChat",
					"filterTextPacket(Ljava/lang/Object;Ljava/util/function/BiFunction;)Ljava/util/concurrent/CompletableFuture;",
					"method_44900",
					"handleChatSessionUpdate",
					"resetPlayerChatState",
					//#if MC >= 1.20.3
					//$$ "method_54439"
					//#else
					"method_46366"
					//#endif
			},
			at = @At(
					value = "FIELD",
					target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;player:Lnet/minecraft/server/level/ServerPlayer;"
			)
	)
	private ServerPlayer playerAttach_readChatAccount(ServerPlayer player)
	{
		if (player instanceof EntityPlayerMPFake)
		{
			return PlayerAttachmentManager.getInstance().getAccountPlayer((ServerGamePacketListenerImpl)(Object)this);
		}
		return player;
	}
}
