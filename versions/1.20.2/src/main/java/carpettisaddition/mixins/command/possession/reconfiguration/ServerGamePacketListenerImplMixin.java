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

package carpettisaddition.mixins.command.possession.reconfiguration;

import carpettisaddition.commands.possession.connection.PossessionReconfiguration;
import carpettisaddition.commands.possession.interfaces.ServerGamePacketListenerImplWithPossession;
import carpettisaddition.mixins.network.ServerPlayNetworkHandlerAccessor;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ServerboundConfigurationAcknowledgedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.PlayerChunkSender;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//#if MC >= 1.20.5
//$$ import net.minecraft.network.protocol.configuration.ConfigurationProtocols;
//#endif

/**
 * mc >= 1.20.2: subproject 1.20.2                 <--------
 * mc <  1.20.2: subproject 1.15.2 (main project)
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin implements ServerGamePacketListenerImplWithPossession
{
	@Shadow @Final @Mutable public PlayerChunkSender chunkSender;
	@Shadow @Nullable private Vec3 awaitingPositionFromClient;
	@Shadow private int awaitingTeleport;

	@Override
	public void startReconfiguration$TISCM(ServerPlayer account)
	{
		if (this.awaitingPositionFromClient != null)
		{
			// Invalidate the previous player's teleport so vanilla ignores a late acknowledgement.
			this.awaitingPositionFromClient = null;
			if (++this.awaitingTeleport == Integer.MAX_VALUE)
			{
				this.awaitingTeleport = 0;
			}
		}
		this.getPossessionState$TISCM().startReconfiguration(account, (ServerGamePacketListenerImpl)(Object)this);
	}

	@Override
	public void finishReconfiguration$TISCM()
	{
		this.getPossessionState$TISCM().finishReconfiguration();
		// Outstanding batches and pending chunk positions belong to the previous world.
		this.chunkSender = new PlayerChunkSender(((ServerPlayNetworkHandlerAccessor)this).getConnection$TISCM().isMemoryConnection());
	}

	@Inject(method = "handleConfigurationAcknowledged", at = @At("HEAD"), cancellable = true)
	private void possession_enterConfiguration(ServerboundConfigurationAcknowledgedPacket packet, CallbackInfo ci)
	{
		PossessionReconfiguration configurationListener = this.getPossessionState$TISCM().getReconfiguration();
		if (configurationListener != null)
		{
			Connection connection = ((ServerPlayNetworkHandlerAccessor)this).getConnection$TISCM();
			//#if MC >= 1.20.5
			//$$ connection.setupInboundProtocol(ConfigurationProtocols.SERVERBOUND, configurationListener);
			//#else
			connection.setListener(configurationListener);
			//#endif
			((ServerPlayNetworkHandlerAccessor)this).getServer().execute(() -> {
				if (connection.isConnected() && connection.getPacketListener() == configurationListener)
				{
					//#if MC >= 1.20.3
					//$$ // The client keeps its registries, feature flags and resource pack stack across reconfiguration.
					//$$ configurationListener.returnToWorld();
					//#else
					configurationListener.startConfiguration();
					//#endif
				}
			});
			ci.cancel();
		}
	}
}
