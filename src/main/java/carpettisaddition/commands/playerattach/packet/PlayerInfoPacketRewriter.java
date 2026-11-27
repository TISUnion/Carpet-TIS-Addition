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
import net.minecraft.network.protocol.game.ClientboundPlayerInfoPacket;

import java.util.UUID;

/**
 * mc <  1.19.4: subproject 1.15.2 (main project)  <--------
 * mc >= 1.19.4: subproject 1.19.4
 */
public final class PlayerInfoPacketRewriter extends PlayerAttachmentPacketRewriter<ClientboundPlayerInfoPacket>
{
	public PlayerInfoPacketRewriter()
	{
		super(ClientboundPlayerInfoPacket.class);
	}

	@Override
	protected ClientboundPlayerInfoPacket rewrite(ClientboundPlayerInfoPacket packet, PlayerAttachmentSession session)
	{
		ClientboundPlayerInfoPacketAccessor source = (ClientboundPlayerInfoPacketAccessor)packet;
		//#if MC >= 1.17.1
		//$$ ClientboundPlayerInfoPacket copy = new ClientboundPlayerInfoPacket(source.getAction$TISCM());
		//#else
		ClientboundPlayerInfoPacket copy = new ClientboundPlayerInfoPacket();
		//#endif
		ClientboundPlayerInfoPacketAccessor destination = (ClientboundPlayerInfoPacketAccessor)copy;
		//#if MC < 1.17.1
		destination.setAction$TISCM(source.getAction$TISCM());
		//#endif

		for (ClientboundPlayerInfoPacket.PlayerUpdate entry : source.getEntries$TISCM())
		{
			GameProfile profile = entry.getProfile();
			UUID clientUuid = session.getClientUuidMapping().toClientUuid(profile.getId());
			if (!clientUuid.equals(profile.getId()))
			{
				GameProfile mappedProfile = new GameProfile(clientUuid, profile.getName());
				mappedProfile.getProperties().putAll(profile.getProperties());
				profile = mappedProfile;
			}

			//#if MC >= 1.17.1
			//$$ destination.getEntries$TISCM().add(new ClientboundPlayerInfoPacket.PlayerUpdate(profile, entry.getLatency(), entry.getGameMode(), entry.getDisplayName()));
			//#else
			destination.getEntries$TISCM().add(copy.new PlayerUpdate(profile, entry.getLatency(), entry.getGameMode(), entry.getDisplayName()));
			//#endif
		}
		return copy;
	}
}
