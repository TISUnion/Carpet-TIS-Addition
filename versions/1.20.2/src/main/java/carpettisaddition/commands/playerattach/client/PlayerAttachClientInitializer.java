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

import carpettisaddition.commands.playerattach.interfaces.PlayerAdvancementsWithFullResync;

import carpettisaddition.commands.playerattach.connection.PlayerAttachReconfiguration;

import carpettisaddition.mixins.command.playerattach.connection.ServerGamePacketListenerImplAccessor;
import carpettisaddition.mixins.command.playerattach.initialization.CooldownInstanceAccessor;
import carpettisaddition.mixins.command.playerattach.initialization.ItemCooldownsAccessor;
import carpettisaddition.mixins.command.playerattach.initialization.PlayerListAccessor;
import carpettisaddition.mixins.command.playerattach.tracking.ChunkMapAccessor;
import carpettisaddition.mixins.command.playerattach.tracking.TrackedEntityAccessor;
import carpettisaddition.utils.PlayerUtils;
import net.minecraft.network.protocol.game.ClientboundChangeDifficultyPacket;
import net.minecraft.network.protocol.game.ClientboundCooldownPacket;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerAbilitiesPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerCombatKillPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetExperiencePacket;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateRecipesPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.GameRules;

import java.util.List;

//#if MC >= 1.21.6
//$$ import carpettisaddition.mixins.command.playerattach.tracking.ServerWaypointManagerAccessor;
//$$ import net.minecraft.server.waypoints.ServerWaypointManager;
//#endif

//#if MC >= 1.21.2
//$$ import net.minecraft.world.entity.PositionMoveRotation;
//$$ import net.minecraft.world.item.crafting.RecipeManager;
//$$ import java.util.Set;
//#else
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
//#endif

/**
 * mc >= 1.20.2: subproject 1.20.2                 <--------
 * mc <  1.20.2: subproject 1.15.2 (main project)
 *
 * The configuration handshake creates a fresh client play listener before Login.
 */
public final class PlayerAttachClientInitializer
{
	private PlayerAttachClientInitializer()
	{
	}

	public static void initializeClientForControlledPlayer(ServerPlayer controlledPlayer, PlayerAttachReconfiguration configuration)
	{
		ServerGamePacketListenerImpl clientListener = controlledPlayer.connection;
		resetPlayerMovementAndContainerChecks(clientListener);

		sendWorldInitialization(controlledPlayer);
		configuration.sendPlayerListAndMessages();
		sendControlledPlayerState(controlledPlayer);
		PlayerUtils.sendBossEvents(controlledPlayer);
		((ServerPlayerWithPlayerAttachTracking)controlledPlayer).prepareEntityTracking$TISCM();
		addPlayerToChunkAndEntityTracking(controlledPlayer);
		//#if MC >= 1.21.6
		//$$ if (controlledPlayer.isReceivingWaypoints())
		//$$ {
		//$$ 	// As in ServerWaypointManager.addPlayer, choose the waypoint type using the receiver's current chunk view.
		//$$ 	ServerWaypointManager waypoints = controlledPlayer.level().getWaypointManager();
		//$$ 	waypoints.transmitters().forEach(transmitter -> ((ServerWaypointManagerAccessor)waypoints).invokeCreateConnection$TISCM(controlledPlayer, transmitter));
		//$$ }
		//#endif

		//#if MC >= 1.21.2
		//$$ clientListener.teleport(new PositionMoveRotation(controlledPlayer.position(), controlledPlayer.getDeltaMovement(), controlledPlayer.getYRot(), controlledPlayer.getXRot()), Set.of());
		//#else
		clientListener.teleport(controlledPlayer.getX(), controlledPlayer.getY(), controlledPlayer.getZ(), controlledPlayer.getYRot(), controlledPlayer.getXRot());
		clientListener.send(new ClientboundSetEntityMotionPacket(controlledPlayer));
		//#endif

		if (!controlledPlayer.isAlive())
		{
			clientListener.send(new ClientboundPlayerCombatKillPacket(controlledPlayer.getId(), controlledPlayer.getCombatTracker().getDeathMessage()));
		}
	}

