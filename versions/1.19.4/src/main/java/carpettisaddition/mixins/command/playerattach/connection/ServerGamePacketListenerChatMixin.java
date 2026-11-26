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

import carpettisaddition.commands.playerattach.PlayerAttachmentChat;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.datafixers.util.Pair;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.LastSeenMessagesValidator;
import net.minecraft.network.chat.MessageSignatureCache;
import net.minecraft.network.chat.RemoteChatSession;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundPingPacket;
import net.minecraft.network.protocol.game.ServerboundChatSessionUpdatePacket;
import net.minecraft.network.protocol.game.ServerboundPongPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.FutureChain;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ThreadLocalRandom;

/**
 * mc <  1.19.4: subproject 1.15.2 (main project)
 * mc >= 1.19.4: subproject 1.19.4                  <--------
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerChatMixin implements PlayerAttachmentChat
{
	@Shadow @Final @Mutable private LastSeenMessagesValidator lastSeenMessages;
	@Shadow @Final @Mutable private MessageSignatureCache messageSignatureCache;
	@Shadow @Final private FutureChain chatMessageChain;
	@Shadow @Nullable private RemoteChatSession chatSession;
	@Shadow public abstract void send(Packet<?> packet);

	@Unique private volatile ServerPlayer chatAccount$TISCM;
	@Unique private LastSeenMessagesValidator outgoingChatAcks$TISCM;
	@Unique private volatile Queue<Pair<Integer, LastSeenMessagesValidator>> pendingChatResets$TISCM;
	@Unique private boolean expectingChatSession$TISCM;
	@Unique private RemoteChatSession pendingAnnouncement$TISCM;
	@Unique private Set<UUID> retiredChatSessions$TISCM;

	@Override
	public void setChatAccount$TISCM(@Nullable ServerPlayer account)
	{
		this.chatAccount$TISCM = account;
	}

	@Override
	public void sendPlayerLogin$TISCM(ClientboundLoginPacket packet)
	{
		// ClientPacketListener.handleLogin resets both receive-side caches on the client thread.
		this.messageSignatureCache = MessageSignatureCache.createDefault();
		this.outgoingChatAcks$TISCM = new LastSeenMessagesValidator(20);
		this.expectingChatSession$TISCM = true;
		if (this.pendingChatResets$TISCM == null)
		{
			this.pendingChatResets$TISCM = new ConcurrentLinkedQueue<>();
		}
		int id = ThreadLocalRandom.current().nextInt();
		this.pendingChatResets$TISCM.add(Pair.of(id, this.outgoingChatAcks$TISCM));
		this.send(new ClientboundBundlePacket(List.of(packet, new ClientboundPingPacket(id))));
	}

	// After Login, newly sent messages already belong to the new client acknowledgement window.
	@ModifyExpressionValue(method = "addPendingMessage", at = @At(value = "FIELD", target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;lastSeenMessages:Lnet/minecraft/network/chat/LastSeenMessagesValidator;"))
	private LastSeenMessagesValidator playerAttach_recordOnCurrentWindow(LastSeenMessagesValidator vanilla)
	{
		return this.outgoingChatAcks$TISCM == null ? vanilla : this.outgoingChatAcks$TISCM;
	}

	// Pong and chat acknowledgements are handled in wire order on this connection's network thread.
	@Inject(method = "handlePong", at = @At("HEAD"))
	private void playerAttach_acceptNewChatWindow(ServerboundPongPacket packet, CallbackInfo ci)
	{
		if (this.pendingChatResets$TISCM != null)
		{
			Pair<Integer, LastSeenMessagesValidator> reset = this.pendingChatResets$TISCM.peek();
			if (reset != null && reset.getFirst() == packet.getId())
			{
				this.lastSeenMessages = this.pendingChatResets$TISCM.remove().getSecond();
			}
		}
	}

	// method_44900 decorates a public message; method_46366 publishes the validated session.
	@ModifyExpressionValue(method = {"tryHandleChat", "filterTextPacket(Ljava/lang/Object;Ljava/util/function/BiFunction;)Ljava/util/concurrent/CompletableFuture;",
			"method_44900", "handleChatSessionUpdate", "resetPlayerChatState", "method_46366"},
			at = @At(value = "FIELD", target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;player:Lnet/minecraft/server/level/ServerPlayer;"))
	private ServerPlayer playerAttach_readChatAccount(ServerPlayer player)
	{
		ServerPlayer account = this.chatAccount$TISCM;
		return account == null ? player : account;
	}

	@ModifyExpressionValue(method = "handleChatSessionUpdate", at = @At(value = "INVOKE", target = "Ljava/util/Objects;equals(Ljava/lang/Object;Ljava/lang/Object;)Z"))
	private boolean playerAttach_checkRenewedSession(boolean sameKey, ServerboundChatSessionUpdatePacket packet)
	{
		UUID id = packet.chatSession().sessionId();
		return sameKey && !(this.expectingChatSession$TISCM && this.chatSession != null && !id.equals(this.chatSession.sessionId())
				&& (this.retiredChatSessions$TISCM == null || !this.retiredChatSessions$TISCM.contains(id)));
	}

	@Inject(method = "resetPlayerChatState", at = @At("HEAD"))
	private void playerAttach_recordValidatedSession(RemoteChatSession session, CallbackInfo ci)
	{
		if (this.chatSession != null && !this.chatSession.profilePublicKey().equals(session.profilePublicKey()))
		{
			this.retiredChatSessions$TISCM = null;
		}
		else if (this.expectingChatSession$TISCM && this.chatSession != null)
		{
			if (this.retiredChatSessions$TISCM == null)
			{
				this.retiredChatSessions$TISCM = new HashSet<>();
			}
			this.retiredChatSessions$TISCM.add(this.chatSession.sessionId());
		}
		if (this.expectingChatSession$TISCM)
		{
			this.pendingAnnouncement$TISCM = session;
			this.expectingChatSession$TISCM = false;
		}
	}

	@ModifyExpressionValue(method = "parseCommand", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;createCommandSourceStack()Lnet/minecraft/commands/CommandSourceStack;"))
	private CommandSourceStack playerAttach_orderCommandsAfterSessionUpdate(CommandSourceStack source)
	{
		return this.pendingAnnouncement$TISCM == null ? source : source.withChatMessageChainer(this.chatMessageChain);
	}

	@Inject(method = "method_46366", at = @At("RETURN"))
	private void playerAttach_finishSessionAnnouncement(RemoteChatSession session, java.util.concurrent.Executor executor, CallbackInfoReturnable<CompletableFuture<?>> cir)
	{
		if (session == this.pendingAnnouncement$TISCM)
		{
			this.pendingAnnouncement$TISCM = null;
		}
	}
}
