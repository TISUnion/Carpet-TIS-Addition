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
