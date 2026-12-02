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

package carpettisaddition.commands.possession;

import carpettisaddition.commands.possession.connection.DetachedPlayerNetworkHandler;
import carpettisaddition.utils.CommandUtils;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

/**
 * Read-only attachment queries for other features
 */
public final class PossessionAccess
{
	private PossessionAccess()
	{
	}

	public static ServerPlayer getAccountPlayer(ServerPlayer player)
	{
		return PossessionManager.getInstance().getAccountPlayer(player);
	}

	public static CommandSourceStack getAccountCommandSource(CommandSourceStack source)
	{
		if (source.getEntity() instanceof ServerPlayer)
		{
			ServerPlayer player = (ServerPlayer)source.getEntity();
			ServerPlayer account = PossessionAccess.getAccountPlayer(player);
			if (account != player)
			{
				return CommandUtils.getPlayerCommandSource(account)
						.withLevel(source.getLevel())
						.withPosition(source.getPosition())
						.withRotation(source.getRotation());
			}
		}
		return source;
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
		return PossessionManager.getInstance().isClientControlledFakePlayer(player);
	}

	public static boolean isClientSwitchPending(ServerGamePacketListenerImpl listener)
	{
		return PossessionManager.getInstance().isClientSwitchPending(listener);
	}

	public static boolean isInPossessionSessionOrSwitching(ServerPlayer player)
	{
		PossessionManager manager = PossessionManager.getInstance();
		return manager.findSessionByPlayer(player) != null || manager.isClientSwitchPending(player.connection);
	}
}
