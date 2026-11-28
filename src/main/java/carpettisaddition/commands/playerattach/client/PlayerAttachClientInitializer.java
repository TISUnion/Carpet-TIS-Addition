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

import carpettisaddition.commands.playerattach.interfaces.ServerPlayerWithPlayerAttachTracking;

//#if MC >= 1.19.4
//$$ import carpettisaddition.commands.playerattach.interfaces.ServerGamePacketListenerImplWithPlayerAttachChat;
//#endif

import carpettisaddition.commands.playerattach.interfaces.PlayerAdvancementsWithFullResync;

import carpettisaddition.mixins.command.playerattach.connection.ServerGamePacketListenerImplAccessor;
import carpettisaddition.mixins.command.playerattach.initialization.CooldownInstanceAccessor;
import carpettisaddition.mixins.command.playerattach.initialization.ItemCooldownsAccessor;
import carpettisaddition.mixins.command.playerattach.initialization.PlayerListAccessor;
import carpettisaddition.mixins.command.playerattach.initialization.RecipeBookAccessor;
import carpettisaddition.mixins.command.playerattach.tracking.ChunkMapAccessor;
import carpettisaddition.mixins.command.playerattach.tracking.TrackedEntityAccessor;
import carpettisaddition.utils.PlayerUtils;
import net.minecraft.network.protocol.game.ClientboundChangeDifficultyPacket;
import net.minecraft.network.protocol.game.ClientboundCooldownPacket;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerAbilitiesPacket;
import net.minecraft.network.protocol.game.ClientboundRecipePacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetExperiencePacket;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;

import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

//#if MC >= 1.19.3
//$$ import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
//$$ import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
//$$ import net.minecraft.network.syncher.SynchedEntityData;

//$$ import java.util.List;
//#else
import carpettisaddition.commands.playerattach.packet.SetEntityDataPacketRewriter;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoPacket;
//#endif

//#if MC < 1.19.4
import net.minecraft.world.level.dimension.DimensionType;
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
import carpettisaddition.mixins.command.playerattach.tracking.ServerPlayerAccessor;
import net.minecraft.network.protocol.game.ClientboundPlayerCombatPacket;
//#endif

//#if MC >= 1.16.5
//$$ import net.minecraft.network.protocol.game.ClientboundUpdateTagsPacket;
//$$ import net.minecraft.world.level.biome.BiomeManager;
//#endif

//#if MC < 1.16.5
import net.minecraft.world.entity.ai.attributes.ModifiableAttributeMap;
//#endif

//#if MC >= 1.15 && MC < 1.16.5
import net.minecraft.world.level.storage.LevelData;
//#endif

/**
 * mc >= 1.20.2: subproject 1.20.2
 * mc <  1.20.2: subproject 1.15.2 (main project)  <--------
 *
 * Rebuild the local player on the existing client play listener.
 */
public final class PlayerAttachClientInitializer
{
	private PlayerAttachClientInitializer()
	{
	}

