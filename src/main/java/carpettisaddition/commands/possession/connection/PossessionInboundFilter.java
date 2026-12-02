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

package carpettisaddition.commands.possession.connection;

import carpettisaddition.commands.possession.interfaces.ServerGamePacketListenerImplWithPossession;
import net.minecraft.network.PacketListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundChangeDifficultyPacket;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.network.protocol.game.ServerboundCommandSuggestionPacket;
import net.minecraft.network.protocol.game.ServerboundLockDifficultyPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

//#if MC >= 26.1
//$$ import net.minecraft.network.protocol.game.ServerboundSetGameRulePacket;
//#endif

//#if MC >= 1.21.9
//$$ import net.minecraft.network.protocol.game.ServerboundDebugSubscriptionRequestPacket;
//#elseif MC >= 1.20.5
//$$ import net.minecraft.network.protocol.game.ServerboundDebugSampleSubscriptionPacket;
//#endif

//#if MC >= 1.21.6
//$$ import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
//#endif

//#if MC >= 1.21.4
//$$ import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
//#endif

//#if MC >= 1.20.5
//$$ import net.minecraft.network.protocol.cookie.ServerboundCookieResponsePacket;
//$$ import net.minecraft.network.protocol.game.ServerboundChatCommandSignedPacket;
//$$ import net.minecraft.network.protocol.ping.ServerboundPingRequestPacket;
//#elseif MC >= 1.20.2
//$$ import net.minecraft.network.protocol.status.ServerboundPingRequestPacket;
//#endif

//#if MC >= 1.20.2
//$$ import net.minecraft.network.protocol.common.ServerboundClientInformationPacket;
//$$ import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
//$$ import net.minecraft.network.protocol.common.ServerboundKeepAlivePacket;
//$$ import net.minecraft.network.protocol.common.ServerboundPongPacket;
//$$ import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
//$$ import net.minecraft.network.protocol.game.ServerboundChunkBatchReceivedPacket;
//$$ import net.minecraft.network.protocol.game.ServerboundConfigurationAcknowledgedPacket;
//#else
import carpettisaddition.mixins.network.CustomPayloadC2SPacketAccessor;
import net.minecraft.network.protocol.game.ServerboundClientInformationPacket;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ServerboundKeepAlivePacket;
import net.minecraft.network.protocol.game.ServerboundResourcePackPacket;
//#endif

//#if MC >= 1.19.1
//$$ import net.minecraft.network.protocol.game.ServerboundChatAckPacket;
//$$ import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;
//$$ import net.minecraft.network.protocol.game.ServerboundChatSessionUpdatePacket;
//#endif

//#if MC >= 1.17 && MC < 1.20.2
//$$ import net.minecraft.network.protocol.game.ServerboundPongPacket;
//#endif

public final class PossessionInboundFilter
{
	private PossessionInboundFilter()
	{
	}

