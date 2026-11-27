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

import java.util.UUID;

//#if MC >= 1.21
//$$ import io.netty.buffer.Unpooled;
//$$ import net.minecraft.network.RegistryFriendlyByteBuf;
//#endif

//#if MC >= 1.20.2
//$$ import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
//#else
import net.minecraft.network.protocol.game.ClientboundAddPlayerPacket;
//#endif

//#if MC >= 1.20.2
//$$ public final class AddPlayerPacketRewriter extends PlayerAttachmentPacketRewriter<ClientboundAddEntityPacket>
//#else
public final class AddPlayerPacketRewriter extends PlayerAttachmentPacketRewriter<ClientboundAddPlayerPacket>
//#endif
{
	public AddPlayerPacketRewriter()
	{
		//#if MC >= 1.20.2
		//$$ super(ClientboundAddEntityPacket.class);
		//#else
		super(ClientboundAddPlayerPacket.class);
		//#endif
	}

	@Override
	//#if MC >= 1.20.2
	//$$ protected ClientboundAddEntityPacket rewrite(ClientboundAddEntityPacket packet, PlayerAttachmentSession session)
	//#else
	protected ClientboundAddPlayerPacket rewrite(ClientboundAddPlayerPacket packet, PlayerAttachmentSession session)
	//#endif
	{
		UUID uuid = ((ClientboundAddPlayerPacketAccessor)packet).getPlayerId$TISCM();
		if (!uuid.equals(session.getOriginalPlayer().getUUID()))
		{
			return packet;
		}

		//#if MC >= 1.21
		//$$ // The spawn packet contains the tracker's position and quantized motion, which may differ from the live entity.
		//$$ RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), session.getOriginalPlayer().registryAccess());
		//$$ ClientboundAddEntityPacket copy;
		//$$ try
		//$$ {
		//$$ 	ClientboundAddEntityPacket.STREAM_CODEC.encode(buffer, packet);
		//$$ 	copy = ClientboundAddEntityPacket.STREAM_CODEC.decode(buffer);
		//$$ }
		//$$ finally
		//$$ {
		//$$ 	buffer.release();
		//$$ }
		//#elseif MC >= 1.20.2
		//$$ ClientboundAddEntityPacket copy = new ClientboundAddEntityPacket(session.getOriginalPlayer());
		//#else
		ClientboundAddPlayerPacket copy = new ClientboundAddPlayerPacket(session.getOriginalPlayer());
		//#endif
		((ClientboundAddPlayerPacketAccessor)copy).setPlayerId$TISCM(session.getClientUuidMapping().toClientUuid(uuid));
		return copy;
	}
}
