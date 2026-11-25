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

package carpettisaddition.mixins.command.playerattach.tracking;

import org.spongepowered.asm.mixin.Mixin;

//#if MC >= 1.15.2 && MC <= 1.16.5
import carpettisaddition.commands.playerattach.PlayerAttachmentCamera;
import net.minecraft.network.protocol.game.ClientboundSetCameraPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerCameraMixin implements PlayerAttachmentCamera
{
	@Unique
	private boolean playerAttach_waitingForCamera;

	@Override
	public void syncCameraWhenTracked$TISCM()
	{
		ServerPlayer player = (ServerPlayer)(Object)this;
		this.playerAttach_waitingForCamera = player.getCamera() != player;
	}

	// ServerEntity.addPairing calls cancelRemoveEntity after sending the spawn and pairing data.
	@Inject(method = "cancelRemoveEntity", at = @At("RETURN"))
	private void playerAttach_sendCameraAfterSpawn(Entity entity, CallbackInfo ci)
	{
		ServerPlayer player = (ServerPlayer)(Object)this;
		if (this.playerAttach_waitingForCamera && player.getCamera() == entity)
		{
			this.playerAttach_waitingForCamera = false;
			player.connection.send(new ClientboundSetCameraPacket(entity));
		}
	}

	// An ordinary camera change sends its own packet and supersedes the pending restore.
	@Inject(method = "setCamera", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;send(Lnet/minecraft/network/protocol/Packet;)V"))
	private void playerAttach_cancelPendingCamera(CallbackInfo ci)
	{
		this.playerAttach_waitingForCamera = false;
	}
}
//#else
//$$ import carpettisaddition.utils.compat.DummyClass;
//$$
//$$ @Mixin(DummyClass.class)
//$$ public abstract class ServerPlayerCameraMixin {}
//#endif
