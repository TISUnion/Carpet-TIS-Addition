/*
 * This file is part of the Carpet TIS Addition project, licensed under the
 * GNU Lesser General Public License v3.0
 *
 * Copyright (C) 2025  Fallen_Breath and contributors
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

package carpettisaddition.utils;

import carpettisaddition.mixins.command.playerattach.initialization.EndDragonFightAccessor;
import carpettisaddition.mixins.command.raid.RaidAccessor;
import carpettisaddition.mixins.command.raid.RaidManagerAccessor;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

//#if MC < 1.21
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.world.effect.MobEffectInstance;
//#endif

//#if MC < 1.16
import net.minecraft.world.level.dimension.end.TheEndDimension;
//#endif

public class PlayerUtils
{
	public static boolean isOperator(MinecraftServer server, Player player)
	{
		return server.getPlayerList().isOp(
				//#if MC >= 1.21.9
				//$$ player.nameAndId()
				//#else
				player.getGameProfile()
				//#endif
		);
	}

	@NotNull
	public static MinecraftServer getServerFromPlayer(ServerPlayer player)
	{
		return player.getLevel().getServer();
	}

	public static void sendActiveEffects(ServerPlayer recipient, LivingEntity entity)
	{
		//#if MC >= 1.21
		//$$ PlayerUtils.getServerFromPlayer(recipient).getPlayerList().sendActiveEffects(entity, recipient.connection);
		//#else
		for (MobEffectInstance effect : entity.getActiveEffects())
		{
			recipient.connection.send(new ClientboundUpdateMobEffectPacket(entity.getId(), effect
					//#if MC >= 1.20.5
					//$$ , false
					//#endif
			));
		}
		//#endif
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