	public static void initializeClientForControlledPlayer(ServerPlayer controlledPlayer, ServerPlayer previousPlayer)
	{
		ServerGamePacketListenerImpl clientListener = controlledPlayer.connection;
		resetPlayerMovementAndContainerChecks(clientListener);
		//#if MC < 1.17
		((ServerPlayerAccessor)controlledPlayer).getEntitiesToRemove$TISCM().clear();
		//#endif

		sendWorldInitialization(controlledPlayer);
		//#if MC >= 1.19.3
		//$$ clientListener.send(ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(controlledPlayer, previousPlayer)));
		//#else
		clientListener.send(new ClientboundPlayerInfoPacket(ClientboundPlayerInfoPacket.Action.ADD_PLAYER, controlledPlayer, previousPlayer));
		//#endif
		sendControlledPlayerState(controlledPlayer, previousPlayer);
		PlayerUtils.sendBossEvents(controlledPlayer, previousPlayer);
		((ServerPlayerWithPlayerAttachTracking)controlledPlayer).prepareEntityTracking$TISCM();
		addPlayerToChunkAndEntityTracking(controlledPlayer);

		//#if MC >= 1.17.1
		//$$ clientListener.teleport(controlledPlayer.getX(), controlledPlayer.getY(), controlledPlayer.getZ(), controlledPlayer.getYRot(), controlledPlayer.getXRot());
		//#elseif MC >= 1.15
		clientListener.teleport(controlledPlayer.getX(), controlledPlayer.getY(), controlledPlayer.getZ(), controlledPlayer.yRot, controlledPlayer.xRot);
		//#else
		//$$ clientListener.teleport(controlledPlayer.x, controlledPlayer.y, controlledPlayer.z, controlledPlayer.yRot, controlledPlayer.xRot);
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
		//#if MC >= 1.16.5
		//$$ long seed = BiomeManager.obfuscateSeed(level.getSeed());
		//$$ GameType previousMode = player.gameMode.getPreviousGameModeForPlayer();
		//#endif

		//#if MC >= 1.19.4
		//$$ ((ServerGamePacketListenerImplWithPlayerAttachChat)player.connection).sendPlayerLogin$TISCM(new ClientboundLoginPacket(player.getId(), level.getLevelData().isHardcore(), gameType, previousMode, player.server.levelKeys(),
		//$$ 		((PlayerListAccessor)playerList).getSynchronizedRegistries$TISCM(), level.dimensionTypeId(), level.dimension(), seed, playerList.getMaxPlayers(),
		//$$ 		playerList.getViewDistance(), playerList.getSimulationDistance(), rules.getBoolean(GameRules.RULE_REDUCEDDEBUGINFO),
		//$$ 		!rules.getBoolean(GameRules.RULE_DO_IMMEDIATE_RESPAWN), level.isDebug(), level.isFlat(), player.getLastDeathLocation()
		//$$ 		//#if MC >= 1.20
		//$$ 		//$$ , player.getPortalCooldown()
		//$$ 		//#endif
		//$$ ));
		//$$ player.connection.send(new ClientboundRespawnPacket(level.dimensionTypeId(), level.dimension(), seed, gameType, previousMode, level.isDebug(), level.isFlat(), (byte)0, player.getLastDeathLocation()
		//$$ 		//#if MC >= 1.20
		//$$ 		//$$ , player.getPortalCooldown()
		//$$ 		//#endif
		//$$ ));
		//#elseif MC >= 1.16.5
		//$$ //#if MC >= 1.18.2
		//$$ //$$ Holder<DimensionType> dimensionType = level.dimensionTypeRegistration();
		//$$ //#else
		//$$ DimensionType dimensionType = level.dimensionType();
		//$$ //#endif
		//$$ player.connection.send(new ClientboundLoginPacket(player.getId(),
		//$$ 		//#if MC >= 1.18.2
		//$$ 		//$$ level.getLevelData().isHardcore(), gameType, previousMode, player.server.levelKeys(), player.server.registryAccess(), dimensionType, level.dimension(), seed,
		//$$ 		//$$ playerList.getMaxPlayers(), playerList.getViewDistance(), playerList.getSimulationDistance(),
		//$$ 		//#else
		//$$ 		gameType, previousMode, seed, level.getLevelData().isHardcore(), player.server.levelKeys(),
		//$$ 		((PlayerListAccessor)playerList).getRegistryHolder$TISCM(), dimensionType, level.dimension(), playerList.getMaxPlayers(), playerList.getViewDistance(),
		//$$ 		//#endif
		//$$ 		rules.getBoolean(GameRules.RULE_REDUCEDDEBUGINFO), !rules.getBoolean(GameRules.RULE_DO_IMMEDIATE_RESPAWN), level.isDebug(), level.isFlat()));
		//$$ player.connection.send(new ClientboundRespawnPacket(dimensionType, level.dimension(), seed, gameType, previousMode, level.isDebug(), level.isFlat(), false));
		//#else
		DimensionType temporaryDimension = player.dimension == DimensionType.OVERWORLD ? DimensionType.NETHER : DimensionType.OVERWORLD;

		// Login assigns the entity ID. A dimension change rebuilds the world and resets the client's loading state.
		//#if MC >= 1.15
		long seed = LevelData.obfuscateSeed(level.getLevelData().getSeed());
		player.connection.send(new ClientboundLoginPacket(player.getId(), gameType, seed, level.getLevelData().isHardcore(), temporaryDimension, playerList.getMaxPlayers(),
				level.getLevelData().getGeneratorType(), playerList.getViewDistance(), rules.getBoolean(GameRules.RULE_REDUCEDDEBUGINFO), !rules.getBoolean(GameRules.RULE_DO_IMMEDIATE_RESPAWN)));
		player.connection.send(new ClientboundRespawnPacket(player.dimension, seed, level.getLevelData().getGeneratorType(), gameType));
		//#else
		//$$ player.connection.send(new ClientboundLoginPacket(player.getId(), gameType, level.getLevelData().isHardcore(), temporaryDimension, playerList.getMaxPlayers(),
		//$$ 		level.getLevelData().getGeneratorType(), playerList.getViewDistance(), rules.getBoolean(GameRules.RULE_REDUCEDDEBUGINFO)));
		//$$ player.connection.send(new ClientboundRespawnPacket(player.dimension, level.getLevelData().getGeneratorType(), gameType));
		//#endif
		//#endif

		//#if MC >= 1.16.5
		//$$ // Login clears the remote client's tag bindings.
		//$$ //#if MC >= 1.19.3
		//$$ //$$ player.connection.send(new ClientboundUpdateTagsPacket(TagNetworkSerialization.serializeTagsToNetwork(player.server.registries())));
		//$$ //#elseif MC >= 1.18.2
		//$$ //$$ player.connection.send(new ClientboundUpdateTagsPacket(TagNetworkSerialization.serializeTagsToNetwork(player.server.registryAccess())));
		//$$ //#elseif MC >= 1.17.1
		//$$ //$$ player.connection.send(new ClientboundUpdateTagsPacket(player.server.getTags().serializeToNetwork(player.server.registryAccess())));
		//$$ //#else
		//$$ player.connection.send(new ClientboundUpdateTagsPacket(player.server.getTags()));
		//$$ //#endif
		//#endif

		player.connection.send(new ClientboundChangeDifficultyPacket(level.getLevelData().getDifficulty(), level.getLevelData().isDifficultyLocked()));
		playerList.sendLevelInfo(player, level);
		((PlayerListAccessor)playerList).invokeUpdateEntireScoreboard$TISCM(level.getScoreboard(), player);
	}

