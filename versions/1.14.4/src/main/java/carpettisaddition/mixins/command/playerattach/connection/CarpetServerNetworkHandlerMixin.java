package carpettisaddition.mixins.command.playerattach.connection;

import carpettisaddition.utils.compat.DummyClass;
import org.spongepowered.asm.mixin.Mixin;

/**
 * mc >= 1.15: subproject 1.15.2 (main project)
 * mc <  1.15: subproject 1.14.4                 <--------
 */
@Mixin(DummyClass.class)
public abstract class CarpetServerNetworkHandlerMixin
{
}
