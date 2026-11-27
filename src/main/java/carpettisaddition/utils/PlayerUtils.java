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

import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import net.minecraft.server.bossevents.CustomBossEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;

//#if MC < 1.21
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.world.effect.MobEffectInstance;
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

	public static void sendCustomBossEvents(
			ServerPlayer player
			//#if MC < 1.20.2
			, ServerPlayer previousPlayer
			//#endif
	)
	{
		for (CustomBossEvent event : PlayerUtils.getServerFromPlayer(player).getCustomBossEvents().getEvents())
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
