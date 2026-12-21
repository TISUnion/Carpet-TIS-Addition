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

package carpettisaddition.render.server;

import carpettisaddition.CarpetTISAdditionSettings;
import carpettisaddition.commands.possession.PossessionAccess;
import carpettisaddition.helpers.carpet.shape.ShapeSender;
import carpettisaddition.helpers.carpet.shape.ShapeUtil;
import carpettisaddition.network.TISCMFeature;
import carpettisaddition.network.TISCMProtocol;
import carpettisaddition.network.TISCMServerPacketHandler;
import carpettisaddition.render.ShapeGroup;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

import java.util.List;
import java.util.Set;

public class ShapeServerManager
{
	public static Sender createSender()
	{
		return new Sender();
	}

	public static void add(Iterable<ServerPlayer> players, ShapeGroup group)
	{
		createSender().addPlayers(players).addGroup(group).send();
	}

	public static void add(Iterable<ServerPlayer> players, Iterable<ShapeGroup> groups)
	{
		createSender().addPlayers(players).addGroups(groups).send();
	}

	public static void remove(Iterable<ServerPlayer> players, ShapeGroup group)
	{
		createSender().addPlayers(players).addGroup(group).erase();
	}

	public static void remove(Iterable<ServerPlayer> players, Iterable<ShapeGroup> groups)
	{
		createSender().addPlayers(players).addGroups(groups).erase();
	}

	public static boolean canSendPreciseShapes(ServerPlayer player)
	{
		if (PossessionAccess.isClientControlledFakePlayer(player))
		{
			return false;
		}
		ServerGamePacketListenerImpl networkHandler = PossessionAccess.getRealGameListener(player.connection);
		return canUseTISCMShapes(networkHandler) || (canUseScarpetShapes(player) && ShapeUtil.supportsPreciseShapes(player));
	}

	private static boolean canUseScarpetShapes(ServerPlayer player)
	{
		return !CarpetTISAdditionSettings.ultraSecretSetting.equals("shape_force_tiscm") && ShapeSender.isCarpetPlayer(player);
	}

	private static boolean canUseTISCMShapes(ServerGamePacketListenerImpl networkHandler)
	{
		TISCMServerPacketHandler handler = TISCMServerPacketHandler.getInstance();
		return !CarpetTISAdditionSettings.ultraSecretSetting.equals("shape_force_scarpet") &&
				CarpetTISAdditionSettings.tiscmNetworkProtocol &&
				handler.doesClientSupport(networkHandler, TISCMProtocol.S2C.SHAPE_ADD) &&
				handler.doesClientSupport(networkHandler, TISCMProtocol.S2C.SHAPE_REMOVE) &&
				handler.getClientFeatureOrDefault(networkHandler, TISCMFeature.SHAPE_RENDERING, 0) >= 1;
	}

	private static void sendShapes(Sender sender, boolean add)
	{
		List<ServerGamePacketListenerImpl> networkHandlers = Lists.newArrayList();
		List<ServerPlayer> scarpetPlayers = Lists.newArrayList();
		for (ServerPlayer player : sender.players)
		{
			if (PossessionAccess.isClientControlledFakePlayer(player))
			{
				continue;
			}
			ServerGamePacketListenerImpl networkHandler = PossessionAccess.getRealGameListener(player.connection);
			if (canUseTISCMShapes(networkHandler))
			{
				networkHandlers.add(networkHandler);
			}
			else if (canUseScarpetShapes(player))
			{
				scarpetPlayers.add(player);
			}
		}

		if (!networkHandlers.isEmpty())
		{
			if (add)
			{
				TISCMServerPacketHandler.getInstance().sendShapeAdd(networkHandlers, sender.groups);
			}
			else
			{
				TISCMServerPacketHandler.getInstance().sendShapeRemove(networkHandlers, sender.groups);
			}
		}
		if (!scarpetPlayers.isEmpty())
		{
			sendScarpetShapes(sender, scarpetPlayers, add);
		}
	}

	private static void sendScarpetShapes(Sender sender, List<ServerPlayer> players, boolean add)
	{
		ShapeSender scarpetSender = ShapeSender.create().players(players);
		if (sender.preciseOnly)
		{
			scarpetSender.preciseOnly();
		}
		for (ShapeGroup group : sender.groups)
		{
			if (add || group.key != null)
			{
				scarpetSender.shapes(ScarpetShapeConverter.convert(group));
			}
		}
		if (add)
		{
			scarpetSender.send();
		}
		else
		{
			scarpetSender.clear();
		}
	}

	public static class Sender
	{
		private final Set<ServerPlayer> players = Sets.newLinkedHashSet();
		private final List<ShapeGroup> groups = Lists.newArrayList();
		private boolean preciseOnly;

		private Sender()
		{
		}

		public Sender addPlayer(ServerPlayer player)
		{
			this.players.add(player);
			return this;
		}

		public Sender addPlayers(Iterable<ServerPlayer> players)
		{
			players.forEach(this.players::add);
			return this;
		}

		public Sender addGroup(ShapeGroup group)
		{
			this.groups.add(group);
			return this;
		}

		public Sender addGroups(Iterable<ShapeGroup> groups)
		{
			groups.forEach(this.groups::add);
			return this;
		}

		public Sender preciseOnly()
		{
			this.preciseOnly = true;
			return this;
		}

		public void send()
		{
			sendShapes(this, true);
		}

		public void erase()
		{
			sendShapes(this, false);
		}
	}
}
