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

import carpettisaddition.commands.playerattach.DetachedPlayerNetworkHandler;
import carpettisaddition.commands.playerattach.PlayerAttachmentConnection;
import carpettisaddition.commands.playerattach.PlayerAttachmentManager;
import carpettisaddition.commands.playerattach.PlayerAttachmentSession;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReceiver;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundTeleportToEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

//#if MC >= 1.21.11
//$$ import org.spongepowered.asm.mixin.Shadow;
//#endif

//#if MC >= 1.21.5
//$$ import org.spongepowered.asm.mixin.injection.Slice;
//#endif

//#if MC >= 1.21
//$$ import net.minecraft.network.DisconnectionDetails;
//#endif

//#if MC < 1.20.2
import carpettisaddition.commands.playerattach.packet.PlayerAttachmentPacketRewriter;
import carpettisaddition.mixins.network.ServerPlayNetworkHandlerAccessor;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
//#endif

//#if MC >= 1.19.1 && MC < 1.20.2
//$$ import net.minecraft.network.PacketSendListener;
//#endif

//#if MC < 1.19.1
import io.netty.util.concurrent.Future;
import io.netty.util.concurrent.GenericFutureListener;
//#endif

//#if MC >= 1.16.4
//$$ import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
//$$ import com.llamalad7.mixinextras.sugar.Share;
//$$ import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
//$$ import net.minecraft.network.protocol.PacketUtils;
//$$ import net.minecraft.network.protocol.game.ServerGamePacketListener;
//$$ import net.minecraft.server.network.TextFilter;
//$$ import org.spongepowered.asm.mixin.injection.Coerce;
//$$ import org.spongepowered.asm.mixin.injection.ModifyArg;

