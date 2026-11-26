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
import carpettisaddition.commands.playerattach.PlayerAttachmentManager;
import carpettisaddition.commands.playerattach.PlayerAttachmentSession;
import carpettisaddition.commands.playerattach.packet.PlayerAttachmentPacketRewriter;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReceiver;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
//#if MC >= 1.19.1
//$$ import net.minecraft.network.PacketSendListener;
//#else
import io.netty.util.concurrent.Future;
import io.netty.util.concurrent.GenericFutureListener;
//#endif
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundClientInformationPacket;
import net.minecraft.network.protocol.game.ServerboundTeleportToEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

//#if MC >= 1.15
import carpet.network.CarpetClient;
import carpettisaddition.mixins.network.CustomPayloadC2SPacketAccessor;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
import net.minecraft.server.MinecraftServer;
//#endif

//#if MC >= 1.16.5
//$$ import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
//$$ import net.minecraft.server.network.TextFilter;
//#endif
//#if MC >= 1.16.5 && MC < 1.19.1
//$$ import net.minecraft.network.protocol.PacketUtils;
//$$ import net.minecraft.network.protocol.game.ServerGamePacketListener;
//$$ import org.spongepowered.asm.mixin.Final;
//$$ import org.spongepowered.asm.mixin.Shadow;
//$$ import org.spongepowered.asm.mixin.injection.Coerce;
//$$
//$$ import java.util.List;
//$$ import java.util.function.Consumer;
//#endif

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerMixin
{
	//#if MC >= 1.16.5
	//$$ // The account already joined its filter on the real connection.
	//$$ @WrapWithCondition(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/TextFilter;join()V"))
	//$$ private boolean playerAttach_joinFilterOnLogin(TextFilter filter)
	//$$ {
	//$$ 	return !((Object)this instanceof DetachedPlayerNetworkHandler);
	//$$ }
	//$$
	//#endif
	//#if MC >= 1.16.5 && MC < 1.19.1
	//$$ @Shadow @Final private MinecraftServer server;
	//$$
	//$$ // Text filtering can enqueue work without going through PacketUtils.
	//$$ @Inject(method = {"handleChat(Lnet/minecraft/network/protocol/game/ServerboundChatPacket;)V", "handleEditBook", "handleSignUpdate"}, at = @At("HEAD"))
	//$$ private void playerAttach_scheduleTextInput(@Coerce Packet<ServerGamePacketListener> packet, CallbackInfo ci)
	//$$ {
	//$$ 	PacketUtils.ensureRunningOnSameThread(packet, (ServerGamePacketListenerImpl)(Object)this, this.server);
	//$$ }
	//$$
	//$$ @ModifyReceiver(method = "filterTextPacket(Ljava/lang/Object;Ljava/util/function/Consumer;Ljava/util/function/BiFunction;)V",
	//$$ 		at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;getTextFilter()Lnet/minecraft/server/network/TextFilter;"))
	//$$ private ServerPlayer playerAttach_filterTextForAccount(ServerPlayer player)
	//$$ {
	//$$ 	return PlayerAttachmentManager.getInstance().getAccountPlayer(player);
	//$$ }
	//$$
	//$$ // A book or sign can finish filtering after control has switched to the other player.
	//$$ @ModifyVariable(method = "filterTextPacket(Ljava/util/List;Ljava/util/function/Consumer;)V", at = @At("HEAD"), argsOnly = true)
	//$$ private <T> Consumer<List<T>> playerAttach_checkFilteredGameInput(Consumer<List<T>> apply)
	//$$ {
	//$$ 	ServerGamePacketListenerImpl listener = (ServerGamePacketListenerImpl)(Object)this;
	//$$ 	ServerPlayer player = listener.player;
	//$$ 	return lines -> {
	//$$ 		if (listener.player == player && !PlayerAttachmentManager.getInstance().isClientSwitchPending(listener))
	//$$ 		{
	//$$ 			apply.accept(lines);
	//$$ 		}
	//$$ 	};
	//$$ }
	//#endif

	@ModifyExpressionValue(
			//#if MC >= 1.19.4
			//$$ method = {"handleCustomCommandSuggestions", "isSingleplayerOwner", "parseCommand", "broadcastChatMessage", "detectRateSpam", "handleMessageDecodeFailure"},
			//#elseif MC >= 1.17.1
			//$$ // method_33798 selects the filtered chat message for each recipient.
			//$$ method = {"handleChat(Lnet/minecraft/server/network/TextFilter$FilteredText;)V", "method_33798", "handleCommand", "handleCustomCommandSuggestions", "isSingleplayerOwner"},
			//#elseif MC >= 1.16.5
			//$$ method = {"handleChat(Ljava/lang/String;)V", "handleCommand", "handleCustomCommandSuggestions", "isSingleplayerOwner"},
			//#else
			method = {"handleChat", "handleCommand", "handleCustomCommandSuggestions", "isSingleplayerOwner"},
			//#endif
			at = @At(value = "FIELD", target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;player:Lnet/minecraft/server/level/ServerPlayer;")
	)
	private ServerPlayer playerAttach_useAccountIdentity(ServerPlayer player)
	{
		return PlayerAttachmentManager.getInstance().getAccountPlayer(player);
	}

	@ModifyReceiver(
			method = "handleClientInformation",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;updateOptions(Lnet/minecraft/network/protocol/game/ServerboundClientInformationPacket;)V")
	)
	private ServerPlayer playerAttach_updateAccountOptions(ServerPlayer player, ServerboundClientInformationPacket options)
	{
		return PlayerAttachmentManager.getInstance().getAccountPlayer(player);
	}

	//#if MC >= 1.15
	// ServerboundCustomPayloadPacket.handle releases the received data when this method returns.
	@WrapMethod(method = "handleCustomPayload")
	private void playerAttach_handleCarpetPayloadOnServerThread(ServerboundCustomPayloadPacket packet, Operation<Void> original)
	{
		ServerGamePacketListenerImpl listener = (ServerGamePacketListenerImpl)(Object)this;
		CustomPayloadC2SPacketAccessor received = (CustomPayloadC2SPacketAccessor)packet;
		MinecraftServer server = listener.player.server;
		if (server.isSameThread() || !CarpetClient.CARPET_CHANNEL.equals(received.getChannel$TISCM()))
		{
			original.call(packet);
			return;
		}

		byte[] payload = ByteBufUtil.getBytes(received.getData$TISCM());
		server.execute(() -> {
			if (((ServerGamePacketListenerAccessor)listener).getConnection$TISCM().isConnected())
			{
				FriendlyByteBuf data = new FriendlyByteBuf(Unpooled.wrappedBuffer(payload));
				try
				{
					//#if MC >= 1.17.1
					//$$ ServerboundCustomPayloadPacket copy = new ServerboundCustomPayloadPacket(CarpetClient.CARPET_CHANNEL, data);
					//#else
					ServerboundCustomPayloadPacket copy = new ServerboundCustomPayloadPacket();
					CustomPayloadC2SPacketAccessor fields = (CustomPayloadC2SPacketAccessor)copy;
					fields.setChannel$TISCM(CarpetClient.CARPET_CHANNEL);
					fields.setData$TISCM(data);
					//#endif
					original.call(copy);
				}
				finally
				{
					data.release();
				}
			}
		});
	}
	//#endif

	// Finish the controlled player's movement checks before ticking the original player.
	@Inject(method = "tick", at = @At("RETURN"))
	private void playerAttach_tickOriginalPlayer(CallbackInfo ci)
	{
		PlayerAttachmentSession session = PlayerAttachmentManager.getInstance().findSessionByConnection((ServerGamePacketListenerImpl)(Object)this);
		if (session != null)
		{
			session.tickOriginalPlayer();
		}
	}

	@ModifyReceiver(
			method = "tick",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;getLastActionTime()J")
	)
	private ServerPlayer playerAttach_checkAccountIdleTime(ServerPlayer player)
	{
		return PlayerAttachmentManager.getInstance().getAccountPlayer(player);
	}

	@ModifyReceiver(
			method = "handleTeleportToEntityPacket",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/game/ServerboundTeleportToEntityPacket;getEntity(Lnet/minecraft/server/level/ServerLevel;)Lnet/minecraft/world/entity/Entity;")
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
			//#if MC >= 1.19
			//$$ at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;sendSystemMessage(Lnet/minecraft/network/chat/Component;)V")
			//#elseif MC >= 1.16.5
			//$$ at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;sendMessage(Lnet/minecraft/network/chat/Component;Ljava/util/UUID;)V")
			//#else
			at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;sendMessage(Lnet/minecraft/network/chat/Component;)V")
			//#endif
	)
	//#if MC >= 1.16.5 && MC < 1.19
	//$$ private ServerPlayer playerAttach_sendOperationFeedbackToOriginalPlayer(ServerPlayer player, Component message, UUID sender)
	//#else
	private ServerPlayer playerAttach_sendOperationFeedbackToOriginalPlayer(ServerPlayer player, Component message)
	//#endif
	{
		return PlayerAttachmentManager.getInstance().getAccountPlayer(player);
	}

	@Inject(
			//#if MC >= 1.19.1
			//$$ method = "send(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketSendListener;)V",
			//#else
			method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/util/concurrent/GenericFutureListener;)V",
			//#endif
			at = @At("HEAD"), cancellable = true
	)
	//#if MC >= 1.19.1
	//$$ private void playerAttach_receiveAccountMessagesThroughOriginalPlayer(Packet<?> packet, PacketSendListener listener, CallbackInfo ci)
	//#else
	private void playerAttach_receiveAccountMessagesThroughOriginalPlayer(Packet<?> packet, GenericFutureListener<? extends Future<? super Void>> listener, CallbackInfo ci)
	//#endif
	{
		if (DetachedPlayerNetworkHandler.isAccountMessage(packet)
				&& PlayerAttachmentManager.getInstance().findSessionByConnection((ServerGamePacketListenerImpl)(Object)this) != null)
		{
			DetachedPlayerNetworkHandler.completeDiscardedPacket(listener);
			ci.cancel();
		}
	}

	@ModifyVariable(
			//#if MC >= 1.19.1
			//$$ method = "send(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketSendListener;)V",
			//#else
			method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/util/concurrent/GenericFutureListener;)V",
			//#endif
			at = @At("HEAD"), argsOnly = true
	)
	private Packet<?> playerAttach_rewriteClientPlayerUuids(Packet<?> packet)
	{
		PlayerAttachmentSession session = PlayerAttachmentManager.getInstance().findSessionByConnection((ServerGamePacketListenerImpl)(Object)this);
		return session == null ? packet : PlayerAttachmentPacketRewriter.rewriteForClient(packet, session);
	}

	// Vanilla clears the pending position only after accepting the current teleport ID.
	@Inject(method = "handleAcceptTeleportPacket", at = @At(value = "FIELD", target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;awaitingPositionFromClient:Lnet/minecraft/world/phys/Vec3;",
			opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
	private void playerAttach_resumeInputAfterTeleportConfirmation(CallbackInfo ci)
	{
		PlayerAttachmentManager.getInstance().clearPendingClientSwitch((ServerGamePacketListenerImpl)(Object)this);
	}

	// Wrap the method body, including Carpet's onPlayerLoggedOut and scarpet HEAD injections.
	@WrapMethod(method = "onDisconnect")
	private void playerAttach_restoreBeforeLogout(Component reason, Operation<Void> original)
	{
		ServerGamePacketListenerImpl listener = (ServerGamePacketListenerImpl)(Object)this;
		PlayerAttachmentSession session = PlayerAttachmentManager.getInstance().findSessionByConnection(listener);
		if (session != null)
		{
			session.restorePlayerConnections();
		}
		PlayerAttachmentManager.getInstance().clearPendingClientSwitch(listener);
		original.call(reason);
	}
}
