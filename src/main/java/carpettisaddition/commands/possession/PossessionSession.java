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

import carpettisaddition.commands.possession.client.PossessionClientInitializer;
import carpettisaddition.commands.possession.client.PossessionTrackingHelper;
import carpettisaddition.commands.possession.compat.servux.ServuxLitematicaUploadHelper;
import carpettisaddition.commands.possession.connection.DetachedPlayerNetworkHandler;
import carpettisaddition.commands.possession.interfaces.ServerGamePacketListenerImplWithPossession;
import carpettisaddition.commands.possession.packet.PossessionClientUuidMapping;
import carpettisaddition.commands.speedtest.SpeedTestCommand;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

//#if MC >= 1.21.2
//$$ import net.minecraft.world.entity.player.Input;
//#endif

//#if MC >= 1.21
//$$ import net.minecraft.network.DisconnectionDetails;
//$$ import net.minecraft.world.phys.Vec3;
//#else
import net.minecraft.network.chat.Component;
//#endif

//#if MC >= 1.19.3
//$$ import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;

//$$ import java.util.List;
//#else
import net.minecraft.network.protocol.game.ClientboundPlayerInfoPacket;
//#endif

public final class PossessionSession
{
	private final ServerPlayer originalPlayer;
	private final ServerPlayer fakePlayer;
	private final ServerGamePacketListenerImpl clientListener;
	private final ServerGamePacketListenerImpl fakePlayerListener;
	private final PossessionClientUuidMapping clientUuidMapping;
	private Phase phase = Phase.ACTIVE;

	private enum Phase
	{
		ACTIVE, DETACH_REQUESTED, FAKE_PLAYER_REMOVAL_SCHEDULED
	}
	//#if MC < 1.20.5
	private boolean changedOriginalPlayerStepHeight;
	//#endif

