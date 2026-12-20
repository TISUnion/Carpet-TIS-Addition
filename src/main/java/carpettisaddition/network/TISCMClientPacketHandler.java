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

import carpettisaddition.commands.speedtest.SpeedTestCommand;
import carpettisaddition.helpers.rule.syncServerMsptMetricsData.ServerMsptMetricsDataSyncer;
import carpettisaddition.render.ShapeGroup;
import carpettisaddition.render.client.ShapeClientManager;
import carpettisaddition.utils.NbtUtils;
import carpettisaddition.utils.compat.DimensionWrapper;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import java.util.*;
import java.util.function.Consumer;

//#if MC >= 1.18.2
//$$ import com.mojang.logging.LogUtils;
//$$ import org.slf4j.Logger;
//#else
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
//#endif

public class TISCMClientPacketHandler
{
	private static final Logger LOGGER =
			//#if MC >= 11802
			//$$ LogUtils.getLogger();
			//#else
			LogManager.getLogger();
			//#endif

	private static final TISCMClientPacketHandler INSTANCE = new TISCMClientPacketHandler();

	private final Map<TISCMProtocol.S2C, Consumer<HandlerContext.S2C>> handlers = new EnumMap<>(TISCMProtocol.S2C.class);
	private final Map<TISCMProtocol.S2C, Consumer<HandlerContext.S2C>> asyncHandlers = new EnumMap<>(TISCMProtocol.S2C.class);
	private final Set<TISCMProtocol.C2S> serverSupportedPackets = Sets.newHashSet();

	private TISCMClientPacketHandler()
	{
		this.handlers.put(TISCMProtocol.S2C.HELLO, this::handleHello);
		this.handlers.put(TISCMProtocol.S2C.SUPPORTED_C2S_PACKETS, this::handleSupportPackets);

		this.handlers.put(TISCMProtocol.S2C.MSPT_METRICS_SAMPLE, this::handleMsptMetricsSample);

		this.handlers.put(TISCMProtocol.S2C.SHAPE_ADD, this::handleShapeAdd);
		this.handlers.put(TISCMProtocol.S2C.SHAPE_REMOVE, this::handleShapeRemove);

		this.asyncHandlers.put(TISCMProtocol.S2C.SPEED_TEST_DOWNLOAD_PAYLOAD, TISCMNetworkUtils::blackHole);
		this.handlers.put(TISCMProtocol.S2C.SPEED_TEST_UPLOAD_REQUEST, SpeedTestCommand.getInstance()::handleServerUploadRequest);
		this.asyncHandlers.put(TISCMProtocol.S2C.SPEED_TEST_PING, SpeedTestCommand.getInstance()::handleServerPing);
		this.handlers.put(TISCMProtocol.S2C.SPEED_TEST_ABORT, SpeedTestCommand.getInstance()::handleServerTestAbort);

		Set<TISCMProtocol.S2C> missingIds = Sets.newHashSet();
		missingIds.addAll(TISCMProtocol.S2C.ID_MAP.values());
		missingIds.removeAll(this.handlers.keySet());
		missingIds.removeAll(this.asyncHandlers.keySet());
		if (!missingIds.isEmpty())
		{
			throw new RuntimeException("TISCMClientPacketHandler doesn't handle all S2C packets: " + missingIds);
		}
	}

	public static TISCMClientPacketHandler getInstance()
	{
		return INSTANCE;
	}

	/**
	 * Invoked on network thread
	 */
	public void dispatch(ClientPacketListener networkHandler, TISCMCustomPayload tiscmCustomPayload)
	{
		HandlerContext.S2C ctx = new HandlerContext.S2C(networkHandler, tiscmCustomPayload.getNbt());
		Optional<TISCMProtocol.S2C> packetId = TISCMProtocol.S2C.fromId(tiscmCustomPayload.getPacketId());

		packetId.map(this.asyncHandlers::get).ifPresent(handler -> handler.accept(ctx));
		ctx.runSynced(() -> packetId.map(this.handlers::get).ifPresent(handler -> handler.accept(ctx)));
	}

	public boolean isProtocolEnabled()
	{
		return !this.serverSupportedPackets.isEmpty();
	}

	public boolean doesServerSupport(TISCMProtocol.C2S packetId)
	{
		return packetId.isHandshake || this.serverSupportedPackets.contains(packetId);
	}

