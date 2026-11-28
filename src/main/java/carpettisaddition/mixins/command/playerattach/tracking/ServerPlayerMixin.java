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

import carpettisaddition.commands.playerattach.interfaces.ServerPlayerWithPlayerAttachTracking;
import net.minecraft.network.protocol.game.ClientboundSetCameraPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//#if MC >= 1.20
//$$ import carpettisaddition.utils.PlayerUtils;
//$$ import net.minecraft.world.entity.LivingEntity;
//#endif

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin implements ServerPlayerWithPlayerAttachTracking
{
	@Unique
	private boolean waitingForCamera$TISCM;
	//#if MC >= 1.20
	//$$ @Unique private int pendingVehicleId$TISCM = -1;
	//#endif

	@Override
	public void prepareEntityTracking$TISCM()
	{
		ServerPlayer player = (ServerPlayer)(Object)this;
		this.waitingForCamera$TISCM = player.getCamera() != player;
		//#if MC >= 1.20
		//$$ Entity vehicle = player.getVehicle();
		//$$ this.pendingVehicleId$TISCM = vehicle instanceof LivingEntity ? vehicle.getId() : -1;
		//#endif
	}

	@Override
	public void onEntityPaired$TISCM(Entity entity)
	{
		ServerPlayer player = (ServerPlayer)(Object)this;
		if (this.waitingForCamera$TISCM && player.getCamera() == entity)
		{
			this.waitingForCamera$TISCM = false;
			player.connection.send(new ClientboundSetCameraPacket(entity));
		}
		//#if MC >= 1.20
		//$$ if (this.pendingVehicleId$TISCM == entity.getId())
		//$$ {
		//$$ 	this.pendingVehicleId$TISCM = -1;
		//$$ 	if (player.getVehicle() == entity && entity instanceof LivingEntity vehicle)
		//$$ 	{
		//$$ 		// ServerPlayer.startRiding normally sends these after mounting an already visible entity.
		//$$ 		PlayerUtils.sendActiveEffects(player, vehicle);
		//$$ 	}
		//$$ }
		//#endif
	}

	// An ordinary camera change sends its own packet and supersedes the pending restore.
	@Inject(
			method = "setCamera",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;send(Lnet/minecraft/network/protocol/Packet;)V"
			)
	)
	private void playerAttach_cancelPendingCamera(CallbackInfo ci)
	{
		this.waitingForCamera$TISCM = false;
	}
}
