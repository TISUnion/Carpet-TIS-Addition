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

package carpettisaddition.commands.playerattach;

import java.util.UUID;

public final class PlayerAttachmentClientUuidMapping
{
	private static final long UUID_MAGIC = 0x54495341;  // ASCII "TISA"

	private final UUID originalPlayerUuid;
	private final UUID fakePlayerUuid;
	private final UUID originalPlayerClientUuid;

	public PlayerAttachmentClientUuidMapping(UUID originalPlayerUuid, UUID fakePlayerUuid)
	{
		this.originalPlayerUuid = originalPlayerUuid;
		this.fakePlayerUuid = fakePlayerUuid;

		UUID clientUuid;
		do
		{
			UUID random = UUID.randomUUID();
			long mostSignificantBits = (UUID_MAGIC << 32) | (random.getMostSignificantBits() & 0xFFFFFFFFL);
			UUID candidate = new UUID(mostSignificantBits, random.getLeastSignificantBits());
			// Match the hash used for default skins and waypoint colors by changing only the low 32 bits.
			long hashDifference = Integer.toUnsignedLong(candidate.hashCode() ^ originalPlayerUuid.hashCode());
			clientUuid = new UUID(candidate.getMostSignificantBits(), candidate.getLeastSignificantBits() ^ hashDifference);
		}
		while (clientUuid.equals(originalPlayerUuid) || clientUuid.equals(fakePlayerUuid));
		this.originalPlayerClientUuid = clientUuid;
	}

	public UUID toClientUuid(UUID serverUuid)
	{
		if (serverUuid.equals(this.originalPlayerUuid))
		{
			return this.originalPlayerClientUuid;
		}
		return serverUuid.equals(this.fakePlayerUuid) ? this.originalPlayerUuid : serverUuid;
	}

	public UUID toServerUuid(UUID clientUuid)
	{
		if (clientUuid.equals(this.originalPlayerClientUuid))
		{
			return this.originalPlayerUuid;
		}
		return clientUuid.equals(this.originalPlayerUuid) ? this.fakePlayerUuid : clientUuid;
	}
}
