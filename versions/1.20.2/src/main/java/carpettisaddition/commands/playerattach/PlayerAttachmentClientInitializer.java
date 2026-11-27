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

import carpettisaddition.mixins.command.playerattach.connection.ServerGamePacketListenerAccessor;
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
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.GameRules;

import java.util.List;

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
public final class PlayerAttachmentClientInitializer
{
	private PlayerAttachmentClientInitializer()
	{
	}

	public static void initializeClientForControlledPlayer(ServerPlayer controlledPlayer, PlayerAttachmentReconfiguration configuration)
	{
		ServerGamePacketListenerImpl clientListener = controlledPlayer.connection;
		resetPlayerMovementAndContainerChecks(clientListener);

		sendWorldInitialization(controlledPlayer);
		configuration.sendPlayerListAndMessages();
		sendControlledPlayerState(controlledPlayer);
		PlayerUtils.sendCustomBossEvents(controlledPlayer);
		((PlayerAttachmentEntityTracking)controlledPlayer).prepareEntityTracking$TISCM();
		addPlayerToChunkAndEntityTracking(controlledPlayer);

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
		PlayerList playerList = player.server.getPlayerList();
		ServerLevel level = player.serverLevel();
		GameRules rules = level.getGameRules();

		player.connection.send(new ClientboundLoginPacket(player.getId(), level.getLevelData().isHardcore(), player.server.levelKeys(), playerList.getMaxPlayers(),
				playerList.getViewDistance(), playerList.getSimulationDistance(), rules.getBoolean(GameRules.RULE_REDUCEDDEBUGINFO), !rules.getBoolean(GameRules.RULE_DO_IMMEDIATE_RESPAWN),
				rules.getBoolean(GameRules.RULE_LIMITED_CRAFTING), player.createCommonSpawnInfo(level)
				//#if MC >= 1.20.5
				//$$ , player.server.enforceSecureProfile()
				//#endif
		));
		//#if MC >= 1.21.2
		//$$ RecipeManager recipes = player.server.getRecipeManager();
		//$$ player.connection.send(new ClientboundUpdateRecipesPacket(recipes.getSynchronizedItemProperties(), recipes.getSynchronizedStonecutterRecipes()));
		//#elseif MC >= 1.20.5
		//$$ player.connection.send(new ClientboundUpdateRecipesPacket(player.server.getRecipeManager().getOrderedRecipes()));
		//#else
		player.connection.send(new ClientboundUpdateRecipesPacket(player.server.getRecipeManager().getRecipes()));
		// Before 1.20.5 the secure-chat setting arrives in ServerData instead of Login.
		if (player.server.getStatus() != null)
		{
			player.sendServerStatus(player.server.getStatus());
		}
		//#endif

		player.connection.send(new ClientboundChangeDifficultyPacket(level.getLevelData().getDifficulty(), level.getLevelData().isDifficultyLocked()));
		playerList.sendLevelInfo(player, level);
		((PlayerListAccessor)playerList).invokeUpdateEntireScoreboard$TISCM(level.getScoreboard(), player);
	}

	private static void sendControlledPlayerState(ServerPlayer player)
	{
		PlayerList playerList = player.server.getPlayerList();
		player.connection.send(new ClientboundPlayerAbilitiesPacket(player.getAbilities()));
		playerList.sendPlayerPermissionLevel(player);

		// Vanilla sends dirty statistics when the client next requests them.
		player.getStats().markAllDirty();
		player.getRecipeBook().sendInitialRecipeBook(player);
		((PlayerAttachmentAdvancements)player.getAdvancements()).syncVisibleAdvancements$TISCM(player);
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
		ServerGamePacketListenerAccessor accessor = (ServerGamePacketListenerAccessor)listener;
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

	public static void removePlayerFromChunkTracking(ServerPlayer player)
	{
		((ChunkMapAccessor)player.serverLevel().getChunkSource().chunkMap).invokeUpdatePlayerStatus$TISCM(player, false);
	}

	private static void addPlayerToChunkAndEntityTracking(ServerPlayer player)
	{
		ChunkMap chunkMap = player.serverLevel().getChunkSource().chunkMap;
		player.setChunkTrackingView(ChunkTrackingView.EMPTY);
		((ChunkMapAccessor)chunkMap).invokeUpdateChunkTracking$TISCM(player);
		chunkMap.move(player);
	}
}
