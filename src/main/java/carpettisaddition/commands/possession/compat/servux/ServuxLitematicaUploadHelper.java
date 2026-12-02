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

package carpettisaddition.commands.possession.compat.servux;

import carpettisaddition.CarpetTISAdditionMod;
import carpettisaddition.utils.ReflectionUtils;
import io.netty.buffer.ByteBuf;
import net.minecraft.server.level.ServerPlayer;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.ConcurrentMap;

public final class ServuxLitematicaUploadHelper
{
	// Servux owns this table and its reading sessions.
	private static Map<?, ?> readingSessionKeys;

	private ServuxLitematicaUploadHelper()
	{
	}

	public static void setReadingSessionKeys(Map<?, ?> readingSessionKeys)
	{
		ServuxLitematicaUploadHelper.readingSessionKeys = readingSessionKeys;
	}

	public static void discardIncompleteUpload(ServerPlayer player)
	{
		if (ServuxLitematicaUploadHelper.readingSessionKeys == null)
		{
			return;
		}
		Object sessionKey = ServuxLitematicaUploadHelper.readingSessionKeys.remove(player.getUUID());
		if (sessionKey == null || ServuxLitematicaUploadHelper.readingSessionKeys instanceof ConcurrentMap)
		{
			// Servux switched both maps to ConcurrentHashMap when it added its buffer timeout.
			return;
		}

		// Earlier splitters have no cleaner. Their session map is owned by the server thread.
		try
		{
			Class<?> splitter = Class.forName("fi.dy.masa.servux.network.PacketSplitter");
			Field sessions = splitter.getDeclaredField("READING_SESSIONS");
			sessions.setAccessible(true);
			Object session = ((Map<?, ?>)sessions.get(null)).remove(sessionKey);
			if (session != null)
			{
				ReflectionUtils.getField(session, "received").map(ByteBuf.class::cast).ifPresent(ByteBuf::release);
			}
		}
		catch (ReflectiveOperationException e)
		{
			CarpetTISAdditionMod.LOGGER.warn("Could not discard the interrupted Servux upload buffer", e);
		}
	}
}
