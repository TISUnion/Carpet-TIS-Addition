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

package carpettisaddition.commands.playerattach.connection;

import carpettisaddition.commands.playerattach.PlayerAttachManager;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundBlockEntityTagQuery;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundEditBookPacket;
import net.minecraft.network.protocol.game.ServerboundEntityTagQuery;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ServerboundPaddleBoatPacket;
import net.minecraft.network.protocol.game.ServerboundPlaceRecipePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerAbilitiesPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundRenameItemPacket;
import net.minecraft.network.protocol.game.ServerboundSeenAdvancementsPacket;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.network.protocol.game.ServerboundSetBeaconPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundSetCommandBlockPacket;
import net.minecraft.network.protocol.game.ServerboundSetCommandMinecartPacket;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.network.protocol.game.ServerboundSetJigsawBlockPacket;
import net.minecraft.network.protocol.game.ServerboundSetStructureBlockPacket;
import net.minecraft.network.protocol.game.ServerboundSignUpdatePacket;
import net.minecraft.network.protocol.game.ServerboundTeleportToEntityPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

//#if MC >= 26.3
//$$ import net.minecraft.network.protocol.game.ServerboundPunchPacket;
//#else
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
//#endif

//#if MC >= 26.1
//$$ import net.minecraft.network.protocol.game.ServerboundAttackPacket;
//#endif

//#if MC >= 26.2
//$$ import net.minecraft.network.protocol.game.ServerboundSpectatorActionPacket;
//#elseif MC >= 26.1
//$$ import net.minecraft.network.protocol.game.ServerboundSpectateEntityPacket;
//#endif

//#if MC >= 1.21.6
//$$ import net.minecraft.network.protocol.game.ServerboundChangeGameModePacket;
//#endif

//#if MC >= 1.21.5
//$$ import net.minecraft.network.protocol.game.ServerboundSetTestBlockPacket;
//$$ import net.minecraft.network.protocol.game.ServerboundTestInstanceBlockActionPacket;
//#endif

//#if MC >= 1.21.4
//$$ import carpettisaddition.commands.playerattach.interfaces.ServerGamePacketListenerImplWithPlayerAttach;
//$$ import net.minecraft.network.protocol.game.ServerboundPickItemFromBlockPacket;
//$$ import net.minecraft.network.protocol.game.ServerboundPickItemFromEntityPacket;
//$$ import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
//#else
import net.minecraft.network.protocol.game.ServerboundPickItemPacket;
//#endif

//#if MC >= 1.21.2
//$$ import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
//$$ import net.minecraft.network.protocol.game.ServerboundSelectBundleItemPacket;
//#endif

//#if MC >= 1.20.3
//$$ import net.minecraft.network.protocol.game.ServerboundContainerSlotStateChangedPacket;
//#endif

//#if MC < 1.17.1
import net.minecraft.network.protocol.game.ServerboundContainerAckPacket;
//#endif

//#if MC >= 1.16.5
//$$ import net.minecraft.network.protocol.game.ServerboundJigsawGeneratePacket;
//$$ import net.minecraft.network.protocol.game.ServerboundRecipeBookChangeSettingsPacket;
//$$ import net.minecraft.network.protocol.game.ServerboundRecipeBookSeenRecipePacket;
//#else
import net.minecraft.network.protocol.game.ServerboundRecipeBookUpdatePacket;
//#endif

public final class PlayerAttachInboundFilter
{
	private PlayerAttachInboundFilter()
	{
	}

	public static boolean allowPacketHandling(Packet<?> packet, PacketListener listener)
	{
		if (listener instanceof ServerGamePacketListenerImpl && PlayerAttachManager.getInstance().isClientSwitchPending((ServerGamePacketListenerImpl)listener))
		{
			//#if MC >= 1.21.4
			//$$ if (packet instanceof ServerboundPlayerLoadedPacket)
			//$$ {
			//$$ 	// A load notification belongs to the new world only after configuration finishes.
			//$$ 	return ((ServerGamePacketListenerImplWithPlayerAttach)listener).getPlayerAttachState$TISCM().getReconfiguration() == null;
			//$$ }
			//#endif
			return !requiresCurrentPlayer(packet);
		}
		return true;
	}