	public boolean sendPacket(TISCMProtocol.C2S packetId, Consumer<CompoundTag> payloadBuilder)
	{
		return this.sendPacket(packetId, payloadBuilder, () -> {});
	}

	public boolean sendPacket(TISCMProtocol.C2S packetId, Consumer<CompoundTag> payloadBuilder, Runnable doneCallback)
	{
		if (FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER)
		{
			throw new RuntimeException("Trying to send TISCM C2S packet on a dedicated server");
		}
		if (this.doesServerSupport(packetId))
		{
			ClientPacketListener networkHandler = Minecraft.getInstance().getConnection();
			if (networkHandler != null)
			{
				networkHandler.getConnection().send(
						packetId.packet(payloadBuilder),
						//#if MC >= 11900
						//$$ net.minecraft.network.PacketSendListener.thenRun(doneCallback::run)
						//#else
						f -> doneCallback.run()
						//#endif
				);
				return true;
			}
		}
		return false;
	}

	/*
	 * -------------------------
	 *       Packet Senders
	 * -------------------------
	 */

	public void onConnectedToNewServer()
	{
		this.serverSupportedPackets.clear();
		this.sendPacket(TISCMProtocol.C2S.HI, nbt -> {
			nbt.putString("platform_name", TISCMProtocol.getPlatformName());
			nbt.putString("platform_version", TISCMProtocol.getPlatformVersion());

			CompoundTag features = new CompoundTag();
			//#if MC >= 1.15
			features.putInt(TISCMFeature.PRECISE_SCARPET_SHAPES.getId(), 1);
			//#endif
			if (ShapeClientManager.getInstance().canRender())
			{
				features.putInt(TISCMFeature.SHAPE_RENDERING.getId(), 1);
			}
			nbt.put("supported_features", features);
		});
	}

	/*
	 * -------------------------
	 *       Packet Handlers
	 * -------------------------
	 */

	/*
	 * Handshake process:
	 * 1. client --hi,client_features--> server
	 * 2. client <-hello,packet_ids-- server
	 * 3. client --packet_ids-> server
	 */

	public void handleHello(HandlerContext.S2C ctx)
	{
		String platformName = NbtUtils.getStringOrEmpty(ctx.payload, "platform_name");
		String platformVersion = NbtUtils.getStringOrEmpty(ctx.payload, "platform_version");
		LOGGER.info("Serverside TISCM protocol supported with platform {} @ {}", platformName, platformVersion);

		List<String> ids = Lists.newArrayList(TISCMProtocol.S2C.ID_MAP.keySet());
		ctx.send(TISCMProtocol.C2S.SUPPORTED_S2C_PACKETS, nbt -> {
			nbt.put("supported_s2c_packets", NbtUtils.stringList2Nbt(ids));
		});
	}

	public void handleSupportPackets(HandlerContext.S2C ctx)
	{
		List<String> ids = NbtUtils.nbt2StringList(NbtUtils.getNbtOrEmpty(ctx.payload, "supported_c2s_packets"));
		LOGGER.debug("Serverside supported TISCM C2S packet ids: {}", ids);
		for (String id : ids)
		{
			TISCMProtocol.C2S.fromId(id).ifPresent(this.serverSupportedPackets::add);
		}
	}

	public void handleMsptMetricsSample(HandlerContext.S2C ctx)
	{
		ServerMsptMetricsDataSyncer.getInstance().receiveMetricData(ctx.payload);
	}

	public void handleShapeAdd(HandlerContext.S2C ctx)
	{
		ShapeClientManager manager = ShapeClientManager.getInstance();
		for (Tag tag : NbtUtils.getList(ctx.payload, "groups"))
		{
			manager.add(ShapeGroup.fromNbt((CompoundTag)tag, ctx.client.level));
		}
	}

	public void handleShapeRemove(HandlerContext.S2C ctx)
	{
		ShapeClientManager manager = ShapeClientManager.getInstance();
		for (Tag tag : NbtUtils.getList(ctx.payload, "groups"))
		{
			CompoundTag nbt = (CompoundTag)tag;
			DimensionWrapper dimension = DimensionWrapper.fromIdentifier(NbtUtils.getStringOrEmpty(nbt, "dim"));
			manager.remove(dimension, NbtUtils.getStringOrEmpty(nbt, "key"));
		}
	}
}
