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

package carpettisaddition.commands.possession.client;

import carpettisaddition.commands.possession.interfaces.ServerPlayerWithPossessionTracking;
import carpettisaddition.mixins.command.possession.initialization.PlayerListAccessor;
import carpettisaddition.mixins.command.possession.tracking.ServerPlayerAccessor;
import net.minecraft.network.protocol.game.ClientboundChangeDifficultyPacket;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerCombatPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.dimension.DimensionType;

//#if MC >= 1.15
import net.minecraft.world.level.storage.LevelData;
//#endif

/**
 *           mc >= 1.20.2: subproject 1.20.2
 * 1.16.5 <= mc <  1.20.2: subproject 1.16.5
 *           mc <  1.16.5: subproject 1.15.2 (main project)  <--------
 *
 * Rebuild the local player on the existing client play listener.
 */
public final class PossessionClientInitializer
{
	private PossessionClientInitializer()
	{
	}

	public static void initializeClientForControlledPlayer(ServerPlayer controlledPlayer, ServerPlayer previousPlayer)
	{
		ServerGamePacketListenerImpl clientListener = controlledPlayer.connection;
		PossessionSyncHelper.resetPlayerMovementAndContainerChecks(clientListener);
		((ServerPlayerAccessor)controlledPlayer).getEntitiesToRemove$TISCM().clear();

		sendWorldInitialization(controlledPlayer);
		clientListener.send(new ClientboundPlayerInfoPacket(ClientboundPlayerInfoPacket.Action.ADD_PLAYER, controlledPlayer, previousPlayer));
		PossessionSyncHelper.sendControlledPlayerState(controlledPlayer, previousPlayer);
		PossessionSyncHelper.sendBossEvents(controlledPlayer, previousPlayer);
		((ServerPlayerWithPossessionTracking)controlledPlayer).prepareEntityTracking$TISCM();
		PossessionTrackingHelper.addPlayerToChunkAndEntityTracking(controlledPlayer);

		//#if MC >= 1.15
		clientListener.teleport(controlledPlayer.getX(), controlledPlayer.getY(), controlledPlayer.getZ(), controlledPlayer.yRot, controlledPlayer.xRot);
		//#else
		//$$ clientListener.teleport(controlledPlayer.x, controlledPlayer.y, controlledPlayer.z, controlledPlayer.yRot, controlledPlayer.xRot);
		//#endif
		clientListener.send(new ClientboundSetEntityMotionPacket(controlledPlayer));

		if (!controlledPlayer.isAlive())
		{
			clientListener.send(new ClientboundPlayerCombatPacket(controlledPlayer.getCombatTracker(), ClientboundPlayerCombatPacket.Event.ENTITY_DIED, controlledPlayer.getCombatTracker().getDeathMessage()));
		}
	}

	/**
	 * Reference: {@link PlayerList#placeNewPlayer} and {@link PlayerList#respawn}
	 */
	private static void sendWorldInitialization(ServerPlayer player)
	{
		PlayerList playerList = player.server.getPlayerList();
		ServerLevel level = player.getLevel();
		GameRules rules = level.getGameRules();
		GameType gameType = player.gameMode.getGameModeForPlayer();
		DimensionType temporaryDimension = player.dimension == DimensionType.OVERWORLD ? DimensionType.NETHER : DimensionType.OVERWORLD;

		// Login assigns the entity ID. A dimension change rebuilds the world and resets the client's loading state.
		//#if MC >= 1.15
		long seed = LevelData.obfuscateSeed(level.getLevelData().getSeed());
		player.connection.send(new ClientboundLoginPacket(
				player.getId(), gameType, seed, level.getLevelData().isHardcore(), temporaryDimension,
				playerList.getMaxPlayers(), level.getLevelData().getGeneratorType(), playerList.getViewDistance(),
				rules.getBoolean(GameRules.RULE_REDUCEDDEBUGINFO), !rules.getBoolean(GameRules.RULE_DO_IMMEDIATE_RESPAWN)
		));
		player.connection.send(new ClientboundRespawnPacket(player.dimension, seed, level.getLevelData().getGeneratorType(), gameType));
		//#else
		//$$ player.connection.send(new ClientboundLoginPacket(
		//$$ 		player.getId(), gameType, level.getLevelData().isHardcore(), temporaryDimension,
		//$$ 		playerList.getMaxPlayers(), level.getLevelData().getGeneratorType(), playerList.getViewDistance(),
		//$$ 		rules.getBoolean(GameRules.RULE_REDUCEDDEBUGINFO)
		//$$ ));
		//$$ player.connection.send(new ClientboundRespawnPacket(player.dimension, level.getLevelData().getGeneratorType(), gameType));
		//#endif

		player.connection.send(new ClientboundChangeDifficultyPacket(level.getLevelData().getDifficulty(), level.getLevelData().isDifficultyLocked()));
		playerList.sendLevelInfo(player, level);
		((PlayerListAccessor)playerList).invokeUpdateEntireScoreboard$TISCM(level.getScoreboard(), player);
	}
}
