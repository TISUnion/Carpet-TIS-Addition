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

import carpettisaddition.commands.playerattach.packet.SetEntityDataPacketRewriter;
import carpettisaddition.mixins.command.playerattach.connection.ServerGamePacketListenerAccessor;
import carpettisaddition.mixins.command.playerattach.initialization.CooldownInstanceAccessor;
import carpettisaddition.mixins.command.playerattach.initialization.ItemCooldownsAccessor;
import carpettisaddition.mixins.command.playerattach.initialization.PlayerListAccessor;
import carpettisaddition.mixins.command.playerattach.initialization.RecipeBookAccessor;
import carpettisaddition.mixins.command.playerattach.tracking.ChunkMapAccessor;
import carpettisaddition.mixins.command.playerattach.tracking.ServerPlayerAccessor;
import carpettisaddition.mixins.command.playerattach.tracking.TrackedEntityAccessor;
import net.minecraft.network.protocol.game.ClientboundChangeDifficultyPacket;
import net.minecraft.network.protocol.game.ClientboundCooldownPacket;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerAbilitiesPacket;
//#if MC >= 1.17.1
//$$ import net.minecraft.network.protocol.game.ClientboundPlayerCombatKillPacket;
//#else
import net.minecraft.network.protocol.game.ClientboundPlayerCombatPacket;
//#endif
import net.minecraft.network.protocol.game.ClientboundPlayerInfoPacket;
import net.minecraft.network.protocol.game.ClientboundRecipePacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetExperiencePacket;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;

import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

//#if MC >= 1.16.5
//$$ import net.minecraft.network.protocol.game.ClientboundUpdateTagsPacket;
//$$ import net.minecraft.world.level.biome.BiomeManager;
//#else
import net.minecraft.world.entity.ai.attributes.ModifiableAttributeMap;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelData;
//#endif

/** Rebuilds the controlling client's player and world state. */
public final class PlayerAttachmentClientInitializer
{
	private PlayerAttachmentClientInitializer()
	{
	}

	/**
	 * Reference: {@link PlayerList#placeNewPlayer} for player list and tracking order, {@link ServerPlayer#tick} for queued entity removals.
	 * See {@link net.minecraft.client.multiplayer.ClientPacketListener#handleMovePlayer} for teleport confirmation and {@link ServerPlayer#die} for the death screen packet.
	 */
	static void initializeClientForControlledPlayer(ServerPlayer controlledPlayer, ServerPlayer previousPlayer)
	{
		ServerGamePacketListenerImpl clientListener = controlledPlayer.connection;
		resetPlayerMovementAndContainerChecks(clientListener);
		//#if MC < 1.17.1
		((ServerPlayerAccessor)controlledPlayer).getEntitiesToRemove$TISCM().clear();
		//#endif

		sendWorldInitialization(controlledPlayer);
		clientListener.send(new ClientboundPlayerInfoPacket(ClientboundPlayerInfoPacket.Action.ADD_PLAYER, controlledPlayer, previousPlayer));
		sendControlledPlayerState(controlledPlayer, previousPlayer);
		((PlayerAttachmentCamera)controlledPlayer).syncCameraWhenTracked$TISCM();
		addPlayerToChunkAndEntityTracking(controlledPlayer);

		//#if MC >= 1.17.1
		//$$ clientListener.teleport(controlledPlayer.getX(), controlledPlayer.getY(), controlledPlayer.getZ(), controlledPlayer.getYRot(), controlledPlayer.getXRot());
		//#else
		clientListener.teleport(controlledPlayer.getX(), controlledPlayer.getY(), controlledPlayer.getZ(), controlledPlayer.yRot, controlledPlayer.xRot);
		//#endif
		clientListener.send(new ClientboundSetEntityMotionPacket(controlledPlayer));

		if (!controlledPlayer.isAlive())
		{
			//#if MC >= 1.17.1
			//$$ clientListener.send(new ClientboundPlayerCombatKillPacket(controlledPlayer.getCombatTracker(), controlledPlayer.getCombatTracker().getDeathMessage()));
			//#else
			clientListener.send(new ClientboundPlayerCombatPacket(controlledPlayer.getCombatTracker(), ClientboundPlayerCombatPacket.Event.ENTITY_DIED, controlledPlayer.getCombatTracker().getDeathMessage()));
			//#endif
		}
	}

