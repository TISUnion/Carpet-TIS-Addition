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

import net.minecraft.network.chat.Component;
//#if MC >= 1.19.3
//$$ import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
//$$
//$$ import java.util.List;
//#else
import net.minecraft.network.protocol.game.ClientboundPlayerInfoPacket;
//#endif
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

public final class PlayerAttachmentSession
{
	private final ServerPlayer originalPlayer;
	private final ServerPlayer fakePlayer;
	private final ServerGamePacketListenerImpl clientListener;
	private final ServerGamePacketListenerImpl fakePlayerListener;
	private final PlayerAttachmentClientUuidMapping clientUuidMapping;
	private boolean detachRequested;
	private boolean fakePlayerRemovalScheduled;

	PlayerAttachmentSession(ServerPlayer originalPlayer, ServerPlayer fakePlayer)
	{
		this.originalPlayer = originalPlayer;
		this.fakePlayer = fakePlayer;
		this.clientListener = originalPlayer.connection;
		this.fakePlayerListener = fakePlayer.connection;
		this.clientUuidMapping = new PlayerAttachmentClientUuidMapping(originalPlayer.getUUID(), fakePlayer.getUUID());
	}

	public ServerPlayer getOriginalPlayer()
	{
		return this.originalPlayer;
	}

	public ServerPlayer getFakePlayer()
	{
		return this.fakePlayer;
	}

	public ServerGamePacketListenerImpl getClientListener()
	{
		return this.clientListener;
	}

	public PlayerAttachmentClientUuidMapping getClientUuidMapping()
	{
		return this.clientUuidMapping;
	}

	void attachToFakePlayer()
	{
		PlayerAttachmentManager manager = PlayerAttachmentManager.getInstance();
		((PlayerAttachmentConnection)this.clientListener).beginClientSwitch$TISCM(this.originalPlayer);

		this.originalPlayer.closeContainer();
		this.fakePlayer.closeContainer();
		this.originalPlayer.stopUsingItem();
		this.fakePlayer.stopUsingItem();
		clearPlayerMovementInput(this.originalPlayer);
		clearPlayerMovementInput(this.fakePlayer);

		PlayerAttachmentClientInitializer.removePlayerFromEntityTracking(this.fakePlayer);
		//#if MC >= 1.17.1
		//$$ // TrackedEntity.seenBy stores the connection being transferred, even across dimensions.
		//$$ PlayerAttachmentClientInitializer.removePlayerFromEntityTracking(this.originalPlayer);
		//#endif
		PlayerAttachmentClientInitializer.removePlayerFromChunkTracking(this.fakePlayer);
		this.removeClientPlayerListEntries();

		manager.registerSession(this);
		this.originalPlayer.connection = new DetachedPlayerNetworkHandler(this);
		this.fakePlayer.connection = this.clientListener;
		//#if MC >= 1.19.4
		//$$ ((PlayerAttachmentChat)this.clientListener).setChatAccount$TISCM(this.originalPlayer);
		//#endif
		this.clientListener.player = this.fakePlayer;

		PlayerAttachmentClientInitializer.initializeClientForControlledPlayer(this.fakePlayer, this.originalPlayer);
	}

	void detachAndResynchronizeOriginalPlayer()
	{
		((PlayerAttachmentConnection)this.clientListener).beginClientSwitch$TISCM(this.originalPlayer);

		this.fakePlayer.closeContainer();
		this.fakePlayer.stopUsingItem();
		clearPlayerMovementInput(this.fakePlayer);

		//#if MC < 1.17.1
		PlayerAttachmentClientInitializer.removePlayerFromEntityTracking(this.originalPlayer);
		//#endif
		PlayerAttachmentClientInitializer.removePlayerFromChunkTracking(this.originalPlayer);
		this.removeClientPlayerListEntries();

		this.restorePlayerConnections();

		PlayerAttachmentClientInitializer.initializeClientForControlledPlayer(this.originalPlayer, this.fakePlayer);
	}

	public void detachWithoutClientSync()
	{
		PlayerAttachmentConnection connection = (PlayerAttachmentConnection)this.clientListener;
		connection.beginClientSwitch$TISCM(this.originalPlayer);
		this.restorePlayerConnections();
		connection.finishClientSwitch$TISCM();
	}

	private void restorePlayerConnections()
	{
		//#if MC >= 1.17.1
		//$$ PlayerAttachmentClientInitializer.removePlayerFromEntityTracking(this.originalPlayer);
		//$$ PlayerAttachmentClientInitializer.removePlayerFromEntityTracking(this.fakePlayer);
		//#endif
		PlayerAttachmentManager.getInstance().unregisterSession(this);
		this.originalPlayer.connection = this.clientListener;
		this.fakePlayer.connection = this.fakePlayerListener;
		this.clientListener.player = this.originalPlayer;
		//#if MC >= 1.19.4
		//$$ ((PlayerAttachmentChat)this.clientListener).setChatAccount$TISCM(null);
		//#endif
	}

	public void disconnectControllingClient(Component reason)
	{
		this.clientListener.disconnect(reason);
	}

	public void scheduleQueuedFakePlayerLogout(Component reason)
	{
		PlayerAttachmentManager.getInstance().scheduleFakePlayerRemovalAfterDetach(this.fakePlayer, () -> this.fakePlayerListener.onDisconnect(reason));
	}

	public void tickOriginalPlayer()
	{
		this.originalPlayer.doTick();
		//#if MC >= 1.17.1
		//$$ if (!this.originalPlayer.isRemoved() && this.originalPlayer.connection instanceof DetachedPlayerNetworkHandler)
		//#else
		if (!this.originalPlayer.removed && this.originalPlayer.connection instanceof DetachedPlayerNetworkHandler)
		//#endif
		{
			this.originalPlayer.connection.resetPosition();
			this.originalPlayer.getLevel().getChunkSource().move(this.originalPlayer);
		}
	}

	boolean markDetachRequested()
	{
		if (this.detachRequested)
		{
			return false;
		}
		this.detachRequested = true;
		return true;
	}

	boolean markFakePlayerRemovalScheduled()
	{
		if (this.fakePlayerRemovalScheduled)
		{
			return false;
		}
		this.fakePlayerRemovalScheduled = true;
		return true;
	}

	private void removeClientPlayerListEntries()
	{
		//#if MC >= 1.19.3
		//$$ this.clientListener.send(new ClientboundPlayerInfoRemovePacket(List.of(this.originalPlayer.getUUID(), this.fakePlayer.getUUID())));
		//#else
		this.clientListener.send(new ClientboundPlayerInfoPacket(ClientboundPlayerInfoPacket.Action.REMOVE_PLAYER, this.originalPlayer, this.fakePlayer));
		//#endif
	}

	private static void clearPlayerMovementInput(ServerPlayer player)
	{
		player.xxa = 0;
		player.zza = 0;
		player.setJumping(false);
		player.setShiftKeyDown(false);
		player.setSprinting(false);
	}
}
