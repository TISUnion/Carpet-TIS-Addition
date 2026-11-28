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

package carpettisaddition.mixins.command.playerattach.reconfiguration;

import carpettisaddition.commands.playerattach.connection.PlayerAttachReconfiguration;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//#if MC >= 1.21.9
//$$ import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
//$$ import net.minecraft.server.network.config.PrepareSpawnTask;
//$$ import java.util.Queue;
//#endif

/**
 * mc >= 1.20.2: subproject 1.20.2                 <--------
 * mc <  1.20.2: subproject 1.15.2 (main project)
 */
@Mixin(ServerConfigurationPacketListenerImpl.class)
public abstract class ServerConfigurationPacketListenerImplMixin
{
	//#if MC >= 1.21.9
	//$$ @WrapWithCondition(
	//$$ 		method = "returnToWorld",
	//$$ 		at = @At(
	//$$ 				value = "INVOKE",
	//$$ 				target = "Ljava/util/Queue;add(Ljava/lang/Object;)Z"
	//$$ 		)
	//$$ )
	//$$ private boolean playerAttach_allowConfigurationTask(Queue<?> tasks, Object task)
	//$$ {
	//$$ 	// Both players are already in the world. Only the join task is needed to finish configuration.
	//$$ 	return !((Object)this instanceof PlayerAttachReconfiguration && task instanceof PrepareSpawnTask);
	//$$ }
	//$$
	//#endif
	@Inject(
			method = "handleConfigurationFinished",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/server/MinecraftServer;getPlayerList()Lnet/minecraft/server/players/PlayerList;"
			),
			cancellable = true
	)
	private void playerAttach_returnToControlledPlayer(CallbackInfo ci)
	{
		// Vanilla has finished the join task and prepared the outbound play protocol.
		if ((Object)this instanceof PlayerAttachReconfiguration configuration)
		{
			configuration.returnToControlledPlayer();
			ci.cancel();
		}
	}
}
