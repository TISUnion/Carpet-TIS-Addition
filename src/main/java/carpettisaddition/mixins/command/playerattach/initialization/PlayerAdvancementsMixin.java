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

package carpettisaddition.mixins.command.playerattach.initialization;

import carpettisaddition.commands.playerattach.PlayerAttachmentAdvancements;
import net.minecraft.advancements.Advancement;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.Set;

@Mixin(PlayerAdvancements.class)
public abstract class PlayerAdvancementsMixin implements PlayerAttachmentAdvancements
{
	@Shadow @Final private Set<Advancement> visible;
	@Shadow @Final private Set<Advancement> visibilityChanged;
	@Shadow @Final private Set<Advancement> progressChanged;
	@Shadow private boolean isFirstPacket;

	@Shadow public abstract void flushDirty(ServerPlayer player);

	@Override
	public void syncVisibleAdvancements$TISCM(ServerPlayer player)
	{
		// A reset drops the previous player's definitions, including any pending removals.
		this.visibilityChanged.clear();
		this.visibilityChanged.addAll(this.visible);
		this.progressChanged.addAll(this.visible);
		this.isFirstPacket = true;
		this.flushDirty(player);
	}
}
