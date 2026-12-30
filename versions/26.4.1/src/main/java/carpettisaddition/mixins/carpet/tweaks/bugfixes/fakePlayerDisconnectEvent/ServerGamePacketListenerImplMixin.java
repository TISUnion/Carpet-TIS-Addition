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

package carpettisaddition.mixins.carpet.tweaks.bugfixes.fakePlayerDisconnectEvent;

import carpet.patches.NetHandlerPlayServerFake;
import carpettisaddition.CarpetTISAdditionMod;
import carpettisaddition.utils.ModIds;
import me.fallenbreath.conditionalmixin.api.annotation.Condition;
import me.fallenbreath.conditionalmixin.api.annotation.Restriction;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Restriction(require = @Condition(ModIds.fabric_networking_api_v1))
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin
{
	// Fabric API fires ServerPlayConnectionEvents.DISCONNECT from Connection#handleDisconnection, right before the
	// listener's onDisconnect. FakeClientConnection makes that method a no-op, so fake players fire JOIN but never DISCONNECT
	@Inject(method = "onDisconnect", at = @At("HEAD"))
	private void fakePlayerDisconnectEvent_fireEvent(CallbackInfo ci)
	{
		ServerGamePacketListenerImpl self = (ServerGamePacketListenerImpl)(Object)this;
		if (!(self instanceof NetHandlerPlayServerFake))
		{
			return;
		}

		try
		{
			// same call as Fabric API does for real players. It fires the event at most once per connection
			Class<?> networking = Class.forName("net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking");
			Object addon = networking.getMethod("getSender", ServerGamePacketListenerImpl.class).invoke(null, self);
			Class.forName("net.fabricmc.fabric.impl.networking.AbstractNetworkAddon").getMethod("handleDisconnect").invoke(addon);
		}
		catch (ReflectiveOperationException e)
		{
			CarpetTISAdditionMod.LOGGER.warn("Could not fire the Fabric DISCONNECT event for fake player {}", self.player.getUUID(), e);
		}
	}
}