	/**
	 * Reference: {@link PlayerList#placeNewPlayer} and {@link PlayerList#respawn} for the login and respawn packets.
	 * See {@link net.minecraft.client.multiplayer.ClientPacketListener#handleLogin} and {@link net.minecraft.client.multiplayer.ClientPacketListener#handleRespawn} for the dimension change.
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
		//$$
		//$$ // Respawn resets the loading state even when the dimension key stays the same.
		//$$ player.connection.send(new ClientboundLoginPacket(player.getId(), gameType, previousMode, seed, level.getLevelData().isHardcore(), player.server.levelKeys(),
		//$$ 		((PlayerListAccessor)playerList).getRegistryHolder$TISCM(), level.dimensionType(), level.dimension(), playerList.getMaxPlayers(), playerList.getViewDistance(),
		//$$ 		rules.getBoolean(GameRules.RULE_REDUCEDDEBUGINFO), !rules.getBoolean(GameRules.RULE_DO_IMMEDIATE_RESPAWN), level.isDebug(), level.isFlat()));
		//$$ player.connection.send(new ClientboundRespawnPacket(level.dimensionType(), level.dimension(), seed, gameType, previousMode, level.isDebug(), level.isFlat(), false));
		//$$ // Login clears the remote client's static tag bindings.
		//#if MC >= 1.17.1
		//$$ player.connection.send(new ClientboundUpdateTagsPacket(player.server.getTags().serializeToNetwork(player.server.registryAccess())));
		//#else
		//$$ player.connection.send(new ClientboundUpdateTagsPacket(player.server.getTags()));
		//#endif
		//#else
		long seed = LevelData.obfuscateSeed(level.getLevelData().getSeed());
		DimensionType temporaryDimension = player.dimension == DimensionType.OVERWORLD ? DimensionType.NETHER : DimensionType.OVERWORLD;

		// Login assigns the entity ID. A dimension change rebuilds the world and resets the client's loading state.
		player.connection.send(new ClientboundLoginPacket(player.getId(), gameType, seed, level.getLevelData().isHardcore(), temporaryDimension, playerList.getMaxPlayers(),
				level.getLevelData().getGeneratorType(), playerList.getViewDistance(), rules.getBoolean(GameRules.RULE_REDUCEDDEBUGINFO), !rules.getBoolean(GameRules.RULE_DO_IMMEDIATE_RESPAWN)));
		player.connection.send(new ClientboundRespawnPacket(player.dimension, seed, level.getLevelData().getGeneratorType(), gameType));
		//#endif

		player.connection.send(new ClientboundChangeDifficultyPacket(level.getLevelData().getDifficulty(), level.getLevelData().isDifficultyLocked()));
		playerList.sendLevelInfo(player, level);
		((PlayerListAccessor)playerList).invokeUpdateEntireScoreboard$TISCM(level.getScoreboard(), player);
	}

	/**
	 * Reference: {@link PlayerList#placeNewPlayer} and {@link PlayerList#sendAllPlayerInfo} for account permissions, abilities, recipes and inventory.
	 * {@link ServerPlayer#doTick} normally sends health and experience as they change.
	 */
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
		playerList.sendAllPlayerInfo(player);

		player.connection.send(new ClientboundSetHealthPacket(player.getHealth(), player.getFoodData().getFoodLevel(), player.getFoodData().getSaturationLevel()));
		player.connection.send(new ClientboundSetExperiencePacket(player.experienceProgress, player.totalExperience, player.experienceLevel));

