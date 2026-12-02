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

package carpettisaddition.commands.possession.compat.fabricapi;

import carpettisaddition.CarpetTISAdditionMod;
import carpettisaddition.utils.ModIds;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

import java.lang.reflect.Method;

public final class FabricPlayChannelRegistrationHelper
{
	private FabricPlayChannelRegistrationHelper()
	{
	}

	public static void resendForServux(ServerGamePacketListenerImpl listener)
	{
		if (!FabricLoader.getInstance().isModLoaded(ModIds.servux) || !FabricLoader.getInstance().isModLoaded("fabric-networking-api-v1"))
		{
			return;
		}

		// The client has a fresh PLAY listener. Advertise the reused listener's current
		// channels just as Fabric does on login, without firing another server JOIN.
		try
		{
			Class<?> networking = Class.forName("net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking");
			Object sender = networking.getMethod("getSender", ServerGamePacketListenerImpl.class).invoke(null, listener);
			Class<?> addon = Class.forName("net.fabricmc.fabric.impl.networking.AbstractChanneledNetworkAddon");
			Method sendRegistration = addon.getDeclaredMethod("sendInitialChannelRegistrationPacket");
			sendRegistration.setAccessible(true);
			sendRegistration.invoke(sender);
		}
		catch (ReflectiveOperationException e)
		{
			CarpetTISAdditionMod.LOGGER.warn("Could not advertise Fabric PLAY channels to Servux after switching bodies", e);
		}
	}
}