	private static boolean requiresCurrentPlayer(Packet<?> packet)
	{
		return packet instanceof ServerboundMovePlayerPacket || packet instanceof ServerboundMoveVehiclePacket
				|| packet instanceof ServerboundPlayerInputPacket || packet instanceof ServerboundPlayerCommandPacket
				|| packet instanceof ServerboundPaddleBoatPacket || packet instanceof ServerboundPlayerAbilitiesPacket
				|| packet instanceof ServerboundPlayerActionPacket || packet instanceof ServerboundInteractPacket
				//#if MC >= 26.1
				//$$ || packet instanceof ServerboundAttackPacket
				//#endif
				//#if MC >= 26.2
				//$$ || packet instanceof ServerboundSpectatorActionPacket
				//#elseif MC >= 26.1
				//$$ || packet instanceof ServerboundSpectateEntityPacket
				//#endif
				|| packet instanceof ServerboundUseItemOnPacket || packet instanceof ServerboundUseItemPacket
				//#if MC >= 26.3
				//$$ || packet instanceof ServerboundPunchPacket
				//#else
				|| packet instanceof ServerboundSwingPacket
				//#endif
				|| packet instanceof ServerboundSetCarriedItemPacket
				//#if MC >= 1.21.4
				//$$ || packet instanceof ServerboundPickItemFromBlockPacket || packet instanceof ServerboundPickItemFromEntityPacket
				//#else
				|| packet instanceof ServerboundPickItemPacket
				//#endif
				|| packet instanceof ServerboundContainerClickPacket || packet instanceof ServerboundContainerButtonClickPacket
				|| packet instanceof ServerboundContainerClosePacket
				//#if MC >= 1.21.2
				//$$ || packet instanceof ServerboundSelectBundleItemPacket || packet instanceof ServerboundClientTickEndPacket
				//#endif
				//#if MC >= 1.20.3
				//$$ || packet instanceof ServerboundContainerSlotStateChangedPacket
				//#endif
				//#if MC < 1.17.1
				|| packet instanceof ServerboundContainerAckPacket
				//#endif
				//#if MC >= 1.21.6
				//$$ || packet instanceof ServerboundChangeGameModePacket
				//#endif
				|| packet instanceof ServerboundSetCreativeModeSlotPacket || packet instanceof ServerboundPlaceRecipePacket
				//#if MC >= 1.16.5
				//$$ || packet instanceof ServerboundRecipeBookChangeSettingsPacket || packet instanceof ServerboundRecipeBookSeenRecipePacket
				//$$ || packet instanceof ServerboundJigsawGeneratePacket
				//#else
				|| packet instanceof ServerboundRecipeBookUpdatePacket
				//#endif
				|| packet instanceof ServerboundSeenAdvancementsPacket || packet instanceof ServerboundRenameItemPacket
				|| packet instanceof ServerboundSelectTradePacket || packet instanceof ServerboundSetBeaconPacket
				|| packet instanceof ServerboundEditBookPacket || packet instanceof ServerboundSignUpdatePacket
				|| packet instanceof ServerboundSetCommandBlockPacket || packet instanceof ServerboundSetCommandMinecartPacket
				|| packet instanceof ServerboundSetJigsawBlockPacket || packet instanceof ServerboundSetStructureBlockPacket
				//#if MC >= 1.21.5
				//$$ || packet instanceof ServerboundSetTestBlockPacket || packet instanceof ServerboundTestInstanceBlockActionPacket
				//#endif
				|| packet instanceof ServerboundEntityTagQuery || packet instanceof ServerboundBlockEntityTagQuery
				|| packet instanceof ServerboundTeleportToEntityPacket
				|| packet instanceof ServerboundClientCommandPacket && ((ServerboundClientCommandPacket)packet).getAction() == ServerboundClientCommandPacket.Action.PERFORM_RESPAWN;
	}
}
