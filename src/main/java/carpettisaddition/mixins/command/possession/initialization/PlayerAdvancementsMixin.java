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

package carpettisaddition.mixins.command.possession.initialization;

import carpettisaddition.commands.possession.interfaces.PlayerAdvancementsWithFullResync;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.Set;

//#if MC >= 1.20.2
//$$ import net.minecraft.advancements.AdvancementHolder;
//#else
import net.minecraft.advancements.Advancement;
//#endif

//#if MC >= 1.19.4 && MC < 1.20.2
//$$ import net.minecraft.network.protocol.game.ClientboundUpdateAdvancementsPacket;

//$$ import java.util.Collections;
//#endif

@Mixin(PlayerAdvancements.class)
public abstract class PlayerAdvancementsMixin implements PlayerAdvancementsWithFullResync
{
	//#if MC >= 1.20.2
	//$$ @Shadow @Final private Set<AdvancementHolder> visible;
	//#else
	@Shadow @Final private Set<Advancement> visible;
	//#endif

	//#if MC >= 1.19.4 && MC < 1.20.2
	//$$ @Shadow @Final private Set<Advancement> rootsToUpdate;
	//#endif
	//#if MC < 1.19.4
	@Shadow @Final private Set<Advancement> visibilityChanged;
	//#endif
	//#if MC < 1.20.2
	@Shadow @Final private Set<Advancement> progressChanged;
	//#endif

	@Shadow private boolean isFirstPacket;

	//#if MC >= 1.20.2
	//$$ @Shadow protected abstract void markForVisibilityUpdate(AdvancementHolder advancement);
	//#endif

	//#if MC >= 1.21.5
	//$$ @Shadow public abstract void flushDirty(ServerPlayer player, boolean showAdvancements);
	//#else
	@Shadow public abstract void flushDirty(ServerPlayer player);
	//#endif

	@Override
	public void syncVisibleAdvancements$TISCM(ServerPlayer player)
	{
		// a reset drops the previous player's definitions, including any pending removals
		//#if MC >= 1.20.2
		//$$ this.visible.forEach(this::markForVisibilityUpdate);
		//#elseif MC >= 1.19.4
		//$$ for (Advancement advancement : this.visible)
		//$$ {
		//$$ 	this.rootsToUpdate.add(advancement.getRoot());
		//$$ }
		//#else
		this.visibilityChanged.clear();
		this.visibilityChanged.addAll(this.visible);
		this.progressChanged.addAll(this.visible);
		//#endif
		//#if MC >= 1.19.4
		//$$ this.visible.clear();
		//#endif

		this.isFirstPacket = true;
		//#if MC >= 1.19.4 && MC < 1.20.2
		//$$ // flushDirty omits empty updates, but the client still needs to clear the previous player's advancements
		//$$ player.connection.send(new ClientboundUpdateAdvancementsPacket(true, Collections.emptySet(), Collections.emptySet(), Collections.emptyMap()));
		//#endif
		//#if MC >= 1.21.5
		//$$ this.flushDirty(player, false);
		//#else
		this.flushDirty(player);
		//#endif
	}
}
