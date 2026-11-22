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

import carpet.network.CarpetClient;
import carpettisaddition.commands.playerattach.DetachedPlayerNetworkHandler;
import carpettisaddition.commands.playerattach.PlayerAttachmentManager;
import carpettisaddition.commands.playerattach.PlayerAttachmentSession;
import carpettisaddition.commands.playerattach.packet.PlayerAttachmentPacketRewriter;
import carpettisaddition.mixins.network.CustomPayloadC2SPacketAccessor;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReceiver;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import io.netty.util.concurrent.Future;
import io.netty.util.concurrent.GenericFutureListener;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundClientInformationPacket;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ServerboundTeleportToEntityPacket;
import net.minecraft.server.MinecraftServer;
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

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerMixin
{
	@ModifyExpressionValue(
			method = {"handleChat", "handleCommand", "handleCustomCommandSuggestions", "isSingleplayerOwner"},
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
			if (listener.connection.isConnected())
			{
				ServerboundCustomPayloadPacket copy = new ServerboundCustomPayloadPacket();
				CustomPayloadC2SPacketAccessor fields = (CustomPayloadC2SPacketAccessor)copy;
				fields.setChannel$TISCM(CarpetClient.CARPET_CHANNEL);
				FriendlyByteBuf data = new FriendlyByteBuf(Unpooled.wrappedBuffer(payload));
				try
				{
					fields.setData$TISCM(data);
					original.call(copy);
				}
				finally
				{
					data.release();
				}
			}
		});
	}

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
			at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;sendMessage(Lnet/minecraft/network/chat/Component;)V")
	)
	private ServerPlayer playerAttach_sendOperationFeedbackToOriginalPlayer(ServerPlayer player, Component message)
	{
		return PlayerAttachmentManager.getInstance().getAccountPlayer(player);
	}

	@Inject(
			method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/util/concurrent/GenericFutureListener;)V",
			at = @At("HEAD"), cancellable = true
	)
	private void playerAttach_receiveAccountMessagesThroughOriginalPlayer(Packet<?> packet, GenericFutureListener<? extends Future<? super Void>> listener, CallbackInfo ci)
	{
		if (DetachedPlayerNetworkHandler.isAccountMessage(packet)
				&& PlayerAttachmentManager.getInstance().findSessionByConnection((ServerGamePacketListenerImpl)(Object)this) != null)
		{
			DetachedPlayerNetworkHandler.completeDiscardedPacket(listener);
			ci.cancel();
		}
	}

	@ModifyVariable(
			method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/util/concurrent/GenericFutureListener;)V",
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
