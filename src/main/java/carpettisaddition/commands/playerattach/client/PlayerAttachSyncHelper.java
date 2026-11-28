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

import carpettisaddition.commands.playerattach.interfaces.PlayerAdvancementsWithFullResync;
import carpettisaddition.mixins.command.playerattach.connection.ServerGamePacketListenerImplAccessor;
import carpettisaddition.mixins.command.playerattach.initialization.CooldownInstanceAccessor;
import carpettisaddition.mixins.command.playerattach.initialization.EndDragonFightAccessor;
import carpettisaddition.mixins.command.playerattach.initialization.ItemCooldownsAccessor;
import carpettisaddition.mixins.command.raid.RaidAccessor;
import carpettisaddition.mixins.command.raid.RaidManagerAccessor;
import carpettisaddition.utils.PlayerUtils;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import net.minecraft.network.protocol.game.ClientboundCooldownPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerAbilitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSetExperiencePacket;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.level.dimension.end.EndDragonFight;

import java.util.ArrayList;
import java.util.List;

//#if MC < 1.20.2
import carpettisaddition.mixins.command.playerattach.initialization.RecipeBookAccessor;
import net.minecraft.network.protocol.game.ClientboundRecipePacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
//#endif

//#if MC >= 1.19.3
//$$ import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
//$$ import net.minecraft.network.syncher.SynchedEntityData;
//#else
import carpettisaddition.commands.playerattach.packet.SetEntityDataPacketRewriter;
//#endif

//#if MC < 1.16.5
import net.minecraft.world.entity.ai.attributes.ModifiableAttributeMap;
//#endif

//#if MC < 1.16
import net.minecraft.world.level.dimension.end.TheEndDimension;
//#endif

public final class PlayerAttachSyncHelper
{
	private PlayerAttachSyncHelper()
	{
	}

	public static void sendControlledPlayerState(
			ServerPlayer player
			//#if MC < 1.20.2
			, ServerPlayer previousPlayer
			//#endif
	)
	{
		PlayerList playerList = PlayerUtils.getServerFromPlayer(player).getPlayerList();
		//#if MC >= 1.17.1
		//$$ player.connection.send(new ClientboundPlayerAbilitiesPacket(player.getAbilities()));
		//#else
		player.connection.send(new ClientboundPlayerAbilitiesPacket(player.abilities));
		//#endif
		playerList.sendPlayerPermissionLevel(player);

		// Vanilla sends dirty statistics when the client next requests them.
		player.getStats().markAllDirty();
		//#if MC < 1.20.2
		removePreviousRecipes(player, previousPlayer);
		//#endif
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
		//#if MC >= 26.3
		//$$ player.sendPostEffects();
		//#endif
	}

	//#if MC < 1.20.2
	/**
	 * Recipe book INIT adds recipes to the existing book in {@link net.minecraft.client.multiplayer.ClientPacketListener#handleAddOrRemoveRecipes}.
	 */
	private static void removePreviousRecipes(ServerPlayer player, ServerPlayer previousPlayer)
	{
		RecipeBookAccessor previousBook = (RecipeBookAccessor)previousPlayer.getRecipeBook();
		Set<ResourceLocation> recipes = new HashSet<>(previousBook.getKnown$TISCM());
		recipes.addAll(previousBook.getHighlight$TISCM());

		//#if MC >= 1.16.5
		//$$ player.connection.send(new ClientboundRecipePacket(ClientboundRecipePacket.State.REMOVE, recipes, Collections.emptySet(), player.getRecipeBook().getBookSettings()));
		//#else
		player.connection.send(new ClientboundRecipePacket(ClientboundRecipePacket.State.REMOVE, recipes, Collections.emptySet(), false, false, false, false));
		//#endif
	}
	//#endif

	/**
	 * Reference: {@link net.minecraft.world.item.ItemCooldowns#getCooldownPercent}
	 */
	private static void sendRemainingItemCooldowns(ServerPlayer player)
	{
		ItemCooldownsAccessor cooldowns = (ItemCooldownsAccessor)player.getCooldowns();
		//#if MC >= 1.20.2
		//$$ for (var entry : cooldowns.getCooldowns$TISCM().entrySet())
		//#else
		for (Map.Entry<Item, ?> entry : cooldowns.getCooldowns$TISCM().entrySet())
		//#endif
		{
			int remaining = ((CooldownInstanceAccessor)entry.getValue()).getEndTime$TISCM() - cooldowns.getTickCount$TISCM();
			if (remaining > 0)
			{
				player.connection.send(new ClientboundCooldownPacket(entry.getKey(), remaining));
			}
		}
	}

	public static void resetPlayerMovementAndContainerChecks(ServerGamePacketListenerImpl listener)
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

	public static void sendBossEvents(
			ServerPlayer player
			//#if MC < 1.20.2
			, ServerPlayer previousPlayer
			//#endif
	)
	{
		MinecraftServer server = PlayerUtils.getServerFromPlayer(player);
		List<ServerBossEvent> events = new ArrayList<>(server.getCustomBossEvents().getEvents());
		// A player can remain on the previous level's recipient list until its next scan.
		for (ServerLevel level : server.getAllLevels())
		{
			//#if MC >= 1.16
			//$$ EndDragonFight fight = level.dragonFight();
			//#else
			EndDragonFight fight = level.dimension instanceof TheEndDimension ? ((TheEndDimension)level.dimension).getDragonFight() : null;
			//#endif
			if (fight != null)
			{
				events.add(((EndDragonFightAccessor)fight).getDragonEvent$TISCM());
			}
			for (Raid raid : ((RaidManagerAccessor)level.getRaids()).getRaids().values())
			{
				events.add(((RaidAccessor)raid).getRaidEvent$TISCM());
			}
		}
		for (ServerBossEvent event : events)
		{
			if (!event.isVisible())
			{
				continue;
			}
			if (event.getPlayers().contains(player))
			{
				//#if MC >= 1.17
				//$$ player.connection.send(ClientboundBossEventPacket.createAddPacket(event));
				//#else
				player.connection.send(new ClientboundBossEventPacket(ClientboundBossEventPacket.Operation.ADD, event));
				//#endif
			}
			//#if MC < 1.20.2
			// The play-only switch retains the previous player's boss overlay.
			else if (event.getPlayers().contains(previousPlayer))
			{
				//#if MC >= 1.17
				//$$ player.connection.send(ClientboundBossEventPacket.createRemovePacket(event.getId()));
				//#else
				player.connection.send(new ClientboundBossEventPacket(ClientboundBossEventPacket.Operation.REMOVE, event));
				//#endif
			}
			//#endif
		}
	}
}
