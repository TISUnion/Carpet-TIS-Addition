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
import carpettisaddition.mixins.command.playerattach.connection.ClientboundAddPlayerPacketAccessor;
import net.minecraft.network.protocol.game.ClientboundAddPlayerPacket;

import java.util.UUID;

public final class AddPlayerPacketRewriter extends PlayerAttachmentPacketRewriter<ClientboundAddPlayerPacket>
{
	public AddPlayerPacketRewriter()
	{
		super(ClientboundAddPlayerPacket.class);
	}

	@Override
	protected ClientboundAddPlayerPacket rewrite(ClientboundAddPlayerPacket packet, PlayerAttachmentSession session)
	{
		UUID uuid = ((ClientboundAddPlayerPacketAccessor)packet).getPlayerId$TISCM();
		if (!uuid.equals(session.getOriginalPlayer().getUUID()))
		{
			return packet;
		}

		ClientboundAddPlayerPacket copy = new ClientboundAddPlayerPacket(session.getOriginalPlayer());
		((ClientboundAddPlayerPacketAccessor)copy).setPlayerId$TISCM(session.getClientUuidMapping().toClientUuid(uuid));
		return copy;
	}
}
