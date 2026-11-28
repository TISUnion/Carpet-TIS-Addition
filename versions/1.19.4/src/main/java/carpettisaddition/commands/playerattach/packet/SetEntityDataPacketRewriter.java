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
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

//#if MC >= 1.21.5
//$$ import net.minecraft.world.entity.EntityReference;
//$$ import net.minecraft.world.entity.LivingEntity;
//#endif

/**
 * mc <  1.19.4: subproject 1.15.2 (main project)
 * mc >= 1.19.4: subproject 1.19.4                 <--------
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
		//#if MC >= 1.21.5
		//$$ var serializer = EntityDataSerializers.OPTIONAL_LIVING_ENTITY_REFERENCE;
		//#else
		var serializer = EntityDataSerializers.OPTIONAL_UUID;
		//#endif
		List<SynchedEntityData.DataValue<?>> items = packet.packedItems();
		List<SynchedEntityData.DataValue<?>> copy = null;
		for (int i = 0; i < items.size(); i++)
		{
			SynchedEntityData.DataValue<?> item = items.get(i);
			if (item.serializer() == serializer)
			{
				@SuppressWarnings("unchecked")
				//#if MC >= 1.21.5
				//$$ Optional<UUID> value = ((Optional<EntityReference<LivingEntity>>)item.value()).map(EntityReference::getUUID);
				//#else
				Optional<UUID> value = (Optional<UUID>)item.value();
				//#endif
				Optional<UUID> mapped = value.map(session.getClientUuidMapping()::toClientUuid);
				if (!value.equals(mapped))
				{
					if (copy == null)
					{
						copy = new ArrayList<>(items);
					}
					//#if MC >= 1.21.9
					//$$ copy.set(i, new SynchedEntityData.DataValue<>(item.id(), serializer, mapped.map(EntityReference::of)));
					//#elseif MC >= 1.21.5
					//$$ copy.set(i, new SynchedEntityData.DataValue<>(item.id(), serializer, mapped.map(EntityReference::new)));
					//#else
					copy.set(i, new SynchedEntityData.DataValue<>(item.id(), serializer, mapped));
					//#endif
				}
			}
		}
		return copy == null ? packet : new ClientboundSetEntityDataPacket(packet.id(), copy);
	}
}
