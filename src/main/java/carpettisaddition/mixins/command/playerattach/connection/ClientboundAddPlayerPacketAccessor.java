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

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.UUID;

//#if MC >= 1.20.2
//$$ import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
//#else
import net.minecraft.network.protocol.game.ClientboundAddPlayerPacket;
//#endif

//#if MC >= 1.17.1
//$$ import org.spongepowered.asm.mixin.Mutable;
//#endif

//#if MC >= 1.20.2
//$$ @Mixin(ClientboundAddEntityPacket.class)
//#else
@Mixin(ClientboundAddPlayerPacket.class)
//#endif
public interface ClientboundAddPlayerPacketAccessor
{
	//#if MC >= 1.20.2
	//$$ @Accessor("uuid")
	//#else
	@Accessor("playerId")
	//#endif
	UUID getPlayerId$TISCM();

	//#if MC >= 1.17.1
	//$$ @Mutable
	//#endif
	//#if MC >= 1.20.2
	//$$ @Accessor("uuid")
	//#else
	@Accessor("playerId")
	//#endif
	void setPlayerId$TISCM(UUID uuid);
}
