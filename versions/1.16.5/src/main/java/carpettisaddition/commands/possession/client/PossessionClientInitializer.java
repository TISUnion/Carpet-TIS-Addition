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
import net.minecraft.network.protocol.game.ClientboundChangeDifficultyPacket;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateTagsPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.BiomeManager;

//#if MC >= 1.19.4
//$$ import carpettisaddition.commands.possession.interfaces.ServerGamePacketListenerImplWithPossessionChat;
//#else
import net.minecraft.world.level.dimension.DimensionType;
//#endif

//#if MC >= 1.19.3
//$$ import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;

//$$ import java.util.List;
//#else
import net.minecraft.network.protocol.game.ClientboundPlayerInfoPacket;
//#endif

//#if MC >= 1.18.2
//$$ import net.minecraft.tags.TagNetworkSerialization;
//#endif

//#if MC >= 1.18.2 && MC < 1.19
//$$ import net.minecraft.core.Holder;
//#endif

//#if MC >= 1.17
//$$ import net.minecraft.network.protocol.game.ClientboundPlayerCombatKillPacket;
//#else
import carpettisaddition.mixins.command.possession.tracking.ServerPlayerAccessor;
import net.minecraft.network.protocol.game.ClientboundPlayerCombatPacket;
//#endif

/**
 *           mc >= 1.20.2: subproject 1.20.2
 * 1.16.5 <= mc <  1.20.2: subproject 1.16.5                 <--------
 *           mc <  1.16.5: subproject 1.15.2 (main project)
 *
 * Rebuild the local player in its actual dimension and restore tag bindings after Login.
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
		//#if MC < 1.17
		((ServerPlayerAccessor)controlledPlayer).getEntitiesToRemove$TISCM().clear();
		//#endif

		sendWorldInitialization(controlledPlayer);
		//#if MC >= 1.19.3
		//$$ clientListener.send(ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(controlledPlayer, previousPlayer)));
		//#else
		clientListener.send(new ClientboundPlayerInfoPacket(ClientboundPlayerInfoPacket.Action.ADD_PLAYER, controlledPlayer, previousPlayer));
		//#endif
		PossessionSyncHelper.sendControlledPlayerState(controlledPlayer, previousPlayer);
		PossessionSyncHelper.sendBossEvents(controlledPlayer, previousPlayer);
		((ServerPlayerWithPossessionTracking)controlledPlayer).prepareEntityTracking$TISCM();
		PossessionTrackingHelper.addPlayerToChunkAndEntityTracking(controlledPlayer);

		//#if MC >= 1.17.1
		//$$ clientListener.teleport(controlledPlayer.getX(), controlledPlayer.getY(), controlledPlayer.getZ(), controlledPlayer.getYRot(), controlledPlayer.getXRot());
		//#else
		clientListener.teleport(controlledPlayer.getX(), controlledPlayer.getY(), controlledPlayer.getZ(), controlledPlayer.yRot, controlledPlayer.xRot);
		//#endif
		clientListener.send(new ClientboundSetEntityMotionPacket(controlledPlayer));

		if (!controlledPlayer.isAlive())
		{
			//#if MC >= 1.20
			//$$ clientListener.send(new ClientboundPlayerCombatKillPacket(controlledPlayer.getId(), controlledPlayer.getCombatTracker().getDeathMessage()));
			//#elseif MC >= 1.17
			//$$ clientListener.send(new ClientboundPlayerCombatKillPacket(controlledPlayer.getCombatTracker(), controlledPlayer.getCombatTracker().getDeathMessage()));
			//#else
			clientListener.send(new ClientboundPlayerCombatPacket(controlledPlayer.getCombatTracker(), ClientboundPlayerCombatPacket.Event.ENTITY_DIED, controlledPlayer.getCombatTracker().getDeathMessage()));
			//#endif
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
		long seed = BiomeManager.obfuscateSeed(level.getSeed());
		GameType previousMode = player.gameMode.getPreviousGameModeForPlayer();

		//#if MC >= 1.19.4
		//$$ ((ServerGamePacketListenerImplWithPossessionChat)player.connection).sendPlayerLogin$TISCM(new ClientboundLoginPacket(
		//$$ 		player.getId(), level.getLevelData().isHardcore(), gameType, previousMode, player.server.levelKeys(),
		//$$ 		((PlayerListAccessor)playerList).getSynchronizedRegistries$TISCM(), level.dimensionTypeId(), level.dimension(), seed,
		//$$ 		playerList.getMaxPlayers(), playerList.getViewDistance(), playerList.getSimulationDistance(),
		//$$ 		rules.getBoolean(GameRules.RULE_REDUCEDDEBUGINFO), !rules.getBoolean(GameRules.RULE_DO_IMMEDIATE_RESPAWN),
		//$$ 		level.isDebug(), level.isFlat(), player.getLastDeathLocation()
		//$$ 		//#if MC >= 1.20
		//$$ 		//$$ , player.getPortalCooldown()
		//$$ 		//#endif
		//$$ ));
		//$$ player.connection.send(new ClientboundRespawnPacket(
		//$$ 		level.dimensionTypeId(), level.dimension(), seed, gameType, previousMode,
		//$$ 		level.isDebug(), level.isFlat(), (byte)0, player.getLastDeathLocation()
		//$$ 		//#if MC >= 1.20
		//$$ 		//$$ , player.getPortalCooldown()
		//$$ 		//#endif
		//$$ ));
		//#else
		//#if MC >= 1.18.2
		//$$ Holder<DimensionType> dimensionType = level.dimensionTypeRegistration();
		//#else
		DimensionType dimensionType = level.dimensionType();
		//#endif
		player.connection.send(new ClientboundLoginPacket(
				player.getId(),
				//#if MC >= 1.18.2
				//$$ level.getLevelData().isHardcore(), gameType, previousMode, player.server.levelKeys(), player.server.registryAccess(),
				//$$ dimensionType, level.dimension(), seed, playerList.getMaxPlayers(), playerList.getViewDistance(), playerList.getSimulationDistance(),
				//#else
				gameType, previousMode, seed, level.getLevelData().isHardcore(), player.server.levelKeys(),
				((PlayerListAccessor)playerList).getRegistryHolder$TISCM(), dimensionType, level.dimension(), playerList.getMaxPlayers(), playerList.getViewDistance(),
				//#endif
				rules.getBoolean(GameRules.RULE_REDUCEDDEBUGINFO), !rules.getBoolean(GameRules.RULE_DO_IMMEDIATE_RESPAWN), level.isDebug(), level.isFlat()
		));
		player.connection.send(new ClientboundRespawnPacket(dimensionType, level.dimension(), seed, gameType, previousMode, level.isDebug(), level.isFlat(), false));
		//#endif

		// Login clears the remote client's tag bindings.
		//#if MC >= 1.19.3
		//$$ player.connection.send(new ClientboundUpdateTagsPacket(TagNetworkSerialization.serializeTagsToNetwork(player.server.registries())));
		//#elseif MC >= 1.18.2
		//$$ player.connection.send(new ClientboundUpdateTagsPacket(TagNetworkSerialization.serializeTagsToNetwork(player.server.registryAccess())));
		//#elseif MC >= 1.17.1
		//$$ player.connection.send(new ClientboundUpdateTagsPacket(player.server.getTags().serializeToNetwork(player.server.registryAccess())));
		//#else
		player.connection.send(new ClientboundUpdateTagsPacket(player.server.getTags()));
		//#endif

		player.connection.send(new ClientboundChangeDifficultyPacket(level.getLevelData().getDifficulty(), level.getLevelData().isDifficultyLocked()));
		playerList.sendLevelInfo(player, level);
		((PlayerListAccessor)playerList).invokeUpdateEntireScoreboard$TISCM(level.getScoreboard(), player);
	}
}
