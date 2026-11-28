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

import carpettisaddition.utils.Messenger;
import net.minecraft.server.level.ServerPlayer;

//#if MC >= 1.16.5 && MC < 1.19
//$$ import net.minecraft.Util;
//#endif

public final class PlayerAttachTexts
{
	public static final String DETACH_BEFORE_ATTACHING = "Detach before attaching to another fake player.";
	public static final String TARGET_MUST_BE_FAKE = "The target must be an online Carpet fake player.";
	public static final String OPERATION_IN_PROGRESS = "One of these players already has an attachment operation in progress.";
	public static final String PLAYERS_MUST_BE_ALIVE = "Both players must be alive.";
	public static final String DISMOUNT_BEFORE_ATTACHING = "Dismount the vehicle you are driving before attaching.";
	public static final String WAIT_FOR_SWITCH = "Wait for the previous player switch to finish.";
	public static final String ATTACHMENT_CANCELLED = "Attachment cancelled: a player is no longer available or you have started driving a vehicle.";
	public static final String DETACH_USAGE = "Use /player <your login name> detach while attached to a fake player.";
	public static final String SPEED_TEST_UNAVAILABLE = "Run the speed test after returning to your own player.";

	//#if MC >= 1.20.5
	//$$ public static final String TRANSFER_PENDING = " has a pending attachment request.";
	//$$ public static final String TRANSFER_ATTACHED = " must detach before transferring.";
	//$$ public static final String TRANSFER_DETACHING = " is still detaching. Try again when the switch finishes.";
	//#endif

	private PlayerAttachTexts()
	{
	}

	public static void attached(ServerPlayer originalPlayer, ServerPlayer fakePlayer)
	{
		sendFeedback(originalPlayer, "Attached to " + fakePlayer.getGameProfile().getName() + ". Use /player " + originalPlayer.getGameProfile().getName() + " detach to return.");
	}

	public static void detached(ServerPlayer originalPlayer, ServerPlayer fakePlayer)
	{
		sendFeedback(originalPlayer, "Detached from " + fakePlayer.getGameProfile().getName() + ".");
	}

	//#if MC >= 1.20.2
	//$$ public static void reportUndeliveredMessages(ServerPlayer account, long elapsedMillis, long droppedMessages)
	//$$ {
	//$$ 	sendFeedback(account, "Player control switch took " + elapsedMillis + " ms. Undelivered chat messages and notifications: " + droppedMessages + ".");
	//$$ }
	//#endif

	public static void sendFeedback(ServerPlayer player, String message)
	{
		//#if MC >= 1.19
		//$$ player.sendSystemMessage(Messenger.s(message));
		//#elseif MC >= 1.16.5
		//$$ player.sendMessage(Messenger.s(message), Util.NIL_UUID);
		//#else
		player.sendMessage(Messenger.s(message));
		//#endif
	}
}