	/**
	 * Reference: {@link PlayerList#placeNewPlayer} and {@link PlayerList#respawn}
	 */
	private static void sendWorldInitialization(ServerPlayer player)
	{
		ServerLevel level = player.serverLevel();
		MinecraftServer server = level.getServer();
		PlayerList playerList = server.getPlayerList();
		GameRules rules = level.getGameRules();

		player.connection.send(new ClientboundLoginPacket(player.getId(), level.getLevelData().isHardcore(), server.levelKeys(), playerList.getMaxPlayers(),
				playerList.getViewDistance(), playerList.getSimulationDistance(),
				//#if MC >= 1.21.11
				//$$ rules.get(GameRules.REDUCED_DEBUG_INFO), !rules.get(GameRules.IMMEDIATE_RESPAWN), rules.get(GameRules.LIMITED_CRAFTING),
				//#else
				rules.getBoolean(GameRules.RULE_REDUCEDDEBUGINFO), !rules.getBoolean(GameRules.RULE_DO_IMMEDIATE_RESPAWN), rules.getBoolean(GameRules.RULE_LIMITED_CRAFTING),
				//#endif
				player.createCommonSpawnInfo(level)
				//#if MC >= 26.2
				//$$ , server.usesAuthentication()
				//#endif
				//#if MC >= 1.20.5
				//$$ , server.enforceSecureProfile()
				//#endif
		));
		//#if MC >= 1.21.2
		//$$ RecipeManager recipes = server.getRecipeManager();
		//$$ player.connection.send(new ClientboundUpdateRecipesPacket(recipes.getSynchronizedItemProperties(), recipes.getSynchronizedStonecutterRecipes()));
		//#elseif MC >= 1.20.5
		//$$ player.connection.send(new ClientboundUpdateRecipesPacket(server.getRecipeManager().getOrderedRecipes()));
		//#else
		player.connection.send(new ClientboundUpdateRecipesPacket(server.getRecipeManager().getRecipes()));
		// Before 1.20.5 the secure-chat setting arrives in ServerData instead of Login.
		if (server.getStatus() != null)
		{
			player.sendServerStatus(server.getStatus());
		}
		//#endif

		player.connection.send(new ClientboundChangeDifficultyPacket(level.getLevelData().getDifficulty(), level.getLevelData().isDifficultyLocked()));
		playerList.sendLevelInfo(player, level);
		((PlayerListAccessor)playerList).invokeUpdateEntireScoreboard$TISCM(level.getScoreboard(), player);
	}

	private static void sendControlledPlayerState(ServerPlayer player)
	{
		PlayerList playerList = PlayerUtils.getServerFromPlayer(player).getPlayerList();
		player.connection.send(new ClientboundPlayerAbilitiesPacket(player.getAbilities()));
		playerList.sendPlayerPermissionLevel(player);

		// Vanilla sends dirty statistics when the client next requests them.
		player.getStats().markAllDirty();
		player.getRecipeBook().sendInitialRecipeBook(player);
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
		List<SynchedEntityData.DataValue<?>> values = player.getEntityData().getNonDefaultValues();
		if (values != null)
		{
			player.connection.send(new ClientboundSetEntityDataPacket(player.getId(), values));
		}

		player.connection.send(new ClientboundUpdateAttributesPacket(player.getId(), player.getAttributes().getSyncableAttributes()));
		PlayerUtils.sendActiveEffects(player, player);
		//#if MC >= 26.3
		//$$ player.sendPostEffects();
		//#endif
	}

	/**
	 * Reference: {@link net.minecraft.world.item.ItemCooldowns#getCooldownPercent}
	 */
	private static void sendRemainingItemCooldowns(ServerPlayer player)
	{
		ItemCooldownsAccessor cooldowns = (ItemCooldownsAccessor)player.getCooldowns();
		for (var entry : cooldowns.getCooldowns$TISCM().entrySet())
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
		listener.resetPosition();
	}

	/**
	 * Remove the player as an observer while keeping its entity visible to other players.
	 */
	public static void removePlayerFromEntityTracking(ServerPlayer player)
	{
		ChunkMapAccessor chunkMap = (ChunkMapAccessor)player.serverLevel().getChunkSource().chunkMap;
		for (Object tracker : chunkMap.getEntityTrackers$TISCM().values())
		{
			((TrackedEntityAccessor)tracker).invokeRemovePlayer$TISCM(player);
		}
	}

	private static void addPlayerToChunkAndEntityTracking(ServerPlayer player)
	{
		ChunkMap chunkMap = player.serverLevel().getChunkSource().chunkMap;
		player.setChunkTrackingView(ChunkTrackingView.EMPTY);
		((ChunkMapAccessor)chunkMap).invokeUpdateChunkTracking$TISCM(player);
		chunkMap.move(player);
	}
}
