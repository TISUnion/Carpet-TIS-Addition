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
import carpettisaddition.mixins.command.playerattach.connection.ClientboundSetEntityDataPacketAccessor;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

//#if MC >= 1.17.1
//$$ import io.netty.buffer.Unpooled;
//$$ import net.minecraft.network.FriendlyByteBuf;
//#endif

/**
 * mc <  1.19.4: subproject 1.15.2 (main project)  <--------
 * mc >= 1.19.4: subproject 1.19.4
 */
public final class SetEntityDataPacketRewriter extends PlayerAttachmentPacketRewriter<ClientboundSetEntityDataPacket>
{
	public SetEntityDataPacketRewriter()
	{
		super(ClientboundSetEntityDataPacket.class);
	}

	@Override
	protected ClientboundSetEntityDataPacket rewrite(ClientboundSetEntityDataPacket packet, PlayerAttachmentSession session)
	{
		ClientboundSetEntityDataPacketAccessor source = (ClientboundSetEntityDataPacketAccessor)packet;
		List<SynchedEntityData.DataItem<?>> items = source.getPackedItems$TISCM();
		if (items == null)
		{
			return packet;
		}

		List<SynchedEntityData.DataItem<?>> copy = null;
		for (int i = 0; i < items.size(); i++)
		{
			SynchedEntityData.DataItem<?> item = items.get(i);
			if (item.getAccessor().getSerializer() != EntityDataSerializers.OPTIONAL_UUID)
			{
				continue;
			}

			@SuppressWarnings("unchecked")
			SynchedEntityData.DataItem<Optional<UUID>> uuidItem = (SynchedEntityData.DataItem<Optional<UUID>>)item;
			Optional<UUID> value = uuidItem.getValue();
			Optional<UUID> mapped = value.map(session.getClientUuidMapping()::toClientUuid);
			if (!value.equals(mapped))
			{
				if (copy == null)
				{
					copy = new ArrayList<>(items);
				}
				copy.set(i, new SynchedEntityData.DataItem<>(uuidItem.getAccessor(), mapped));
			}
		}
		if (copy == null)
		{
			return packet;
		}

		return createPacket(source.getId$TISCM(), copy);
	}

	public static ClientboundSetEntityDataPacket createPacket(int id, List<SynchedEntityData.DataItem<?>> items)
	{
		//#if MC >= 1.17.1
		//$$ // The entity-data constructor consumes dirty flags needed by other observers.
		//$$ FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
		//$$ try
		//$$ {
		//$$ 	buffer.writeVarInt(id);
		//$$ 	SynchedEntityData.pack(items, buffer);
		//$$ 	return new ClientboundSetEntityDataPacket(buffer);
		//$$ }
		//$$ finally
		//$$ {
		//$$ 	buffer.release();
		//$$ }
		//#else
		ClientboundSetEntityDataPacket result = new ClientboundSetEntityDataPacket();
		ClientboundSetEntityDataPacketAccessor destination = (ClientboundSetEntityDataPacketAccessor)result;
		destination.setId$TISCM(id);
		destination.setPackedItems$TISCM(items);
		return result;
		//#endif
	}
}
