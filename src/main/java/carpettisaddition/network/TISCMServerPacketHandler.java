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

package carpettisaddition.network;

import carpettisaddition.CarpetTISAdditionSettings;
import carpettisaddition.commands.possession.PossessionAccess;
import carpettisaddition.commands.speedtest.SpeedTestCommand;
import carpettisaddition.render.ShapeGroup;
import carpettisaddition.utils.EntityUtils;
import carpettisaddition.utils.NbtUtils;
import carpettisaddition.utils.NetworkUtils;
import com.google.common.collect.Iterables;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.Level;

import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;

//#if MC >= 1.18.2
//$$ import com.mojang.logging.LogUtils;
//$$ import org.slf4j.Logger;
//#else
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
//#endif

public class TISCMServerPacketHandler
{
	private static final Logger LOGGER =
			//#if MC >= 11802
			//$$ LogUtils.getLogger();
			//#else
			LogManager.getLogger();
			//#endif

	private static final TISCMServerPacketHandler INSTANCE = new TISCMServerPacketHandler();
	private static final int SHAPE_BATCH_TARGET_BYTES = 128 * 1024;  // the 2 MiB NBT read quota includes per-tag overhead

	private final Map<TISCMProtocol.C2S, Consumer<HandlerContext.C2S>> handlers = new EnumMap<>(TISCMProtocol.C2S.class);
	private final Map<TISCMProtocol.C2S, Consumer<HandlerContext.C2S>> asyncHandlers = new EnumMap<>(TISCMProtocol.C2S.class);
	private final Map<ServerGamePacketListenerImpl, Map<TISCMFeature, Integer>> clientSupportedFeaturesMap = Maps.newLinkedHashMap();
	private final Map<ServerGamePacketListenerImpl, Set<TISCMProtocol.S2C>> clientSupportedPacketsMap = Maps.newLinkedHashMap();

	private TISCMServerPacketHandler()
	{
		this.handlers.put(TISCMProtocol.C2S.HI, this::handleHi);
		this.handlers.put(TISCMProtocol.C2S.SUPPORTED_S2C_PACKETS, this::handleSupportPackets);

		this.asyncHandlers.put(TISCMProtocol.C2S.SPEED_TEST_UPLOAD_PAYLOAD, SpeedTestCommand.getInstance()::handleClientSpeedTestUploadPayload);
		this.asyncHandlers.put(TISCMProtocol.C2S.SPEED_TEST_PING, SpeedTestCommand.getInstance()::handleClientPing);

		Set<TISCMProtocol.C2S> missingIds = Sets.newHashSet();
		missingIds.addAll(TISCMProtocol.C2S.ID_MAP.values());
		missingIds.removeAll(this.handlers.keySet());
		missingIds.removeAll(this.asyncHandlers.keySet());
		if (!missingIds.isEmpty())
		{
			throw new RuntimeException("TISCMServerPacketDispatcher doesn't handle all C2S packets: " + missingIds);
		}
	}

	public static TISCMServerPacketHandler getInstance()
	{
		return INSTANCE;
	}

	/**
	 * Invoked on network thread
	 */
	public void dispatch(ServerGamePacketListenerImpl networkHandler, TISCMCustomPayload tiscmCustomPayload)
	{
		Optional<TISCMProtocol.C2S> packetId = TISCMProtocol.C2S.fromId(tiscmCustomPayload.getPacketId());
		TISCMProtocol.C2S type = packetId.orElse(null);
		if (!CarpetTISAdditionSettings.tiscmNetworkProtocol && type != TISCMProtocol.C2S.HI)
		{
			return;
		}
		// a possession switch cancels the test, so drop its in-flight messages at dispatch
		if ((type == TISCMProtocol.C2S.SPEED_TEST_UPLOAD_PAYLOAD || type == TISCMProtocol.C2S.SPEED_TEST_PING)
				&& PossessionAccess.isClientSwitchPending(networkHandler))
		{
			return;
		}
		HandlerContext.C2S ctx = new HandlerContext.C2S(networkHandler, tiscmCustomPayload.getNbt());

		packetId.map(this.asyncHandlers::get).ifPresent(handler -> handler.accept(ctx));
		ctx.runSynced(() -> packetId.map(this.handlers::get).ifPresent(handler -> handler.accept(ctx)));
	}

