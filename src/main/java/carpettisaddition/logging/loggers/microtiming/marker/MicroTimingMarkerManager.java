/*
 * This file is part of the Carpet TIS Addition project, licensed under the
 * GNU Lesser General Public License v3.0
 *
 * Copyright (C) 2023  Fallen_Breath and contributors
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

package carpettisaddition.logging.loggers.microtiming.marker;

import carpettisaddition.CarpetTISAdditionSettings;
import carpettisaddition.commands.possession.PossessionAccess;
import carpettisaddition.logging.loggers.microtiming.MicroTimingLoggerManager;
import carpettisaddition.logging.loggers.microtiming.utils.MicroTimingUtil;
import carpettisaddition.network.TISCMFeature;
import carpettisaddition.network.TISCMServerPacketHandler;
import carpettisaddition.render.ShapeGroup;
import carpettisaddition.render.server.ShapeServerManager;
import carpettisaddition.translations.TranslationContext;
import carpettisaddition.utils.EntityUtils;
import carpettisaddition.utils.Messenger;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.network.chat.BaseComponent;
import net.minecraft.world.item.DyeColor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

public class MicroTimingMarkerManager extends TranslationContext
{
	private static final MicroTimingMarkerManager INSTANCE = new MicroTimingMarkerManager();

	private final Map<StorageKey, MicroTimingMarker> markers = Maps.newHashMap();
	private final Map<ServerGamePacketListenerImpl, PendingSync> pendingSyncs = Maps.newHashMap();

	public MicroTimingMarkerManager()
	{
		super(MicroTimingLoggerManager.TRANSLATOR.getDerivedTranslator("marker"));
	}

	public static MicroTimingMarkerManager getInstance()
	{
		return INSTANCE;
	}

	public int clear()
	{
		this.cleanMarkersForAll(marker -> true);
		int size = this.markers.size();
		this.markers.clear();
		return size;
	}

	private static boolean checkServerSide(Player playerEntity)
	{
		Level playerWorld = EntityUtils.getEntityWorld(playerEntity);
		return playerEntity instanceof ServerPlayer && !playerWorld.isClientSide() && playerWorld instanceof ServerLevel;
	}

	private void removeMarker(MicroTimingMarker marker)
	{
		ShapeServerManager.remove(this.getMarkerPlayers(), marker.getShapeGroup());
		this.markers.remove(marker.getStorageKey());
	}

	private void addMarker(MicroTimingMarker marker)
	{
		StorageKey key = marker.getStorageKey();
		MicroTimingMarker existedMarker = this.markers.get(key);
		if (existedMarker != null)
		{
			this.removeMarker(existedMarker);
		}
		this.markers.put(key, marker);
		ShapeServerManager.add(this.getMarkerPlayers(), marker.getShapeGroup());
	}

	public void addMarker(Player playerEntity, BlockPos blockPos, DyeColor color, @Nullable BaseComponent name)
	{
		if (checkServerSide(playerEntity))
		{
			StorageKey key = new StorageKey(EntityUtils.getEntityWorld(playerEntity), blockPos);
			MicroTimingMarker existedMarker = this.markers.get(key);
			boolean removeExistedMarker = false;
			boolean createNewMarker = false;
			if (existedMarker != null)
			{
				// roll the marker type to the next one
				if (existedMarker.color == color)
				{
					ShapeGroup oldGroup = existedMarker.getShapeGroup();
					if (existedMarker.rollMarkerType())
					{
						List<ServerPlayer> players = this.getMarkerPlayers();
						ShapeServerManager.remove(players, oldGroup);
						ShapeServerManager.add(players, existedMarker.getShapeGroup());
						Messenger.reminder(playerEntity, tr("on_type_switch", existedMarker.getMarkerType().getFancyString()));
					}
					// no more marker type, remove it
					else
					{
						removeExistedMarker = true;
					}
				}
				// color is different, just remove it and create a new one
				else
				{
					removeExistedMarker = true;
					createNewMarker = true;
				}
			}
			// no existed marker, create a new one
			else
			{
				createNewMarker = true;
			}

			if (removeExistedMarker)
			{
				this.removeMarker(existedMarker);
				Messenger.reminder(playerEntity, tr("on_unmark", existedMarker.toFullText()));
			}
			if (createNewMarker)
			{
				MicroTimingMarker newMarker = new MicroTimingMarker((ServerLevel)EntityUtils.getEntityWorld(playerEntity), blockPos, color, name);
				this.addMarker(newMarker);
				Messenger.reminder(playerEntity, tr("on_mark", newMarker.toFullText()));
			}
		}
	}

	public Optional<DyeColor> getColor(Level world, BlockPos blockPos, MicroTimingMarkerType requiredMarkerType)
	{
		MicroTimingMarker marker = this.markers.get(new StorageKey(world, blockPos));
		if (marker == null)
		{
			return Optional.empty();
		}
		return Optional.ofNullable(marker.getMarkerType().ordinal() >= requiredMarkerType.ordinal() ? marker.color : null);
	}

	public Optional<String> getMarkerName(Level world, BlockPos blockPos)
	{
		return Optional.ofNullable(this.markers.get(new StorageKey(world, blockPos))).map(MicroTimingMarker::getMarkerNameString);
	}

	private List<ServerPlayer> getMarkerPlayers()
	{
		List<ServerPlayer> players = MicroTimingUtil.getSubscribedPlayers();
		players.removeIf(this::isSyncPending);
		return players;
	}

	private boolean isSyncPending(ServerPlayer player)
	{
		return this.pendingSyncs.containsKey(PossessionAccess.getRealGameListener(player.connection));
	}

	public void scheduleMarkerSync(ServerPlayer player)
	{
		this.pendingSyncs.put(PossessionAccess.getRealGameListener(player.connection), new PendingSync());
	}

	public void onPlayerDisconnected(ServerGamePacketListenerImpl networkHandler)
	{
		this.pendingSyncs.remove(networkHandler);
	}

	private void sendMarkersForPlayerInner(List<ServerPlayer> playerList, Predicate<MicroTimingMarker> markerPredicate, boolean display)
	{
		if (!playerList.isEmpty() && !this.markers.isEmpty())
		{
			ShapeServerManager.Sender sender = ShapeServerManager.createSender().addPlayers(playerList);
			this.markers.values().stream().filter(markerPredicate).forEach(marker -> sender.addGroup(marker.getShapeGroup()));
			if (display)
			{
				sender.send();
			}
			else
			{
				sender.erase();
			}
		}
	}

	public void sendAllMarkersForPlayer(ServerPlayer player)
	{
		if (!this.isSyncPending(player))
		{
			this.sendMarkersForPlayerInner(Collections.singletonList(player), marker -> true, true);
		}
	}

	public void cleanAllMarkersForPlayer(ServerPlayer player)
	{
		if (!this.isSyncPending(player))
		{
			this.sendMarkersForPlayerInner(Collections.singletonList(player), marker -> true, false);
		}
	}

	public void sendMarkersForAll(Predicate<MicroTimingMarker> markerPredicate)
	{
		this.sendMarkersForPlayerInner(this.getMarkerPlayers(), markerPredicate, true);
	}

	public void cleanMarkersForAll(Predicate<MicroTimingMarker> markerPredicate)
	{
		this.sendMarkersForPlayerInner(this.getMarkerPlayers(), markerPredicate, false);
	}

	public void tick()
	{
		if (CarpetTISAdditionSettings.microTiming)
		{
			this.sendMarkersForAll(marker -> marker.tickCounter % MicroTimingMarker.MARKER_SYNC_INTERVAL == 0);
			this.markers.values().forEach(marker -> marker.tickCounter++);
		}

		if (this.pendingSyncs.isEmpty())
		{
			return;
		}

		List<ServerGamePacketListenerImpl> toRemove = Lists.newArrayList();
		List<ServerPlayer> playersToSync = Lists.newArrayList();
		this.pendingSyncs.forEach((networkHandler, pendingSync) -> {
			ServerPlayer player = PossessionAccess.getAccountPlayer(networkHandler.player);
			if (!MicroTimingUtil.isPlayerSubscribed(player))
			{
				toRemove.add(networkHandler);
			}
			else if (pendingSync.tickAndCheckReadiness(networkHandler))
			{
				toRemove.add(networkHandler);
				playersToSync.add(player);
			}
		});
		toRemove.forEach(this.pendingSyncs::remove);
		playersToSync.forEach(this::sendAllMarkersForPlayer);
	}

	private static class PendingSync
	{
		private int remainingHiTicks = 2;
		private int remainingSupportedPacketsTicks = 100;

		private boolean tickAndCheckReadiness(ServerGamePacketListenerImpl networkHandler)
		{
			if (!CarpetTISAdditionSettings.tiscmNetworkProtocol)
			{
				return true;
			}
			TISCMServerPacketHandler handler = TISCMServerPacketHandler.getInstance();
			switch (handler.getHandshakeState(networkHandler))
			{
				case NOT_STARTED:
					return --this.remainingHiTicks <= 0;
				case HI_RECEIVED:
					return handler.getClientFeatureOrDefault(networkHandler, TISCMFeature.SHAPE_RENDERING, 0) < 1 || --this.remainingSupportedPacketsTicks <= 0;
				default:
					return true;
			}
		}
	}

	/**
	 * return false if there is not a marker there, true otherwise
	 */
	public boolean tweakMarkerMobility(Player playerEntity, BlockPos blockPos)
	{
		if (checkServerSide(playerEntity))
		{
			StorageKey key = new StorageKey(EntityUtils.getEntityWorld(playerEntity), blockPos);
			MicroTimingMarker marker = this.markers.get(key);
			if (marker != null)
			{
				boolean nextState = !marker.isMovable();
				marker.setMovable(nextState);
				Messenger.reminder(playerEntity, tr(nextState ? "on_mobility_true" : "on_mobility_false", marker.toShortText()));
				return true;
			}
		}
		return false;
	}

	public void moveMarker(Level world, BlockPos blockPos, Direction direction)
	{
		MicroTimingMarker marker = this.markers.get(new StorageKey(world, blockPos));
		if (marker != null && marker.isMovable())
		{
			this.removeMarker(marker);
			this.addMarker(marker.offsetCopy(direction));
		}
	}
}