	public static boolean allowPacketHandling(Packet<?> packet, PacketListener listener)
	{
		if (!(listener instanceof ServerGamePacketListenerImpl))
		{
			return true;
		}

		PossessionConnectionState state = ((ServerGamePacketListenerImplWithPossession)listener).getPossessionState$TISCM();
		if (!state.isClientSwitchPending())
		{
			return true;
		}

		//#if MC >= 1.21.4
		//$$ if (packet instanceof ServerboundPlayerLoadedPacket)
		//$$ {
		//$$ 	// A load notification belongs to the new world only after configuration finishes.
		//$$ 	return state.getReconfiguration() == null;
		//$$ }
		//#endif

		if (packet instanceof ServerboundClientCommandPacket)
		{
			ServerboundClientCommandPacket.Action action = ((ServerboundClientCommandPacket)packet).getAction();
			return action == ServerboundClientCommandPacket.Action.REQUEST_STATS
					//#if MC >= 26.1
					//$$ || action == ServerboundClientCommandPacket.Action.REQUEST_GAMERULE_VALUES
					//#endif
					;
		}

		if (packet instanceof ServerboundCustomPayloadPacket)
		{
			//#if MC >= 1.20.2
			//$$ if (state.getReconfiguration() != null)
			//$$ {
			//$$ 	return false;
			//$$ }
			//#endif
			//#if MC >= 1.20.5
			//$$ ResourceLocation channel = ((ServerboundCustomPayloadPacket)packet).payload().type().id();
			//#elseif MC >= 1.20.2
			//$$ ResourceLocation channel = ((ServerboundCustomPayloadPacket)packet).payload().id();
			//#else
			CustomPayloadC2SPacketAccessor payload = (CustomPayloadC2SPacketAccessor)packet;
			ResourceLocation channel = payload.getChannel$TISCM();
			//#endif
			boolean allowed = PossessionInboundFilter.allowCustomPayloadDuringSwitch(channel);
			//#if MC < 1.20.2
			if (!allowed)
			{
				// The skipped packet.handle normally releases its decoded buffer.
				payload.getData$TISCM().release();
			}
			//#endif
			return allowed;
		}

		if (
				// Connection and client state
				packet instanceof ServerboundAcceptTeleportationPacket
				|| packet instanceof ServerboundClientInformationPacket
				|| packet instanceof ServerboundKeepAlivePacket
				|| packet instanceof ServerboundResourcePackPacket
				//#if MC >= 1.17
				//$$ || packet instanceof ServerboundPongPacket
				//#endif
				//#if MC >= 1.20.2
				//$$ || packet instanceof ServerboundChunkBatchReceivedPacket
				//$$ || packet instanceof ServerboundConfigurationAcknowledgedPacket
				//$$ || packet instanceof ServerboundPingRequestPacket
				//#endif
				//#if MC >= 1.20.5
				//$$ || packet instanceof ServerboundCookieResponsePacket
				//#endif
				// Chat and commands
				|| packet instanceof ServerboundChatPacket
				|| packet instanceof ServerboundCommandSuggestionPacket
				//#if MC >= 1.19.1
				//$$ || packet instanceof ServerboundChatAckPacket
				//$$ || packet instanceof ServerboundChatCommandPacket
				//$$ || packet instanceof ServerboundChatSessionUpdatePacket
				//#endif
				//#if MC >= 1.20.5
				//$$ || packet instanceof ServerboundChatCommandSignedPacket
				//#endif
				// Server settings, hooks and debug subscriptions
				|| packet instanceof ServerboundChangeDifficultyPacket
				|| packet instanceof ServerboundLockDifficultyPacket
				//#if MC >= 1.21.9
				//$$ || packet instanceof ServerboundDebugSubscriptionRequestPacket
				//#elseif MC >= 1.20.5
				//$$ || packet instanceof ServerboundDebugSampleSubscriptionPacket
				//#endif
				//#if MC >= 1.21.6
				//$$ || packet instanceof ServerboundCustomClickActionPacket
				//#endif
				//#if MC >= 26.1
				//$$ || packet instanceof ServerboundSetGameRulePacket
				//#endif
		)
		{
			return true;
		}

		// A mod can register its own packet or subclass a vanilla packet that still acts on the body.
		for (Class<?> type = packet.getClass(); type != null; type = type.getSuperclass())
		{
			if (type.getName().startsWith("net.minecraft."))
			{
				return false;
			}
		}

		//#if MC >= 1.20.5
		//$$ return !packet.type().id().getNamespace().equals("minecraft");
		//#else
		return true;
		//#endif
	}

	private static boolean allowCustomPayloadDuringSwitch(ResourceLocation channel)
	{
		switch (channel.toString())
		{
			case "mousewheelie:reorder_inventory_c2s":
			case "mousewheelie:reorder_inventory":
			case "mousewheelie:pick_from_inventory":
			case "jade:request_tile":
			case "jade:request_block":
			case "jade:request_entity":
				return false;
			default:
				return true;
		}
	}
}
