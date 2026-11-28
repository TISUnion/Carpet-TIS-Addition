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

package carpettisaddition.commands.playerattach.interfaces;

import carpettisaddition.commands.playerattach.connection.PlayerAttachConnectionState;

import net.minecraft.server.level.ServerPlayer;

//#if MC >= 1.21.11
//$$ import net.minecraft.server.network.ServerGamePacketListenerImpl;
//#endif

public interface ServerGamePacketListenerImplWithPlayerAttach
{
	PlayerAttachConnectionState getPlayerAttachState$TISCM();

	//#if MC >= 1.21.11
	//$$ void copyClientLoadStateFrom$TISCM(ServerGamePacketListenerImpl previous);
	//#endif

	//#if MC >= 1.20.2
	//$$ void startReconfiguration$TISCM(ServerPlayer account);
	//$$ void finishReconfiguration$TISCM();
	//#endif
}
