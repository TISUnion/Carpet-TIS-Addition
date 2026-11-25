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

import carpet.patches.EntityPlayerMPFake;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.server.level.ServerPlayer;

//#if MC >= 1.16.5
//$$ import net.minecraft.Util;
//#endif

/** Validates command arguments and reports attachment request results. */
public final class PlayerAttachCommand
{
	private PlayerAttachCommand()
	{
	}

	public static int attach(CommandContext<CommandSourceStack> context) throws CommandSyntaxException
	{
		PlayerAttachmentManager manager = PlayerAttachmentManager.getInstance();
		ServerPlayer originalPlayer = context.getSource().getPlayerOrException();
		ServerPlayer fakePlayer = originalPlayer.server.getPlayerList().getPlayerByName(StringArgumentType.getString(context, "player"));

		if (originalPlayer instanceof EntityPlayerMPFake || manager.findSessionByPlayer(originalPlayer) != null)
		{
			throw commandError("Detach before attaching to another fake player.");
		}
		if (!(fakePlayer instanceof EntityPlayerMPFake))
		{
			throw commandError("The target must be an online Carpet fake player.");
		}
		if (manager.findSessionByPlayer(fakePlayer) != null || manager.isPlayerReservedForAttachment(originalPlayer) || manager.isPlayerReservedForAttachment(fakePlayer))
		{
			throw commandError("One of these players already has an attachment operation in progress.");
		}

		if (!originalPlayer.isAlive() || !fakePlayer.isAlive() || originalPlayer.removed || fakePlayer.removed)
		{
			throw commandError("Both players must be alive.");
		}
		if (manager.isDrivingVehicle(originalPlayer))
		{
			throw commandError("Dismount the vehicle you are driving before attaching.");
		}
		if (manager.isClientSwitchPending(originalPlayer.connection))
		{
			throw commandError("Wait for the previous player switch to finish.");
		}

		manager.scheduleAttachment(originalPlayer, fakePlayer, result -> {
			switch (result)
			{
				case ATTACHED:
					sendFeedback(originalPlayer, "Attached to " + fakePlayer.getGameProfile().getName() + ". Use /player " + originalPlayer.getGameProfile().getName() + " detach to return.");
					break;
				case CANCELLED:
					sendFeedback(originalPlayer, "Attachment cancelled: a player is no longer available or you have started driving a vehicle.");
					break;
			}
		});
		return 1;
	}

	public static int detach(CommandContext<CommandSourceStack> context) throws CommandSyntaxException
	{
		PlayerAttachmentManager manager = PlayerAttachmentManager.getInstance();
		ServerPlayer originalPlayer = context.getSource().getPlayerOrException();
		String originalPlayerName = StringArgumentType.getString(context, "player");
		PlayerAttachmentSession session = manager.findSessionByPlayer(originalPlayer);
		if (session == null || session.getOriginalPlayer() != originalPlayer || !originalPlayer.getGameProfile().getName().equalsIgnoreCase(originalPlayerName))
		{
			throw commandError("Use /player <your login name> detach while attached to a fake player.");
		}

		manager.scheduleDetachForPlayer(originalPlayer);
		return 1;
	}

	static void sendFeedback(ServerPlayer player, String message)
	{
		//#if MC >= 1.16.5
		//$$ player.sendMessage(new TextComponent(message), Util.NIL_UUID);
		//#else
		player.sendMessage(new TextComponent(message));
		//#endif
	}

	private static CommandSyntaxException commandError(String message)
	{
		return new SimpleCommandExceptionType(new TextComponent(message)).create();
	}
}
