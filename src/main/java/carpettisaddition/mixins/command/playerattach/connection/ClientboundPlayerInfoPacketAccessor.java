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

package carpettisaddition.mixins.command.playerattach.connection;

import net.minecraft.network.protocol.game.ClientboundPlayerInfoPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/**
 * mc <  1.19.4: subproject 1.15.2 (main project)  <--------
 * mc >= 1.19.4: subproject 1.19.4
 */
@Mixin(ClientboundPlayerInfoPacket.class)
public interface ClientboundPlayerInfoPacketAccessor
{
	@Accessor("action")
	ClientboundPlayerInfoPacket.Action getAction$TISCM();

	//#if MC < 1.17.1
	@Accessor("action")
	void setAction$TISCM(ClientboundPlayerInfoPacket.Action action);
	//#endif

	@Accessor("entries")
	List<ClientboundPlayerInfoPacket.PlayerUpdate> getEntries$TISCM();
}
