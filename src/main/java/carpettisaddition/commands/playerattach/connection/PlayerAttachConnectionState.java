package carpettisaddition.commands.playerattach.connection;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

//#if MC >= 1.16.4 && MC < 1.19.1
//$$ import carpettisaddition.commands.playerattach.PlayerAttachManager;
//#endif

//#if MC >= 1.20.2
//$$ import org.jetbrains.annotations.Nullable;
//#endif

public final class PlayerAttachConnectionState
{
	private volatile boolean clientSwitchPending;
	//#if MC >= 1.16.4
	//$$ private volatile int clientSwitchSeq;
	//#endif
	//#if MC >= 1.16.4 && MC < 1.19.1
	//$$ private volatile ServerPlayer textFilterAccount;
	//#endif

	//#if MC >= 1.20.2
	//$$ @Nullable private volatile PlayerAttachReconfiguration reconfiguration;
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
		//$$ if (PlayerAttachManager.getInstance().findSessionByConnection(listener) == null)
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
	//$$ public PlayerAttachReconfiguration getReconfiguration()
	//$$ {
	//$$ 	return this.reconfiguration;
	//$$ }
	//$$
	//$$ public void setReconfiguration(@Nullable PlayerAttachReconfiguration reconfiguration)
	//$$ {
	//$$ 	this.reconfiguration = reconfiguration;
	//$$ }
	//#endif
}
