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
import com.google.common.collect.ImmutableList;
import net.minecraft.network.protocol.Packet;

import java.util.List;

//#if MC >= 1.19.4
//$$ import com.google.common.collect.Lists;
//$$ import net.minecraft.network.protocol.game.ClientboundBundlePacket;
//$$ import net.minecraft.network.protocol.game.ClientGamePacketListener;
//$$ import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
//#endif

public abstract class PlayerAttachmentPacketRewriter<P extends Packet<?>>
{
	private static final List<PlayerAttachmentPacketRewriter<?>> REWRITERS = ImmutableList.of(
			new AddPlayerPacketRewriter(),
			new PlayerInfoPacketRewriter(),
			new SetEntityDataPacketRewriter()
			//#if MC >= 1.21.6
			//$$ , new TrackedWaypointPacketRewriter()
			//#endif
	);

	private final Class<P> packetClass;

	protected PlayerAttachmentPacketRewriter(Class<P> packetClass)
	{
		this.packetClass = packetClass;
	}

	public static Packet<?> rewriteForClient(Packet<?> packet, PlayerAttachmentSession session)
	{
		//#if MC >= 1.19.4
		//$$ if (packet instanceof ClientboundBundlePacket bundle)
		//$$ {
		//$$ 	var rewritten = Lists.newArrayList(bundle.subPackets());
		//$$ 	boolean changed = false;
		//$$ 	for (var iterator = rewritten.listIterator(); iterator.hasNext(); )
		//$$ 	{
		//$$ 		var child = iterator.next();
		//$$ 		Packet<?> mapped = rewriteForClient(child, session);
		//$$ 		if (mapped != child)
		//$$ 		{
		//$$ 			@SuppressWarnings("unchecked")
		//$$ 			var replacement = (Packet<ClientGamePacketListener>)mapped;
		//$$ 			iterator.set(replacement);
		//$$ 			changed = true;
		//$$ 		}
		//$$ 	}
		//$$ 	return changed ? new ClientboundBundlePacket(rewritten) : packet;
		//$$ }
		//$$ if (packet instanceof ClientboundPlayerInfoRemovePacket remove)
		//$$ {
		//$$ 	return new ClientboundPlayerInfoRemovePacket(remove.profileIds().stream().map(session.getClientUuidMapping()::toClientUuid).toList());
		//$$ }
		//#endif
		for (PlayerAttachmentPacketRewriter<?> rewriter : REWRITERS)
		{
			if (rewriter.packetClass.isInstance(packet))
			{
				return rewriter.rewriteMatchingPacket(packet, session);
			}
		}
		return packet;
	}

	private Packet<?> rewriteMatchingPacket(Packet<?> packet, PlayerAttachmentSession session)
	{
		return this.rewrite(this.packetClass.cast(packet), session);
	}

	protected abstract P rewrite(P packet, PlayerAttachmentSession session);
}