	public void onPlayerDisconnected(ServerGamePacketListenerImpl networkHandler)
	{
		this.clientSupportedPacketsMap.remove(networkHandler);
		this.clientSupportedFeaturesMap.remove(networkHandler);
	}

	public void onServerClosed()
	{
		this.clientSupportedPacketsMap.clear();
		this.clientSupportedFeaturesMap.clear();
	}

	public enum HandshakeState
	{
		NOT_STARTED,
		HI_RECEIVED,
		COMPLETE
	}

	public HandshakeState getHandshakeState(ServerGamePacketListenerImpl networkHandler)
	{
		if (!this.clientSupportedFeaturesMap.containsKey(networkHandler))
		{
			return HandshakeState.NOT_STARTED;
		}
		return this.clientSupportedPacketsMap.containsKey(networkHandler) ? HandshakeState.COMPLETE : HandshakeState.HI_RECEIVED;
	}

	public boolean doesClientSupport(ServerGamePacketListenerImpl networkHandler, TISCMProtocol.S2C packetId)
	{
		if (packetId.isHandshake)
		{
			return true;
		}
		Set<TISCMProtocol.S2C> packetIds = this.clientSupportedPacketsMap.get(networkHandler);
		return packetIds != null && packetIds.contains(packetId);
	}

	public int getClientFeatureOrDefault(ServerGamePacketListenerImpl networkHandler, TISCMFeature feature, int defaultValue)
	{
		Map<TISCMFeature, Integer> features = this.clientSupportedFeaturesMap.get(networkHandler);
		return features == null ? defaultValue : features.getOrDefault(feature, defaultValue);
	}

	public void sendPacket(ServerGamePacketListenerImpl networkHandler, TISCMProtocol.S2C packetId, Consumer<CompoundTag> payloadBuilder)
	{
		this.sendPacket(networkHandler, packetId, payloadBuilder, () -> {});
	}

	public void sendPacket(ServerGamePacketListenerImpl networkHandler, TISCMProtocol.S2C packetId, Consumer<CompoundTag> payloadBuilder, Runnable doneCallback)
	{
		if (this.doesClientSupport(networkHandler, packetId))
		{
			//#if MC >= 12002
			//$$ networkHandler.send(
			//#else
			networkHandler.send(
			//#endif
					packetId.packet(payloadBuilder),
					//#if MC >= 11900
					//$$ net.minecraft.network.PacketSendListener.thenRun(doneCallback::run)
					//#else
					f -> doneCallback.run()
					//#endif
			);
		}
	}

	public void broadcast(TISCMProtocol.S2C packetId, Consumer<CompoundTag> payloadBuilder)
	{
		this.clientSupportedPacketsMap.forEach((serverPlayNetworkHandler, supportedPackets) -> {
			this.sendPacket(serverPlayNetworkHandler, packetId, payloadBuilder);
		});
	}

	/*
	 * -------------------------
	 *       Packet Senders
	 * -------------------------
	 */

	public void sendShapeAdd(List<ServerGamePacketListenerImpl> recipients, Iterable<ShapeGroup> groups)
	{
		if (!recipients.isEmpty())
		{
			Level world = EntityUtils.getEntityWorld(recipients.get(0).player);
			this.sendShapePackets(recipients, TISCMProtocol.S2C.SHAPE_ADD, Iterables.transform(groups, group -> group.toNbt(world)));
		}
	}

	public void sendShapeRemove(List<ServerGamePacketListenerImpl> recipients, Iterable<ShapeGroup> groups)
	{
		if (!recipients.isEmpty())
		{
			Iterable<ShapeGroup> keyedGroups = Iterables.filter(groups, group -> group.key != null);
			this.sendShapePackets(recipients, TISCMProtocol.S2C.SHAPE_REMOVE, Iterables.transform(keyedGroups, ShapeGroup::toKeyNbt));
		}
	}

