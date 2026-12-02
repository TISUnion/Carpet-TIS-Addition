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

import carpet.patches.EntityPlayerMPFake;
import carpettisaddition.CarpetTISAdditionSettings;
import carpettisaddition.commands.AbstractCommand;
import carpettisaddition.commands.CommandTreeContext;
import carpettisaddition.utils.command.CommandNodeUtils;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.stream.Stream;

import static com.mojang.brigadier.arguments.StringArgumentType.word;
import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;
import static net.minecraft.commands.SharedSuggestionProvider.suggest;

//#if MC >= 26.4
//$$ import net.minecraft.commands.suggestions.SuggestionProviders;
//#endif

public final class PossessionCommand extends AbstractCommand
{
	private static final String NAME = "possession";
	private static final PossessionCommand INSTANCE = new PossessionCommand();

	private PossessionCommand()
	{
		super(NAME);
	}

	public static PossessionCommand getInstance()
	{
		return INSTANCE;
	}

	@Override
	public void registerCommand(CommandTreeContext.Register context)
	{
		context.dispatcher.register(literal(NAME).
				requires(CommandNodeUtils.commandPermission(() -> CarpetTISAdditionSettings.commandPossession)).
				then(literal("attach").
						then(argument("player", word()).
								//#if MC >= 26.4
								//$$ suggests(SuggestionProviders.serverOnly((server, ctx, builder) -> suggest(PossessionCommand.getFakePlayerNames(server), builder))).
								//#else
								suggests((ctx, builder) -> suggest(PossessionCommand.getFakePlayerNames(ctx.getSource().getServer()), builder)).
								//#endif
								executes(PossessionCommand::attach)
						)
				).
				then(literal("detach").executes(PossessionCommand::detach))
		);
	}

	private static Stream<String> getFakePlayerNames(MinecraftServer server)
	{
		return server.getPlayerList().getPlayers().stream().
				filter(player -> player instanceof EntityPlayerMPFake).
				map(player -> player.getGameProfile().getName());
	}

	public static int attach(CommandContext<CommandSourceStack> context) throws CommandSyntaxException
	{
		return PossessionCommand.runOnServerThread(context, "attach command", PossessionCommand::requestAttachment);
	}

	private static int detach(CommandContext<CommandSourceStack> context) throws CommandSyntaxException
	{
		return PossessionCommand.runOnServerThread(context, "detach command", PossessionCommand::requestDetach);
	}

	private static int runOnServerThread(CommandContext<CommandSourceStack> context, String operation, Command<CommandSourceStack> command) throws CommandSyntaxException
	{
		MinecraftServer server = context.getSource().getServer();
		if (server.isSameThread())
		{
			return command.run(context);
		}

		PossessionManager.warnOffThreadRequest(operation, context.getSource().getTextName());
		try
		{
			return CompletableFuture.supplyAsync(() -> {
				try
				{
					return command.run(context);
				}
				catch (CommandSyntaxException e)
				{
					throw new CompletionException(e);
				}
			}, server).join();
		}
		catch (CompletionException e)
		{
			if (e.getCause() instanceof CommandSyntaxException)
			{
				throw (CommandSyntaxException)e.getCause();
			}
			throw e;
		}
	}

	private static int requestAttachment(CommandContext<CommandSourceStack> context) throws CommandSyntaxException
	{
		PossessionManager manager = PossessionManager.getInstance();
		ServerPlayer originalPlayer = context.getSource().getPlayerOrException();
		ServerPlayer fakePlayer = context.getSource().getServer().getPlayerList().getPlayerByName(StringArgumentType.getString(context, "player"));

		if (originalPlayer instanceof EntityPlayerMPFake || manager.findSessionByPlayer(originalPlayer) != null)
		{
			throw commandError("detach_before_attaching");
		}
		if (!(fakePlayer instanceof EntityPlayerMPFake))
		{
			throw commandError("target_must_be_fake");
		}
		if (manager.isPlayerReservedForAttachment(originalPlayer) || manager.isPlayerReservedForAttachment(fakePlayer))
		{
			throw commandError("operation_in_progress");
		}

		switch (manager.checkAttachmentState(originalPlayer, fakePlayer))
		{
			case FAKE_PLAYER_ATTACHED:
				throw commandError("operation_in_progress");
			case PLAYER_NOT_ALIVE:
				throw commandError("players_must_be_alive");
			case FAKE_PLAYER_HAS_HIGHER_PERMISSIONS:
				throw commandError("higher_target_permissions");
			case DRIVING_VEHICLE:
				throw commandError("dismount_before_attaching");
		}
		if (manager.isClientSwitchPending(originalPlayer.connection))
		{
			throw commandError("wait_for_switch");
		}

		manager.scheduleAttachment(originalPlayer, fakePlayer, result -> {
			switch (result)
			{
				case ATTACHED:
					PossessionTexts.sendAttachmentFeedback(originalPlayer, fakePlayer);
					break;
				case CANCELLED:
					PossessionTexts.sendFeedback(originalPlayer, PossessionTexts.translate("attachment_cancelled"));
					break;
			}
		});
		return 1;
	}

	private static int requestDetach(CommandContext<CommandSourceStack> context) throws CommandSyntaxException
	{
		PossessionManager manager = PossessionManager.getInstance();
		ServerPlayer originalPlayer = context.getSource().getPlayerOrException();
		PossessionSession session = manager.findSessionByPlayer(originalPlayer);
		if (session == null || session.getOriginalPlayer() != originalPlayer)
		{
			throw commandError("not_attached");
		}

		manager.scheduleDetachForPlayer(originalPlayer);
		return 1;
	}

	private static CommandSyntaxException commandError(String key)
	{
		return new SimpleCommandExceptionType(PossessionTexts.translate(key)).create();
	}
}