	public PossessionSession(ServerPlayer originalPlayer, ServerPlayer fakePlayer)
	{
		this.originalPlayer = originalPlayer;
		this.fakePlayer = fakePlayer;
		this.clientListener = originalPlayer.connection;
		this.fakePlayerListener = fakePlayer.connection;
		this.clientUuidMapping = new PossessionClientUuidMapping(originalPlayer.getUUID(), fakePlayer.getUUID());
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

	public PossessionClientUuidMapping getClientUuidMapping()
	{
		return this.clientUuidMapping;
	}

	private void beginClientSwitch()
	{
		((ServerGamePacketListenerImplWithPossession)this.clientListener).getPossessionState$TISCM().beginClientSwitch(this.originalPlayer);
		ServuxLitematicaUploadHelper.discardIncompleteUpload(this.clientListener.player);
	}

	public void attachToFakePlayer()
	{
		PossessionManager manager = PossessionManager.getInstance();
		SpeedTestCommand.getInstance().abortTestFor(this.originalPlayer);
		this.beginClientSwitch();

		PossessionSession.endPlayerActions(this.originalPlayer);
		PossessionSession.endPlayerActions(this.fakePlayer);

		PossessionTrackingHelper.removePlayerFromEntityTracking(this.fakePlayer);
		//#if MC >= 1.17.1
		//$$ // TrackedEntity.seenBy stores the connection being transferred, even across dimensions.
		//$$ PossessionTrackingHelper.removePlayerFromEntityTracking(this.originalPlayer);
		//#endif
		//#if MC < 1.20.2
		PossessionTrackingHelper.removePlayerFromChunkTracking(this.fakePlayer);
		//#endif
		this.removeClientPlayerListEntries();

		manager.registerSession(this);
		this.originalPlayer.connection = new DetachedPlayerNetworkHandler(this);
		//#if MC >= 1.21.11
		//$$ // A fresh listener starts with 60 ticks of damage protection even if the player has already loaded.
		//$$ ((ServerGamePacketListenerImplWithPossession)this.originalPlayer.connection).copyClientLoadStateFrom$TISCM(this.clientListener);
		//$$ ((ServerGamePacketListenerImplWithPossession)this.clientListener).copyClientLoadStateFrom$TISCM(this.fakePlayerListener);
		//#endif
		this.fakePlayer.connection = this.clientListener;
		this.clientListener.player = this.fakePlayer;
		//#if MC < 1.20.5
		this.changedOriginalPlayerStepHeight = this.replaceOriginalPlayerStepHeight(1.0F, 0.6F);
		//#endif

		//#if MC >= 1.20.2
		//$$ ((ServerGamePacketListenerImplWithPossession)this.clientListener).startReconfiguration$TISCM(this.originalPlayer);
		//#else
		PossessionClientInitializer.initializeClientForControlledPlayer(this.fakePlayer, this.originalPlayer);
		//#endif
	}

	public void detachAndResynchronizeOriginalPlayer()
	{
		this.beginClientSwitch();

		PossessionSession.endPlayerActions(this.fakePlayer);

		//#if MC < 1.17.1
		PossessionTrackingHelper.removePlayerFromEntityTracking(this.originalPlayer);
		//#endif
		//#if MC < 1.20.2
		PossessionTrackingHelper.removePlayerFromChunkTracking(this.originalPlayer);
		//#endif
		this.removeClientPlayerListEntries();

		this.restorePlayerConnections();

		//#if MC >= 1.20.2
		//$$ ((ServerGamePacketListenerImplWithPossession)this.clientListener).startReconfiguration$TISCM(this.originalPlayer);
		//#else
		PossessionClientInitializer.initializeClientForControlledPlayer(this.originalPlayer, this.fakePlayer);
		//#endif
	}

	public void detachWithoutClientSync()
	{
		ServerGamePacketListenerImplWithPossession gameListener = (ServerGamePacketListenerImplWithPossession)this.clientListener;
		this.beginClientSwitch();
		this.restorePlayerConnections();
		PossessionSession.endPlayerActions(this.fakePlayer);
		gameListener.getPossessionState$TISCM().finishClientSwitch(this.clientListener);
	}

	private void restorePlayerConnections()
	{
		//#if MC >= 1.17.1
		//$$ PossessionTrackingHelper.removePlayerFromEntityTracking(this.originalPlayer);
		//$$ PossessionTrackingHelper.removePlayerFromEntityTracking(this.fakePlayer);
		//#endif
		//#if MC >= 1.21.11
		//$$ ((ServerGamePacketListenerImplWithPossession)this.fakePlayerListener).copyClientLoadStateFrom$TISCM(this.clientListener);
		//$$ ((ServerGamePacketListenerImplWithPossession)this.clientListener).copyClientLoadStateFrom$TISCM(this.originalPlayer.connection);
		//#endif
		this.originalPlayer.connection = this.clientListener;
		this.fakePlayer.connection = this.fakePlayerListener;
		this.clientListener.player = this.originalPlayer;
		//#if MC < 1.20.5
		if (this.changedOriginalPlayerStepHeight)
		{
			this.replaceOriginalPlayerStepHeight(0.6F, 1.0F);
		}
		//#endif
		PossessionManager.getInstance().unregisterSession(this);
	}

	//#if MC < 1.20.5
	// Match the step height set by EntityPlayerMPFake.createFake and createShadow.
	private boolean replaceOriginalPlayerStepHeight(float expected, float replacement)
	{
		//#if MC >= 1.19.4
		//$$ if (this.originalPlayer.maxUpStep() != expected)
		//#else
		if (this.originalPlayer.maxUpStep != expected)
		//#endif
		{
			return false;
		}
		//#if MC >= 1.19.4
		//$$ this.originalPlayer.setMaxUpStep(replacement);
		//#else
		this.originalPlayer.maxUpStep = replacement;
		//#endif
		return true;
	}
	//#endif

	public void scheduleQueuedFakePlayerLogout(
			//#if MC >= 1.21
			//$$ DisconnectionDetails reason
			//#else
			Component reason
			//#endif
	)
	{
		PossessionManager.getInstance().scheduleFakePlayerRemovalAfterDetach(this.fakePlayer, () -> this.fakePlayerListener.onDisconnect(reason));
	}

	public void tickOriginalPlayer()
	{
		//#if MC >= 1.21.11
		//$$ if (!this.originalPlayer.level().tickRateManager().isEntityFrozen(this.originalPlayer))
		//$$ {
		//$$ 	this.originalPlayer.doTick();
		//$$ }
		//#else
		this.originalPlayer.doTick();
		//#endif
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

	public boolean markDetachRequested()
	{
		if (this.phase != Phase.ACTIVE)
		{
			return false;
		}
		this.phase = Phase.DETACH_REQUESTED;
		return true;
	}

	public boolean markFakePlayerRemovalScheduled()
	{
		if (this.phase == Phase.FAKE_PLAYER_REMOVAL_SCHEDULED)
		{
			return false;
		}
		this.phase = Phase.FAKE_PLAYER_REMOVAL_SCHEDULED;
		return true;
	}

	private void removeClientPlayerListEntries()
	{
		//#if MC >= 1.20.2
		//$$ if (((ServerGamePacketListenerImplWithPossession)this.clientListener).getPossessionState$TISCM().getReconfiguration() != null)
		//$$ {
		//$$ 	// The previous switch already removed both entries. A queued removal would run after the new roster.
		//$$ 	return;
		//$$ }
		//#endif
		//#if MC >= 1.19.3
		//$$ this.clientListener.send(new ClientboundPlayerInfoRemovePacket(List.of(this.originalPlayer.getUUID(), this.fakePlayer.getUUID())));
		//#else
		this.clientListener.send(new ClientboundPlayerInfoPacket(ClientboundPlayerInfoPacket.Action.REMOVE_PLAYER, this.originalPlayer, this.fakePlayer));
		//#endif
	}

	private static void endPlayerActions(ServerPlayer player)
	{
		player.closeContainer();
		player.stopUsingItem();
		//#if MC >= 1.21.2
		//$$ // A fresh LocalPlayer only reports input when it changes from EMPTY.
		//$$ player.setLastClientInput(Input.EMPTY);
		//#endif
		//#if MC >= 1.21
		//$$ // Movement packets for the previous controller no longer update this field.
		//$$ player.setKnownMovement(Vec3.ZERO);
		//#endif
		player.xxa = 0;
		player.zza = 0;
		player.setJumping(false);
		player.setShiftKeyDown(false);
		player.setSprinting(false);
	}
}
