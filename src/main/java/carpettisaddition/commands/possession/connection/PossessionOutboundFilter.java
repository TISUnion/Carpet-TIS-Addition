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

import carpettisaddition.commands.possession.PossessionManager;
import carpettisaddition.commands.possession.PossessionSession;
import carpettisaddition.commands.possession.interfaces.ServerGamePacketListenerImplWithPossession;
import carpettisaddition.commands.possession.packet.PossessionPacketRewriter;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import net.minecraft.network.protocol.game.ClientboundTabListPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

//#if MC >= 26.1
//$$ import net.minecraft.network.protocol.game.ClientboundLowDiskSpaceWarningPacket;
//#endif

//#if MC >= 1.20.5
//$$ import net.minecraft.network.protocol.game.ClientboundDebugSamplePacket;
//#endif

//#if MC >= 1.19.3
//$$ import net.minecraft.network.protocol.game.ClientboundDisguisedChatPacket;
//$$ import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
//#else
import net.minecraft.network.protocol.game.ClientboundChatPacket;
//#endif

//#if MC >= 1.20.2
//$$ import net.minecraft.network.protocol.common.ClientboundKeepAlivePacket;
//$$ import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
//$$ import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
//#endif

public final class PossessionOutboundFilter
{
	private PossessionOutboundFilter()
	{
	}

	enum DetachedDelivery
	{
		DISCARD, FORWARD_TO_ACCOUNT, SEND_THROUGH_GAME_LISTENER
	}

	public enum ConfigurationDelivery
	{
		DISCARD, SEND, DEFER_ACCOUNT, DEFER_PLAYER_LIST
	}

	/** Delivery at the detached connection, at the controlled player, and during reconfiguration. */
	public enum Route
	{
		DEFAULT(DetachedDelivery.DISCARD, false, ConfigurationDelivery.DISCARD),
		ACCOUNT_NOTIFICATION(DetachedDelivery.FORWARD_TO_ACCOUNT, true, ConfigurationDelivery.DEFER_ACCOUNT),
		COMMAND_TREE(DetachedDelivery.FORWARD_TO_ACCOUNT, true, ConfigurationDelivery.DISCARD),
		LIVE_SAMPLE(DetachedDelivery.SEND_THROUGH_GAME_LISTENER, false, ConfigurationDelivery.DISCARD),
		PLAYER_LIST(DetachedDelivery.DISCARD, false, ConfigurationDelivery.DEFER_PLAYER_LIST),
		KEEP_ALIVE(DetachedDelivery.DISCARD, false, ConfigurationDelivery.SEND);

		final DetachedDelivery detachedDelivery;
		private final boolean suppressForControlledPlayer;
		public final ConfigurationDelivery configurationDelivery;

		Route(DetachedDelivery detachedDelivery, boolean suppressForControlledPlayer, ConfigurationDelivery configurationDelivery)
		{
			this.detachedDelivery = detachedDelivery;
			this.suppressForControlledPlayer = suppressForControlledPlayer;
			this.configurationDelivery = configurationDelivery;
		}

		public boolean shouldSuppress(ServerGamePacketListenerImpl gameListener, Packet<?> packet)
		{
			if (!this.suppressForControlledPlayer || PossessionManager.getInstance().findSessionByGameListener(gameListener) == null)
			{
				return false;
			}
			//#if MC >= 1.19.3
			//$$ // No Chat Reports resends the account's player chat as non-overlay system chat on this listener.
			//$$ return !(packet instanceof ClientboundSystemChatPacket && DetachedPlayerNetworkHandler.isSendingAccountPlayerChat(gameListener));
			//#else
			return true;
			//#endif
		}
	}

	public static Route getRoute(Packet<?> packet)
	{
		if (packet instanceof ClientboundCommandsPacket)
		{
			return Route.COMMAND_TREE;
		}
		if (packet instanceof ClientboundTabListPacket
				//#if MC >= 26.1
				//$$ || packet instanceof ClientboundLowDiskSpaceWarningPacket
				//#endif
				//#if MC >= 1.19.3
				//$$ || packet instanceof ClientboundDisguisedChatPacket || packet instanceof ClientboundSystemChatPacket && !((ClientboundSystemChatPacket)packet).overlay()
				//#else
				|| packet instanceof ClientboundChatPacket && ((ClientboundChatPacket)packet).getType() != ChatType.GAME_INFO
				//#endif
		)
		{
			return Route.ACCOUNT_NOTIFICATION;
		}
		//#if MC >= 1.20.5
		//$$ if (packet instanceof ClientboundDebugSamplePacket)
		//$$ {
		//$$ 	return Route.LIVE_SAMPLE;
		//$$ }
		//#endif
		//#if MC >= 1.20.2
		//$$ if (packet instanceof ClientboundPlayerInfoUpdatePacket || packet instanceof ClientboundPlayerInfoRemovePacket)
		//$$ {
		//$$ 	return Route.PLAYER_LIST;
		//$$ }
		//$$ if (packet instanceof ClientboundKeepAlivePacket)
		//$$ {
		//$$ 	return Route.KEEP_ALIVE;
		//$$ }
		//#endif
		// An unknown custom payload follows its sending connection. Protocol-specific sends can
		// also select the recipient upstream, while the mod still knows the submessage and player.
		return Route.DEFAULT;
	}

	public static Packet<?> rewriteForClient(ServerGamePacketListenerImpl gameListener, Packet<?> packet)
	{
		//#if MC >= 1.20.2
		//$$ if (((ServerGamePacketListenerImplWithPossession)gameListener).getPossessionState$TISCM().getReconfiguration() != null)
		//$$ {
		//$$ 	return packet;
		//$$ }
		//#endif
		PossessionSession session = PossessionManager.getInstance().findSessionByGameListener(gameListener);
		return session == null ? packet : PossessionPacketRewriter.rewriteForClient(packet, session);
	}
}
