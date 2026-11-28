package carpettisaddition.commands.playerattach.connection;

import carpettisaddition.commands.playerattach.packet.PlayerAttachPacketRewriter;
import carpettisaddition.commands.playerattach.PlayerAttachManager;
import carpettisaddition.commands.playerattach.interfaces.ServerGamePacketListenerImplWithPlayerAttach;
import carpettisaddition.commands.playerattach.PlayerAttachSession;

import net.minecraft.network.chat.ChatType;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import net.minecraft.network.protocol.game.ClientboundTabListPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

//#if MC >= 26.1
//$$ import net.minecraft.network.protocol.game.ClientboundLowDiskSpaceWarningPacket;
//#endif

//#if MC >= 1.20.5
//$$ import net.minecraft.network.protocol.game.ClientboundDebugSamplePacket;
//#endif

//#if MC >= 1.19.3
//$$ import net.minecraft.network.protocol.game.ClientboundDisguisedChatPacket;
//$$ import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
//#else
import net.minecraft.network.protocol.game.ClientboundChatPacket;
//#endif

//#if MC >= 1.20.2
//$$ import net.minecraft.network.protocol.common.ClientboundKeepAlivePacket;
//$$ import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
//$$ import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
//#endif

public final class PlayerAttachOutboundFilter
{
	private PlayerAttachOutboundFilter()
	{
	}

	public static boolean suppressFakeAccountMessage(ServerGamePacketListenerImpl game, Packet<?> packet)
	{
		return isAccountMessage(packet) && PlayerAttachManager.getInstance().findSessionByConnection(game) != null;
	}

	public static Packet<?> rewriteForClient(ServerGamePacketListenerImpl game, Packet<?> packet)
	{
		//#if MC >= 1.20.2
		//$$ if (((ServerGamePacketListenerImplWithPlayerAttach)game).getPlayerAttachState$TISCM().getReconfiguration() != null)
		//$$ {
		//$$ 	return packet;
		//$$ }
		//#endif
		PlayerAttachSession session = PlayerAttachManager.getInstance().findSessionByConnection(game);
		return session == null ? packet : PlayerAttachPacketRewriter.rewriteForClient(packet, session);
	}

	public static boolean forwardFromDetachedPlayer(Packet<?> packet)
	{
		return isAccountMessage(packet) || packet instanceof ClientboundCommandsPacket;
	}

	//#if MC >= 1.20.5
	//$$ public static boolean sendThroughGameListener(Packet<?> packet)
	//$$ {
	//$$ 	return packet instanceof ClientboundDebugSamplePacket;
	//$$ }
	//#endif

	//#if MC >= 1.20.2
	//$$ public enum ConfigurationDelivery
	//$$ {
	//$$ 	SEND, DEFER_PLAYER_LIST, DEFER_ACCOUNT, DISCARD
	//$$ }
	//$$
	//$$ public static ConfigurationDelivery duringConfiguration(Packet<?> packet)
	//$$ {
	//$$ 	if (packet instanceof ClientboundKeepAlivePacket)
	//$$ 	{
	//$$ 		return ConfigurationDelivery.SEND;
	//$$ 	}
	//$$ 	if (packet instanceof ClientboundPlayerInfoUpdatePacket || packet instanceof ClientboundPlayerInfoRemovePacket)
	//$$ 	{
	//$$ 		return ConfigurationDelivery.DEFER_PLAYER_LIST;
	//$$ 	}
	//$$ 	return isAccountMessage(packet) ? ConfigurationDelivery.DEFER_ACCOUNT : ConfigurationDelivery.DISCARD;
	//$$ }
	//#endif

	private static boolean isAccountMessage(Packet<?> packet)
	{
		return packet instanceof ClientboundTabListPacket
				//#if MC >= 26.1
				//$$ || packet instanceof ClientboundLowDiskSpaceWarningPacket
				//#endif
				//#if MC >= 1.19.3
				//$$ || packet instanceof ClientboundDisguisedChatPacket || packet instanceof ClientboundSystemChatPacket && !((ClientboundSystemChatPacket)packet).overlay();
				//#else
				|| packet instanceof ClientboundChatPacket && ((ClientboundChatPacket)packet).getType() != ChatType.GAME_INFO;
				//#endif
	}
}
