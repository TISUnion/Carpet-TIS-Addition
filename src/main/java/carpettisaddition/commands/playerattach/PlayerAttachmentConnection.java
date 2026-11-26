package carpettisaddition.commands.playerattach;

import net.minecraft.server.level.ServerPlayer;

public interface PlayerAttachmentConnection
{
	void beginClientSwitch$TISCM(ServerPlayer account);

	void finishClientSwitch$TISCM();

	boolean isClientSwitchPending$TISCM();
}
