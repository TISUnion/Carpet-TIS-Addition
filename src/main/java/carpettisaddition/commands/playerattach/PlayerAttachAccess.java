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

package carpettisaddition.commands.playerattach;

import carpettisaddition.commands.playerattach.connection.DetachedPlayerNetworkHandler;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

/**
 * Read-only attachment queries for other features
 */
public final class PlayerAttachAccess
{
	private PlayerAttachAccess()
	{
	}

	public static ServerPlayer getAccountPlayer(ServerPlayer player)
	{
		return PlayerAttachManager.getInstance().getAccountPlayer(player);
	}

	public static ServerGamePacketListenerImpl getClientListener(ServerGamePacketListenerImpl listener)
	{
		if (listener instanceof DetachedPlayerNetworkHandler)
		{
			return ((DetachedPlayerNetworkHandler)listener).getClientListener();
		}
		return listener;
	}

	public static boolean isClientControlledFakePlayer(ServerPlayer player)
	{
		return PlayerAttachManager.getInstance().isClientControlledFakePlayer(player);
	}

	public static boolean isAttachedOrSwitching(ServerPlayer player)
	{
		PlayerAttachManager manager = PlayerAttachManager.getInstance();
		return manager.findSessionByPlayer(player) != null || manager.isClientSwitchPending(player.connection);
	}
}
