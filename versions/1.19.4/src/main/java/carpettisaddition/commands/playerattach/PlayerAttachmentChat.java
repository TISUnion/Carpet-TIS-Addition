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

import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

//#if MC < 1.20.2
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
//#endif

public interface PlayerAttachmentChat
{
	void setChatAccount$TISCM(@Nullable ServerPlayer account);

	//#if MC >= 1.20.2
	//$$ void resetChatForLogin$TISCM(ServerPlayer account);
	//#else
	void sendPlayerLogin$TISCM(ClientboundLoginPacket packet);
	//#endif
}