	private static void sendControlledPlayerState(ServerPlayer player, ServerPlayer previousPlayer)
	{
		PlayerList playerList = player.server.getPlayerList();
		//#if MC >= 1.17.1
		//$$ player.connection.send(new ClientboundPlayerAbilitiesPacket(player.getAbilities()));
		//#else
		player.connection.send(new ClientboundPlayerAbilitiesPacket(player.abilities));
		//#endif
		playerList.sendPlayerPermissionLevel(player);

		// Vanilla sends dirty statistics when the client next requests them.
		player.getStats().markAllDirty();
		replaceClientRecipeBook(player, previousPlayer);
		((PlayerAdvancementsWithFullResync)player.getAdvancements()).syncVisibleAdvancements$TISCM(player);
		playerList.sendAllPlayerInfo(player);

		player.connection.send(new ClientboundSetHealthPacket(player.getHealth(), player.getFoodData().getFoodLevel(), player.getFoodData().getSaturationLevel()));
		player.connection.send(new ClientboundSetExperiencePacket(player.experienceProgress, player.totalExperience, player.experienceLevel));

		sendEntityState(player);
		sendRemainingItemCooldowns(player);
	}

	/**
	 * Reference: {@link net.minecraft.server.level.ServerEntity#sendPairingData}
	 */
	private static void sendEntityState(ServerPlayer player)
	{
		//#if MC >= 1.19.3
		//$$ List<SynchedEntityData.DataValue<?>> values = player.getEntityData().getNonDefaultValues();
		//$$ if (values != null)
		//$$ {
		//$$ 	player.connection.send(new ClientboundSetEntityDataPacket(player.getId(), values));
		//$$ }
		//#else
		player.connection.send(SetEntityDataPacketRewriter.createPacket(player.getId(), player.getEntityData().getAll()));
		//#endif

		//#if MC >= 1.16.5
		//$$ player.connection.send(new ClientboundUpdateAttributesPacket(player.getId(), player.getAttributes().getSyncableAttributes()));
		//#else
		player.connection.send(new ClientboundUpdateAttributesPacket(player.getId(), ((ModifiableAttributeMap)player.getAttributes()).getSyncableAttributes()));
		//#endif
		PlayerUtils.sendActiveEffects(player, player);
	}

