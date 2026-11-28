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
