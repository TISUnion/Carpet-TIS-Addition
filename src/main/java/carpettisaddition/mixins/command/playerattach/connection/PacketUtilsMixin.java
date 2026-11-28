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

import carpettisaddition.commands.playerattach.connection.PlayerAttachInboundFilter;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

//#if MC < 1.21.9
import net.minecraft.network.protocol.PacketUtils;
//#endif

//#if MC >= 1.21.9
//$$ @Mixin(targets = "net.minecraft.network.PacketProcessor$ListenerAndPacket")
//#else
@Mixin(PacketUtils.class)
//#endif
public abstract class PacketUtilsMixin
{
	@WrapWithCondition(
			//#if MC >= 1.21.9
			//$$ method = "handle",
			//#else
			method = "method_11072",
			//#endif
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/network/protocol/Packet;handle(Lnet/minecraft/network/PacketListener;)V"
			)
	)
	private static boolean playerAttach_allowPacketHandlingDuringSwitch(Packet<?> packet, PacketListener listener)
	{
		return PlayerAttachInboundFilter.allowPacketHandling(packet, listener);
	}
}