	/**
	 * Recipe book INIT adds recipes to the existing book in {@link net.minecraft.client.multiplayer.ClientPacketListener#handleAddOrRemoveRecipes}.
	 */
	private static void replaceClientRecipeBook(ServerPlayer player, ServerPlayer previousPlayer)
	{
		RecipeBookAccessor previousBook = (RecipeBookAccessor)previousPlayer.getRecipeBook();
		Set<ResourceLocation> recipes = new HashSet<>(previousBook.getKnown$TISCM());
		recipes.addAll(previousBook.getHighlight$TISCM());

		//#if MC >= 1.16.5
		//$$ player.connection.send(new ClientboundRecipePacket(ClientboundRecipePacket.State.REMOVE, recipes, Collections.emptySet(), player.getRecipeBook().getBookSettings()));
		//#else
		player.connection.send(new ClientboundRecipePacket(ClientboundRecipePacket.State.REMOVE, recipes, Collections.emptySet(), false, false, false, false));
		//#endif
		player.getRecipeBook().sendInitialRecipeBook(player);
	}

	/**
	 * Reference: {@link net.minecraft.world.item.ItemCooldowns#getCooldownPercent}
	 */
	private static void sendRemainingItemCooldowns(ServerPlayer player)
	{
		ItemCooldownsAccessor cooldowns = (ItemCooldownsAccessor)player.getCooldowns();
		for (Map.Entry<Item, ?> entry : cooldowns.getCooldowns$TISCM().entrySet())
		{
			int remaining = ((CooldownInstanceAccessor)entry.getValue()).getEndTime$TISCM() - cooldowns.getTickCount$TISCM();
			if (remaining > 0)
			{
				player.connection.send(new ClientboundCooldownPacket(entry.getKey(), remaining));
			}
		}
	}

	private static void resetPlayerMovementAndContainerChecks(ServerGamePacketListenerImpl listener)
	{
		ServerGamePacketListenerImplAccessor accessor = (ServerGamePacketListenerImplAccessor)listener;
		accessor.setAwaitingPositionFromClient$TISCM(null);
		accessor.setClientIsFloating$TISCM(false);
		accessor.setAboveGroundTickCount$TISCM(0);
		accessor.setClientVehicleIsFloating$TISCM(false);
		accessor.setAboveGroundVehicleTickCount$TISCM(0);
		accessor.setLastVehicle$TISCM(null);
		//#if MC < 1.17.1
		accessor.getExpectedAcks$TISCM().clear();
		//#endif
		listener.resetPosition();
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

	public static void removePlayerFromChunkTracking(ServerPlayer player)
	{
		((ChunkMapAccessor)player.getLevel().getChunkSource().chunkMap).invokeUpdatePlayerStatus$TISCM(player, false);
	}

	private static void addPlayerToChunkAndEntityTracking(ServerPlayer player)
	{
		ChunkMap chunkMap = player.getLevel().getChunkSource().chunkMap;
		((ChunkMapAccessor)chunkMap).invokeUpdatePlayerStatus$TISCM(player, true);
		chunkMap.move(player);
	}
}