		sendEntityState(player);
		sendRemainingItemCooldowns(player);
	}

	/**
	 * Reference: {@link net.minecraft.server.level.ServerEntity#sendPairingData} for metadata, attributes and active effects.
	 * Send all values to the controlling client while preserving dirty metadata for other observers.
	 */
	private static void sendEntityState(ServerPlayer player)
	{
		player.connection.send(SetEntityDataPacketRewriter.createPacket(player.getId(), player.getEntityData().getAll()));

		//#if MC >= 1.16.5
		//$$ player.connection.send(new ClientboundUpdateAttributesPacket(player.getId(), player.getAttributes().getSyncableAttributes()));
		//#else
		player.connection.send(new ClientboundUpdateAttributesPacket(player.getId(), ((ModifiableAttributeMap) player.getAttributes()).getSyncableAttributes()));
		//#endif
		for (MobEffectInstance effect : player.getActiveEffects())
		{
			player.connection.send(new ClientboundUpdateMobEffectPacket(player.getId(), effect));
		}
	}

	/**
	 * Reference: {@link net.minecraft.client.multiplayer.ClientPacketListener#handleAddOrRemoveRecipes}. INIT adds to the retained recipe book.
	 */
	private static void replaceClientRecipeBook(ServerPlayer player, ServerPlayer previousPlayer)
	{
		RecipeBookAccessor previousBook = (RecipeBookAccessor) previousPlayer.getRecipeBook();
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
	 * Reference: {@link net.minecraft.world.item.ItemCooldowns#getCooldownPercent} for remaining ticks and {@link net.minecraft.world.item.ServerItemCooldowns#onCooldownStarted} for the packet.
	 */
	private static void sendRemainingItemCooldowns(ServerPlayer player)
	{
		ItemCooldownsAccessor cooldowns = (ItemCooldownsAccessor) player.getCooldowns();
		for (Map.Entry<Item, ?> entry : cooldowns.getCooldowns$TISCM().entrySet())
		{
			int remaining = ((CooldownInstanceAccessor) entry.getValue()).getEndTime$TISCM() - cooldowns.getTickCount$TISCM();
			if (remaining > 0)
			{
				player.connection.send(new ClientboundCooldownPacket(entry.getKey(), remaining));
			}
		}
	}

	/**
	 * Reference: {@link ServerGamePacketListenerImpl#tick}, {@link ServerGamePacketListenerImpl#handleAcceptTeleportPacket} and {@link ServerGamePacketListenerImpl#handleContainerAck}.
	 * Their pending checks belong to the previously controlled player.
	 */
	private static void resetPlayerMovementAndContainerChecks(ServerGamePacketListenerImpl listener)
	{
		ServerGamePacketListenerAccessor accessor = (ServerGamePacketListenerAccessor)listener;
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
	 * Reference: {@link ChunkMap#removeEntity}. Remove the player's subscriptions while keeping the entity visible to other players.
	 */
	static void removePlayerFromEntityTracking(ServerPlayer player)
	{
		ChunkMapAccessor chunkMap = (ChunkMapAccessor)player.getLevel().getChunkSource().chunkMap;
		for (Object tracker : chunkMap.getEntityTrackers$TISCM().values())
		{
			((TrackedEntityAccessor)tracker).invokeRemovePlayer$TISCM(player);
		}
	}

	static void removePlayerFromChunkTracking(ServerPlayer player)
	{
		((ChunkMapAccessor)player.getLevel().getChunkSource().chunkMap).invokeUpdatePlayerStatus$TISCM(player, false);
	}

	/**
	 * Reference: {@link ChunkMap#updatePlayerStatus} and {@link ChunkMap#move} for chunk subscriptions and entity pairing.
	 */
	private static void addPlayerToChunkAndEntityTracking(ServerPlayer player)
	{
		ChunkMap chunkMap = player.getLevel().getChunkSource().chunkMap;
		((ChunkMapAccessor)chunkMap).invokeUpdatePlayerStatus$TISCM(player, true);
		chunkMap.move(player);
	}
}
