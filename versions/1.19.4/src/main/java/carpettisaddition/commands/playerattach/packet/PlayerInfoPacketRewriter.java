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

package carpettisaddition.commands.playerattach.packet;

import carpettisaddition.commands.playerattach.PlayerAttachmentSession;
import carpettisaddition.mixins.command.playerattach.connection.ClientboundPlayerInfoPacketAccessor;
import com.mojang.authlib.GameProfile;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.RemoteChatSession;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Entry;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * mc <  1.19.4: subproject 1.15.2 (main project)
 * mc >= 1.19.4: subproject 1.19.4                 <--------
 */
public final class PlayerInfoPacketRewriter extends PlayerAttachmentPacketRewriter<ClientboundPlayerInfoUpdatePacket>
{
	public PlayerInfoPacketRewriter()
	{
		super(ClientboundPlayerInfoUpdatePacket.class);
	}

	@Override
	protected ClientboundPlayerInfoUpdatePacket rewrite(ClientboundPlayerInfoUpdatePacket packet, PlayerAttachmentSession session)
	{
		ServerPlayer account = session.getOriginalPlayer();
		ServerPlayer controlled = session.getFakePlayer();
		List<Entry> entries = new ArrayList<>();
		boolean changed = false;
		for (Entry entry : packet.entries())
		{
			UUID id = session.getClientUuidMapping().toClientUuid(entry.profileId());
			if (id.equals(entry.profileId()))
			{
				entries.add(entry);
				continue;
			}
			changed = true;
			boolean local = id.equals(account.getUUID());
			GameProfile profile = new GameProfile(id, account.getGameProfile().getName());
			profile.getProperties().putAll(entry.profile().getProperties());
			RemoteChatSession chat = account.getChatSession();
			Component displayName = local && entry.displayName() == null ? controlled.getName() : entry.displayName();
			entries.add(new Entry(id, profile, entry.listed(), entry.latency(), entry.gameMode(), displayName, local && chat != null ? chat.asData() : null));

			// Vanilla announces a new session with a standalone INITIALIZE_CHAT update for the account.
			if (!local && packet.actions().contains(ClientboundPlayerInfoUpdatePacket.Action.INITIALIZE_CHAT) && !packet.actions().contains(ClientboundPlayerInfoUpdatePacket.Action.ADD_PLAYER))
			{
				entries.add(new Entry(account.getUUID(), account.getGameProfile(), true, controlled.latency, controlled.gameMode.getGameModeForPlayer(), controlled.getTabListDisplayName(), entry.chatSession()));
			}
		}
		if (!changed)
		{
			return packet;
		}
		ClientboundPlayerInfoUpdatePacket copy = new ClientboundPlayerInfoUpdatePacket(packet.actions(), List.of());
		((ClientboundPlayerInfoPacketAccessor)copy).setEntries$TISCM(entries);
		return copy;
	}
}
