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

package carpettisaddition.commands.playerattach.client;

import carpettisaddition.mixins.command.playerattach.tracking.ChunkMapAccessor;
import carpettisaddition.mixins.command.playerattach.tracking.TrackedEntityAccessor;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerPlayer;

//#if MC >= 1.20.2
//$$ import net.minecraft.server.level.ChunkTrackingView;
//#endif

public final class PlayerAttachTrackingHelper
{
	private PlayerAttachTrackingHelper()
	{
	}

	/**
	 * Remove the player as an observer while keeping its entity visible to other players.
	 */
	public static void removePlayerFromEntityTracking(ServerPlayer player)
	{
		ChunkMapAccessor chunkMap = (ChunkMapAccessor)player.getLevel().getChunkSource().chunkMap;
		for (Object tracker : chunkMap.getEntityTrackers$TISCM().values())
		{
			((TrackedEntityAccessor)tracker).invokeRemovePlayer$TISCM(player);
		}
	}

	//#if MC < 1.20.2
	public static void removePlayerFromChunkTracking(ServerPlayer player)
	{
		((ChunkMapAccessor)player.getLevel().getChunkSource().chunkMap).invokeUpdatePlayerStatus$TISCM(player, false);
	}
	//#endif

	public static void addPlayerToChunkAndEntityTracking(ServerPlayer player)
	{
		ChunkMap chunkMap = player.getLevel().getChunkSource().chunkMap;
		//#if MC >= 1.20.2
		//$$ player.setChunkTrackingView(ChunkTrackingView.EMPTY);
		//$$ ((ChunkMapAccessor)chunkMap).invokeUpdateChunkTracking$TISCM(player);
		//#else
		((ChunkMapAccessor)chunkMap).invokeUpdatePlayerStatus$TISCM(player, true);
		//#endif
		chunkMap.move(player);
	}
}
