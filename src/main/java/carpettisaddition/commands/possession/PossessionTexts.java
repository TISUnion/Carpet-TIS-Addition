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

package carpettisaddition.commands.possession;

import carpettisaddition.utils.Messenger;
import net.minecraft.network.chat.BaseComponent;
import net.minecraft.server.level.ServerPlayer;

//#if MC >= 1.16.5 && MC < 1.19
//$$ import net.minecraft.Util;
//#endif

public final class PossessionTexts
{
	public static final String SPEED_TEST_UNAVAILABLE = "Run the speed test after returning to your own player.";

	//#if MC >= 1.20.5
	//$$ public static final String TRANSFER_PENDING = " has a pending attachment request.";
	//$$ public static final String TRANSFER_ATTACHED = " must detach before transferring.";
	//$$ public static final String TRANSFER_DETACHING = " is still detaching. Try again when the switch finishes.";
	//#endif

	private PossessionTexts()
	{
	}

	public static void sendAttachmentFeedback(ServerPlayer originalPlayer, ServerPlayer fakePlayer)
	{
		sendFeedback(originalPlayer, translate("attached", fakePlayer.getGameProfile().getName()));
	}

	public static void sendDetachFeedback(ServerPlayer originalPlayer, ServerPlayer fakePlayer)
	{
		sendFeedback(originalPlayer, translate("detached", fakePlayer.getGameProfile().getName()));
	}

	//#if MC >= 1.20.2
	//$$ public static void reportUndeliveredMessages(ServerPlayer account, long elapsedMillis, long droppedMessages)
	//$$ {
	//$$ 	sendFeedback(account, Messenger.s("Player control switch took " + elapsedMillis + " ms. Undelivered chat messages and notifications: " + droppedMessages + "."));
	//$$ }
	//#endif

	public static BaseComponent translate(String key, Object... args)
	{
		return Messenger.tr("carpettisaddition.command.possession." + key, args);
	}

	public static void sendFeedback(ServerPlayer player, BaseComponent message)
	{
		//#if MC >= 1.19
		//$$ player.sendSystemMessage(message);
		//#elseif MC >= 1.16.5
		//$$ player.sendMessage(message, Util.NIL_UUID);
		//#else
		player.sendMessage(message);
		//#endif
	}
}
