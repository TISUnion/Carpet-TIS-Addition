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

package carpettisaddition.mixins.command.playerattach.ticking;

import carpet.patches.EntityPlayerMPFake;
import carpettisaddition.commands.playerattach.PlayerAttachmentManager;
import carpettisaddition.commands.playerattach.PlayerAttachmentSession;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//#if MC >= 1.21
//$$ import net.minecraft.network.DisconnectionDetails;
//#endif

//#if MC >= 1.16.5
//$$ import org.spongepowered.asm.mixin.injection.Desc;
//#endif

@Mixin(EntityPlayerMPFake.class)
public abstract class EntityPlayerMPFakeMixin
{
	@WrapWithCondition(
			method = "tick",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;resetPosition()V"
			)
	)
	private boolean playerAttach_allowFakePositionReset(ServerGamePacketListenerImpl listener)
	{
		return !PlayerAttachmentManager.getInstance().isClientControlledFakePlayer((ServerPlayer)(Object)this);
	}

	@WrapWithCondition(
			method = "tick",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/server/level/ServerChunkCache;move(Lnet/minecraft/server/level/ServerPlayer;)V"
			)
	)
	private boolean playerAttach_allowFakeTrackingUpdate(ServerChunkCache chunks, ServerPlayer player)
	{
		return !PlayerAttachmentManager.getInstance().isClientControlledFakePlayer(player);
	}

	//#if MC >= 1.17.1 && MC < 1.19.4
	//$$ // The real listener clears the dimension-change flag when the client confirms its teleport.
	//$$ @WrapWithCondition(
	//$$ 		method = "tick",
	//$$ 		at = @At(
	//$$ 				value = "INVOKE",
	//$$ 				target = "Lcarpet/patches/EntityPlayerMPFake;hasChangedDimension()V"
	//$$ 		)
	//$$ )
	//$$ private boolean playerAttach_allowFakeDimensionChangeCompletion(EntityPlayerMPFake player)
	//$$ {
	//$$ 	return !PlayerAttachmentManager.getInstance().isClientControlledFakePlayer(player);
	//$$ }
	//$$
	//#endif
	// Carpet's kill task reads this.connection when it runs, possibly after an attachment.
	// The lambda suffix varies between Carpet builds, and some versions also disconnect directly in kill.
	@WrapWithCondition(
			method = "/^(kill|lambda\\$kill\\$[0-9]+)$/",
			at = @At(
					value = "INVOKE",
					//#if MC >= 1.21
					//$$ target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;onDisconnect(Lnet/minecraft/network/DisconnectionDetails;)V"
					//#else
					target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;onDisconnect(Lnet/minecraft/network/chat/Component;)V"
					//#endif
			)
	)
	private boolean playerAttach_deferQueuedLogout(
			ServerGamePacketListenerImpl listener,
			//#if MC >= 1.21
			//$$ DisconnectionDetails reason
			//#else
			Component reason
			//#endif
	)
	{
		PlayerAttachmentSession session = PlayerAttachmentManager.getInstance().findSessionByConnection(listener);
		if (session != null && session.getFakePlayer() == (Object)this)
		{
			session.scheduleQueuedFakePlayerLogout(reason);
			return false;
		}
		return true;
	}

	@Inject(method = "die", at = @At("HEAD"), cancellable = true)
	private void playerAttach_scheduleDetachBeforeFakePlayerDeath(DamageSource source, CallbackInfo ci)
	{
		if (PlayerAttachmentManager.getInstance().isClientControlledFakePlayer((ServerPlayer)(Object)this))
		{
			EntityPlayerMPFake player = (EntityPlayerMPFake)(Object)this;
			PlayerAttachmentManager.getInstance().scheduleFakePlayerRemovalAfterDetach(player, () -> player.die(source));
			ci.cancel();
		}
	}

	//#if MC >= 1.16.5
	//$$ // Both Carpet kill overloads reach kill(Component) before scheduling logout.
	//$$ @Inject(target = @Desc(value = "kill", args = Component.class), at = @At("HEAD"), cancellable = true, remap = false)
	//#else
	@Inject(method = "kill", at = @At("HEAD"), cancellable = true)
	//#endif
	private void playerAttach_scheduleDetachBeforeFakePlayerRemoval(
			//#if MC >= 1.16.5
			//$$ Component reason,
			//#endif
			CallbackInfo ci
	)
	{
		if (PlayerAttachmentManager.getInstance().isClientControlledFakePlayer((ServerPlayer)(Object)this))
		{
			EntityPlayerMPFake player = (EntityPlayerMPFake)(Object)this;
			//#if MC >= 1.16.5
			//$$ PlayerAttachmentManager.getInstance().scheduleFakePlayerRemovalAfterDetach(player, () -> player.kill(reason));
			//#else
			PlayerAttachmentManager.getInstance().scheduleFakePlayerRemovalAfterDetach(player, player::kill);
			//#endif
			ci.cancel();
		}
	}
}
