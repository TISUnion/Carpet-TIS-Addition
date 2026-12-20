package carpettisaddition.render.server;

import carpettisaddition.CarpetTISAdditionSettings;
import carpettisaddition.commands.possession.PossessionAccess;
import carpettisaddition.helpers.carpet.shape.ShapeSender;
import carpettisaddition.network.TISCMFeature;
import carpettisaddition.network.TISCMProtocol;
import carpettisaddition.network.TISCMServerPacketHandler;
import carpettisaddition.render.ShapeGroup;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

import java.util.Collections;
import java.util.List;
import java.util.Set;

public class ShapeServerManager
{
	public static Sender createSender(Iterable<ServerPlayer> players)
	{
		return new Sender(players);
	}

	public static void add(Iterable<ServerPlayer> players, ShapeGroup group)
	{
		createSender(players).add(group);
	}

	public static void add(Iterable<ServerPlayer> players, Iterable<ShapeGroup> groups)
	{
		createSender(players).add(groups);
	}

	public static void remove(Iterable<ServerPlayer> players, ShapeGroup group)
	{
		createSender(players).remove(group);
	}

	public static void remove(Iterable<ServerPlayer> players, Iterable<ShapeGroup> groups)
	{
		createSender(players).remove(groups);
	}

	private static boolean canUseTISCMShapes(ServerGamePacketListenerImpl networkHandler)
	{
		TISCMServerPacketHandler handler = TISCMServerPacketHandler.getInstance();
		return CarpetTISAdditionSettings.tiscmNetworkProtocol &&
				handler.doesClientSupport(networkHandler, TISCMProtocol.S2C.SHAPE_ADD) &&
				handler.doesClientSupport(networkHandler, TISCMProtocol.S2C.SHAPE_REMOVE) &&
				handler.getClientFeatureOrDefault(networkHandler, TISCMFeature.SHAPE_RENDERING, 0) >= 1;
	}

	public static class Sender
	{
		private final Set<ServerPlayer> players;
		private boolean preciseOnly;

		private Sender(Iterable<ServerPlayer> players)
		{
			this.players = Sets.newLinkedHashSet(players);
		}

		public Sender preciseOnly()
		{
			this.preciseOnly = true;
			return this;
		}

		public void add(ShapeGroup group)
		{
			this.add(Collections.singletonList(group));
		}

		public void add(Iterable<ShapeGroup> groups)
		{
			this.sendShapes(groups, true);
		}

		public void remove(ShapeGroup group)
		{
			this.remove(Collections.singletonList(group));
		}

		public void remove(Iterable<ShapeGroup> groups)
		{
			this.sendShapes(groups, false);
		}

		private void sendShapes(Iterable<ShapeGroup> groups, boolean add)
		{
			List<ServerGamePacketListenerImpl> networkHandlers = Lists.newArrayList();
			List<ServerPlayer> scarpetPlayers = Lists.newArrayList();
			for (ServerPlayer player : this.players)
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
				else if (ShapeSender.isCarpetPlayer(player))
				{
					scarpetPlayers.add(player);
				}
			}

			if (!networkHandlers.isEmpty())
			{
				if (!scarpetPlayers.isEmpty())
				{
					groups = ImmutableList.copyOf(groups);
				}
				if (add)
				{
					TISCMServerPacketHandler.getInstance().sendShapeAdd(networkHandlers, groups);
				}
				else
				{
					TISCMServerPacketHandler.getInstance().sendShapeRemove(networkHandlers, groups);
				}
			}
			if (!scarpetPlayers.isEmpty())
			{
				this.sendScarpetShapes(scarpetPlayers, groups, add);
			}
		}

		private void sendScarpetShapes(List<ServerPlayer> scarpetPlayers, Iterable<ShapeGroup> groups, boolean add)
		{
			ShapeSender sender = ShapeSender.create().players(scarpetPlayers);
			if (this.preciseOnly)
			{
				sender.preciseOnly();
			}
			for (ShapeGroup group : groups)
			{
				if (add || group.key != null)
				{
					sender.shapes(ScarpetShapeConverter.convert(group));
				}
			}
			if (add)
			{
				sender.send();
			}
			else
			{
				sender.clear();
			}
		}
	}
}