//$$ import java.util.function.Consumer;
//#endif

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerMixin implements PlayerAttachmentConnection
{
	//#if MC >= 1.21.11
	//$$ @Shadow private boolean waitingForRespawn;
	//$$ @Shadow private int clientLoadedTimeoutTimer;
	//#endif

	@Unique private volatile boolean clientSwitchPending$TISCM;
	//#if MC >= 1.16.4
	//$$ @Unique private volatile int clientSwitchSeq$TISCM;
	//#endif
	//#if MC >= 1.16.4 && MC < 1.19.1
	//$$ @Unique private volatile ServerPlayer textFilterAccount$TISCM;
	//#endif

	@Override
	public void beginClientSwitch$TISCM(ServerPlayer account)
	{
		this.clientSwitchPending$TISCM = true;
		//#if MC >= 1.16.4
		//$$ this.clientSwitchSeq$TISCM++;
		//#endif
		//#if MC >= 1.16.4 && MC < 1.19.1
		//$$ this.textFilterAccount$TISCM = account;
		//#endif
	}

	@Override
	public void finishClientSwitch$TISCM()
	{
		if (!this.clientSwitchPending$TISCM)
		{
			return;
		}
		//#if MC >= 1.16.4 && MC < 1.19.1
		//$$ // Keep using the login account's filter while its connection controls the fake player.
		//$$ if (PlayerAttachmentManager.getInstance().findSessionByConnection((ServerGamePacketListenerImpl)(Object)this) == null)
		//$$ {
		//$$ 	this.textFilterAccount$TISCM = null;
		//$$ }
		//#endif
		this.clientSwitchPending$TISCM = false;
	}

	@Override
	public boolean isClientSwitchPending$TISCM()
	{
		return this.clientSwitchPending$TISCM;
	}

	//#if MC >= 1.21.11
	//$$ @Override
	//$$ public void copyClientLoadStateFrom$TISCM(ServerGamePacketListenerImpl previous)
	//$$ {
	//$$ 	ServerGamePacketListenerMixin source = (ServerGamePacketListenerMixin)(Object)previous;
	//$$ 	this.waitingForRespawn = source.waitingForRespawn;
	//$$ 	this.clientLoadedTimeoutTimer = source.clientLoadedTimeoutTimer;
	//$$ }
	//$$
	//#endif
	//#if MC >= 1.16.4
	//$$ // The account already joined its filter on the real connection.
	//$$ @WrapWithCondition(
	//$$ 		method = "<init>",
	//$$ 		at = @At(
	//$$ 				value = "INVOKE",
	//$$ 				target = "Lnet/minecraft/server/network/TextFilter;join()V"
	//$$ 		)
	//$$ )
	//$$ private boolean playerAttach_joinFilterOnLogin(TextFilter filter)
	//$$ {
	//$$ 	return !((Object)this instanceof DetachedPlayerNetworkHandler);
	//$$ }
	//$$
	//$$ @Inject(method = {"handleEditBook", "handleSignUpdate"}, at = @At("HEAD"), cancellable = true)
	//$$ private void playerAttach_beginTextEdit(@Coerce Packet<ServerGamePacketListener> packet, CallbackInfo ci, @Share("switchSeq") LocalIntRef switchSeq)
	//$$ {
	//$$ 	switchSeq.set(this.clientSwitchSeq$TISCM);
	//$$ 	if (this.clientSwitchPending$TISCM)
	//$$ 	{
	//$$ 		// A teleport acknowledgement can already be queued ahead of this edit.
	//$$ 		ServerGamePacketListenerImpl listener = (ServerGamePacketListenerImpl)(Object)this;
	//$$ 		PacketUtils.ensureRunningOnSameThread(packet, listener, listener.player.getLevel());
	//$$ 		ci.cancel();
	//$$ 	}
	//$$ }
	//$$
	//$$ //#if MC < 1.19.1
	//$$ @ModifyReceiver(
	//$$ 		method = "filterTextPacket(Ljava/lang/Object;Ljava/util/function/Consumer;Ljava/util/function/BiFunction;)V",
	//$$ 		at = @At(
	//$$ 				value = "INVOKE",
	//$$ 				target = "Lnet/minecraft/server/level/ServerPlayer;getTextFilter()Lnet/minecraft/server/network/TextFilter;"
	//$$ 		)
	//$$ )
	//$$ private ServerPlayer playerAttach_filterTextForAccount(ServerPlayer player)
	//$$ {
	//$$ 	ServerPlayer account = this.textFilterAccount$TISCM;
	//$$ 	return account == null ? player : account;
	//$$ }
	//$$
	//$$ //#endif
	//$$ @ModifyArg(
	//$$ 		method = {"handleEditBook", "handleSignUpdate"},
	//$$ 		//#if MC >= 1.19.1
	//$$ 		//$$ at = @At(
	//$$ 		//$$ 		value = "INVOKE",
	//$$ 		//$$ 		target = "Ljava/util/concurrent/CompletableFuture;thenAcceptAsync(Ljava/util/function/Consumer;Ljava/util/concurrent/Executor;)Ljava/util/concurrent/CompletableFuture;"
	//$$ 		//$$ ),
	//$$ 		//$$ index = 0
	//$$ 		//#else
	//$$ 		at = @At(
	//$$ 				value = "INVOKE",
	//$$ 				target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;filterTextPacket(Ljava/util/List;Ljava/util/function/Consumer;)V"
	//$$ 		),
	//$$ 		index = 1
	//$$ 		//#endif
	//$$ )
	//$$ private <T> Consumer<T> playerAttach_checkFilteredGameInput(Consumer<T> apply, @Share("switchSeq") LocalIntRef switchSeq)
	//$$ {
	//$$ 	// Copy the value before the packet handler returns; filtering may complete after a round trip.
	//$$ 	int submittedSeq = switchSeq.get();
	//$$ 	return lines -> {
	//$$ 		if (submittedSeq == this.clientSwitchSeq$TISCM)
	//$$ 		{
	//$$ 			apply.accept(lines);
	//$$ 		}
	//$$ 	};
	//$$ }
	//#endif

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
	private ServerPlayer playerAttach_useAccountIdentity(ServerPlayer player)
	{
		return PlayerAttachmentManager.getInstance().getAccountPlayer(player);
	}

	// Finish the controlled player's movement checks before ticking the original player.
	@Inject(method = "tick", at = @At("RETURN"))
	private void playerAttach_tickOriginalPlayer(CallbackInfo ci)
	{
		PlayerAttachmentSession session = PlayerAttachmentManager.getInstance().findSessionByConnection((ServerGamePacketListenerImpl)(Object)this);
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

	@ModifyReceiver(
			method = "tick",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/server/level/ServerPlayer;getLastActionTime()J"
			)
	)
	private ServerPlayer playerAttach_checkAccountIdleTime(ServerPlayer player)
	{
		return PlayerAttachmentManager.getInstance().getAccountPlayer(player);
	}

	@ModifyReceiver(
			method = "handleTeleportToEntityPacket",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/network/protocol/game/ServerboundTeleportToEntityPacket;getEntity(Lnet/minecraft/server/level/ServerLevel;)Lnet/minecraft/world/entity/Entity;"
			)
	)
	private ServerboundTeleportToEntityPacket playerAttach_resolveSpectatorTarget(ServerboundTeleportToEntityPacket packet, ServerLevel level)
	{
		PlayerAttachmentSession session = PlayerAttachmentManager.getInstance().findSessionByConnection((ServerGamePacketListenerImpl)(Object)this);
		if (session == null)
		{
			return packet;
		}

		UUID clientUuid = ((ServerboundTeleportToEntityPacketAccessor)packet).getUuid$TISCM();
		UUID serverUuid = session.getClientUuidMapping().toServerUuid(clientUuid);
		return serverUuid.equals(clientUuid) ? packet : new ServerboundTeleportToEntityPacket(serverUuid);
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
	private ServerPlayer playerAttach_sendOperationFeedbackToOriginalPlayer(
			ServerPlayer player,
			Component message
			//#if MC >= 1.16.5 && MC < 1.19
			//$$ , UUID sender
			//#endif
	)
	{
		return PlayerAttachmentManager.getInstance().getAccountPlayer(player);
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
	private ServerPlayer playerAttach_sendStructureBlockFeedbackToAccount(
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
		return PlayerAttachmentManager.getInstance().getAccountPlayer(player);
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
	//$$ private ServerPlayer playerAttach_sendTestFeedbackToAccount(ServerPlayer player)
	//$$ {
	//$$ 	return PlayerAttachmentManager.getInstance().getAccountPlayer(player);
	//$$ }
	//$$
	//#endif
	//#if MC < 1.20.2
	@Inject(
			//#if MC >= 1.19.1
			//$$ method = "send(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketSendListener;)V",
			//#else
			method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/util/concurrent/GenericFutureListener;)V",
			//#endif
			at = @At("HEAD"),
			cancellable = true
	)
	private void playerAttach_suppressFakePlayerAccountMessages(
			Packet<?> packet,
			//#if MC >= 1.19.1
			//$$ PacketSendListener listener,
			//#else
			GenericFutureListener<? extends Future<? super Void>> listener,
			//#endif
			CallbackInfo ci
	)
	{
		if (DetachedPlayerNetworkHandler.isAccountMessage(packet)
				&& PlayerAttachmentManager.getInstance().findSessionByConnection((ServerGamePacketListenerImpl)(Object)this) != null)
		{
			DetachedPlayerNetworkHandler.completeDiscardedPacket(((ServerPlayNetworkHandlerAccessor)this).getConnection$TISCM(), listener);
			ci.cancel();
		}
	}

	@ModifyVariable(
			//#if MC >= 1.19.1
			//$$ method = "send(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketSendListener;)V",
			//#else
			method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/util/concurrent/GenericFutureListener;)V",
			//#endif
			at = @At("HEAD"),
			argsOnly = true
	)
	private Packet<?> playerAttach_rewritePacketForClient(Packet<?> packet)
	{
		PlayerAttachmentSession session = PlayerAttachmentManager.getInstance().findSessionByConnection((ServerGamePacketListenerImpl)(Object)this);
		return session == null ? packet : PlayerAttachmentPacketRewriter.rewriteForClient(packet, session);
	}
	//#endif

	// Vanilla clears the pending position only after accepting the current teleport ID.
	@Inject(
			method = "handleAcceptTeleportPacket",
			at = @At(
					value = "FIELD",
					target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;awaitingPositionFromClient:Lnet/minecraft/world/phys/Vec3;",
					opcode = Opcodes.PUTFIELD,
					shift = At.Shift.AFTER
			)
	)
	private void playerAttach_resumeInputAfterTeleportConfirmation(CallbackInfo ci)
	{
		//#if MC >= 1.20.2
		//$$ if (this.getReconfiguration$TISCM() != null)
		//$$ {
		//$$ 	return;
		//$$ }
		//#endif
		this.finishClientSwitch$TISCM();
	}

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
		PlayerAttachmentSession session = PlayerAttachmentManager.getInstance().findSessionByConnection(listener);
		if (session != null)
		{
			session.detachWithoutClientSync();
		}
		this.finishClientSwitch$TISCM();
		original.call(reason);
	}
}
