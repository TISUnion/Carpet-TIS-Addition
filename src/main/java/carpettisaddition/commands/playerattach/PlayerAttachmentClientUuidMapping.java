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

/** Maps player UUIDs between the server and the controlling client for one attachment. */
public final class PlayerAttachmentClientUuidMapping
{
	private final UUID originalPlayerUuid;
	private final UUID fakePlayerUuid;
	private final UUID originalPlayerClientUuid = UUID.randomUUID();

	PlayerAttachmentClientUuidMapping(UUID originalPlayerUuid, UUID fakePlayerUuid)
	{
		this.originalPlayerUuid = originalPlayerUuid;
		this.fakePlayerUuid = fakePlayerUuid;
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
