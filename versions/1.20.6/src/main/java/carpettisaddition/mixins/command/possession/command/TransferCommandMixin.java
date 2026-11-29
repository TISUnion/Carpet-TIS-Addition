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

package carpettisaddition.mixins.command.possession.command;

import carpet.patches.EntityPlayerMPFake;
import carpettisaddition.commands.possession.PossessionManager;
import carpettisaddition.commands.possession.PossessionTexts;
import carpettisaddition.commands.possession.interfaces.ServerGamePacketListenerImplWithPossession;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.commands.TransferCommand;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;

/**
 * mc >= 1.20.5: subproject 1.20.6                 <--------
 * mc <  1.20.5: subproject 1.15.2 (main project)
 */
@Mixin(TransferCommand.class)
public abstract class TransferCommandMixin
{
	@Inject(method = "transfer", at = @At("HEAD"))
	private static void possession_checkTransferTargets(CallbackInfoReturnable<Integer> cir, @Local(argsOnly = true) Collection<ServerPlayer> targets) throws CommandSyntaxException
	{
		PossessionManager manager = PossessionManager.getInstance();
		for (ServerPlayer target : targets)
		{
			if (target instanceof EntityPlayerMPFake)
			{
				continue;
			}
			String reason;
			if (manager.isPlayerReservedForAttachment(target))
			{
				reason = PossessionTexts.TRANSFER_PENDING;
			}
			else if (manager.isOriginalPlayerOfAttachment(target))
			{
				reason = PossessionTexts.TRANSFER_ATTACHED;
			}
			else if (((ServerGamePacketListenerImplWithPossession)target.connection).getPossessionState$TISCM().getReconfiguration() != null)
			{
				reason = PossessionTexts.TRANSFER_DETACHING;
			}
			else
			{
				continue;
			}
			throw new SimpleCommandExceptionType(Component.literal(target.getGameProfile().getName() + reason)).create();
		}
	}

	@WrapWithCondition(
			method = "transfer",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;send(Lnet/minecraft/network/protocol/Packet;)V"
			)
	)
	private static boolean possession_allowTransferPacket(ServerGamePacketListenerImpl listener, Packet<?> packet, @Local ServerPlayer target)
	{
		// Carpet's own fake listener discards this packet. Keep vanilla's target count and feedback.
		return !PossessionManager.getInstance().isClientControlledFakePlayer(target);
	}
}
