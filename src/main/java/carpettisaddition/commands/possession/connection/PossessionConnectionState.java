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

package carpettisaddition.commands.possession.connection;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

//#if MC >= 1.16.4 && MC < 1.19.1
//$$ import carpettisaddition.commands.possession.PossessionManager;
//#endif

//#if MC >= 1.20.5
//$$ import net.minecraft.network.protocol.configuration.ConfigurationProtocols;
//#endif

//#if MC >= 1.20.2
//$$ import carpettisaddition.mixins.network.ServerPlayNetworkHandlerAccessor;
//$$ import net.minecraft.network.Connection;
//$$ import net.minecraft.network.protocol.game.ClientboundStartConfigurationPacket;
//$$ import org.jetbrains.annotations.Nullable;
//#endif

public final class PossessionConnectionState
{
	private volatile boolean clientSwitchPending;
	//#if MC >= 1.16.4
	//$$ private volatile int clientSwitchSeq;
	//#endif
	//#if MC >= 1.16.4 && MC < 1.19.1
	//$$ private volatile ServerPlayer textFilterAccount;
	//#endif

	//#if MC >= 1.20.2
	//$$ @Nullable private volatile PossessionReconfiguration reconfiguration;
	//#endif

	public void beginClientSwitch(ServerPlayer account)
	{
		this.clientSwitchPending = true;
		//#if MC >= 1.16.4
		//$$ this.clientSwitchSeq++;
		//#endif
		//#if MC >= 1.16.4 && MC < 1.19.1
		//$$ this.textFilterAccount = account;
		//#endif
	}

	public void finishClientSwitch(ServerGamePacketListenerImpl listener)
	{
		if (!this.clientSwitchPending)
		{
			return;
		}
		//#if MC >= 1.16.4 && MC < 1.19.1
		//$$ // Keep using the login account's filter while its connection controls the fake player.
		//$$ if (PossessionManager.getInstance().findSessionByGameListener(listener) == null)
		//$$ {
		//$$ 	this.textFilterAccount = null;
		//$$ }
		//#endif
		this.clientSwitchPending = false;
	}

	public boolean isClientSwitchPending()
	{
		return this.clientSwitchPending;
	}

	//#if MC >= 1.16.4
	//$$ public int getClientSwitchSequence()
	//$$ {
	//$$ 	return this.clientSwitchSeq;
	//$$ }
	//#endif

	//#if MC >= 1.16.4 && MC < 1.19.1
	//$$ public ServerPlayer getTextFilterAccount()
	//$$ {
	//$$ 	return this.textFilterAccount;
	//$$ }
	//#endif

	//#if MC >= 1.20.2
	//$$ @Nullable
	//$$ public PossessionReconfiguration getReconfiguration()
	//$$ {
	//$$ 	return this.reconfiguration;
	//$$ }
	//$$
	//$$ public void startReconfiguration(ServerPlayer account, ServerGamePacketListenerImpl gameListener)
	//$$ {
	//$$ 	if (this.reconfiguration == null)
	//$$ 	{
	//$$ 		Connection connection = ((ServerPlayNetworkHandlerAccessor)gameListener).getConnection$TISCM();
	//$$ 		this.reconfiguration = new PossessionReconfiguration(account, gameListener, connection);
	//$$ 		//#if MC >= 1.20.5
	//$$ 		//$$ connection.send(ClientboundStartConfigurationPacket.INSTANCE);
	//$$ 		//$$ connection.setupOutboundProtocol(ConfigurationProtocols.CLIENTBOUND);
	//$$ 		//#else
	//$$ 		connection.send(new ClientboundStartConfigurationPacket());
	//$$ 		//#endif
	//$$ 	}
	//$$ }
	//$$
	//$$ public void finishReconfiguration()
	//$$ {
	//$$ 	this.reconfiguration = null;
	//$$ }
	//#endif
}
