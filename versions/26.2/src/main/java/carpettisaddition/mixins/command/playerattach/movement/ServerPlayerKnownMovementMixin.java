package carpettisaddition.mixins.command.playerattach.movement;

import carpettisaddition.commands.playerattach.PlayerAttachmentManager;
import com.bawnorton.mixinsquared.TargetHandler;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 *         mc >= 26.2: subproject 26.2                   <--------
 * 1.21 <= mc <  26.2: subproject 1.21.1
 *         mc <  1.21: subproject 1.15.2 (main project)
 */
@Mixin(value = ServerPlayer.class, priority = 1500)
public abstract class ServerPlayerKnownMovementMixin
{
	// Carpet already replaces the client movement field read in both getters.
	@TargetHandler(
			mixin = "carpet.mixins.ServerPlayer_fakeLastMovementMixin",
			name = "bypassClientMovementInfo"
	)
	@ModifyExpressionValue(
			method = "@MixinSquared:Handler",
			at = @At(
					value = "CONSTANT",
					args = "classValue=carpet.patches.EntityPlayerMPFake"
			),
			allow = 1
	)
	private boolean playerAttach_useServerMovement(boolean original)
	{
		return PlayerAttachmentManager.getInstance().usesFakePlayerMovement((ServerPlayer)(Object)this, original);
	}
}
