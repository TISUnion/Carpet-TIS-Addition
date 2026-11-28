package carpettisaddition.mixins.command.playerattach.movement;

import carpettisaddition.commands.playerattach.PlayerAttachmentManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * mc >= 1.21.11: subproject 1.21.11                <--------
 * mc <  1.21.11: subproject 1.15.2 (main project)
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerRidingMixin
{
	// Match Carpet's EntityPlayerMPFake.startRiding when no client handles the passenger packet.
	@Inject(method = "startRiding(Lnet/minecraft/world/entity/Entity;ZZ)Z", at = @At("RETURN"))
	private void playerAttach_faceBoatWithoutClient(Entity vehicle, boolean force, boolean sendEventAndTriggers, CallbackInfoReturnable<Boolean> cir)
	{
		ServerPlayer player = (ServerPlayer)(Object)this;
		if (cir.getReturnValueZ() && vehicle instanceof AbstractBoat && PlayerAttachmentManager.getInstance().isOriginalPlayerOfAttachment(player))
		{
			float yaw = vehicle.getYRot();
			player.yRotO = yaw;
			player.setYRot(yaw);
			player.setYHeadRot(yaw);
		}
	}
}