	private void sendShapePackets(List<ServerGamePacketListenerImpl> recipients, TISCMProtocol.S2C packetId, Iterable<CompoundTag> groups)
	{
		ListTag batch = new ListTag();
		int batchSize = 0;
		FriendlyByteBuf buf = NetworkUtils.newFriendlyByteBuf();
		try
		{
			for (CompoundTag group : groups)
			{
				buf.clear();
				buf.writeNbt(group);
				int size = buf.readableBytes();
				if (!batch.isEmpty() && batchSize + size > SHAPE_BATCH_TARGET_BYTES)
				{
					this.sendShapePacket(recipients, packetId, batch);
					batch = new ListTag();
					batchSize = 0;
				}
				batch.add(group);
				batchSize += size;
			}
		}
		finally
		{
			buf.release();
		}
		if (!batch.isEmpty())
		{
			this.sendShapePacket(recipients, packetId, batch);
		}
	}

	private void sendShapePacket(List<ServerGamePacketListenerImpl> recipients, TISCMProtocol.S2C packetId, ListTag groups)
	{
		for (ServerGamePacketListenerImpl recipient : recipients)
		{
			this.sendPacket(recipient, packetId, nbt -> nbt.put("groups", groups));
		}
	}

	/*
	 * -------------------------
	 *       Packet Handlers
	 * -------------------------
	 */

	public void handleHi(HandlerContext.C2S ctx)
	{
		this.clientSupportedPacketsMap.remove(ctx.networkHandler);
		CompoundTag featureNbt = NbtUtils.getNbtOrEmpty(ctx.payload, "supported_features");
		Map<TISCMFeature, Integer> features = Maps.newEnumMap(TISCMFeature.class);
		for (TISCMFeature feature : TISCMFeature.values())
		{
			if (featureNbt.get(feature.getId()) instanceof IntTag)
			{
				features.put(feature, NbtUtils.getIntOrZero(featureNbt, feature.getId()));
			}
		}
		this.clientSupportedFeaturesMap.put(ctx.networkHandler, features);
		String playerName = getHandshakePlayerName(ctx);
		LOGGER.debug("Player {} clientside supported TISCM features: {}", playerName, features);

		if (!CarpetTISAdditionSettings.tiscmNetworkProtocol)
		{
			return;
		}
		String platformName = NbtUtils.getStringOrEmpty(ctx.payload, "platform_name");
		String platformVersion = NbtUtils.getStringOrEmpty(ctx.payload, "platform_version");
		LOGGER.info("Player {} connected with TISCM protocol support ({} @ {})", playerName, platformName, platformVersion);

		ctx.send(TISCMProtocol.S2C.HELLO, nbt -> {
			nbt.putString("platform_name", TISCMProtocol.getPlatformName());
			nbt.putString("platform_version", TISCMProtocol.getPlatformVersion());
		});

		List<String> ids = Lists.newArrayList(TISCMProtocol.C2S.ID_MAP.keySet());
		ctx.send(TISCMProtocol.S2C.SUPPORTED_C2S_PACKETS, nbt -> {
			nbt.put("supported_c2s_packets", NbtUtils.stringList2Nbt(ids));
		});
	}

	public void handleSupportPackets(HandlerContext.C2S ctx)
	{
		List<String> ids = NbtUtils.nbt2StringList(NbtUtils.getNbtOrEmpty(ctx.payload, "supported_s2c_packets"));
		LOGGER.debug("Player {} clientside supported TISCM S2C packet ids: {}", getHandshakePlayerName(ctx), ids);
		Set<TISCMProtocol.S2C> packetIds = ids.stream().
				map(TISCMProtocol.S2C::fromId).
				filter(Optional::isPresent).
				map(Optional::get).
				collect(Collectors.toSet());
		this.clientSupportedPacketsMap.put(ctx.networkHandler, packetIds);
	}

	private static String getHandshakePlayerName(HandlerContext.C2S ctx)
	{
		return PossessionAccess.getAccountPlayer(ctx.networkHandler.player).getName().getString();
	}
}
