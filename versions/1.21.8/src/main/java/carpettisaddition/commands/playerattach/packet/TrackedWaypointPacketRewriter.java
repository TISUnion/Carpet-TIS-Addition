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
import carpettisaddition.mixins.command.playerattach.connection.TrackedWaypointAccessor;
import com.mojang.datafixers.util.Either;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.network.protocol.game.ClientboundTrackedWaypointPacket;
import net.minecraft.world.waypoints.TrackedWaypoint;

import java.util.UUID;

public final class TrackedWaypointPacketRewriter extends PlayerAttachmentPacketRewriter<ClientboundTrackedWaypointPacket>
{
	public TrackedWaypointPacketRewriter()
	{
		super(ClientboundTrackedWaypointPacket.class);
	}

	@Override
	protected ClientboundTrackedWaypointPacket rewrite(ClientboundTrackedWaypointPacket packet, PlayerAttachmentSession session)
	{
		TrackedWaypoint waypoint = packet.waypoint();
		UUID id = waypoint.id().left().orElse(null);
		if (id == null)
		{
			return packet;
		}
		UUID clientId = session.getClientUuidMapping().toClientUuid(id);
		if (clientId.equals(id))
		{
			return packet;
		}

		// Preserve the transmitted position, chunk or azimuth and the original icon.
		ByteBuf buffer = Unpooled.buffer();
		try
		{
			TrackedWaypoint.STREAM_CODEC.encode(buffer, waypoint);
			TrackedWaypoint copy = TrackedWaypoint.STREAM_CODEC.decode(buffer);
			((TrackedWaypointAccessor)copy).setIdentifier$TISCM(Either.left(clientId));
			return new ClientboundTrackedWaypointPacket(packet.operation(), copy);
		}
		finally
		{
			buffer.release();
		}
	}
}
