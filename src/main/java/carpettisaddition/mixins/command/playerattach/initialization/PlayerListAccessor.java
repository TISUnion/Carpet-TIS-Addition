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

import net.minecraft.server.ServerScoreboard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

//#if MC >= 1.19.4 && MC < 1.20.2 || MC >= 1.16.5 && MC < 1.18.2
//$$ import net.minecraft.core.RegistryAccess;
//$$ import org.spongepowered.asm.mixin.gen.Accessor;
//#endif

@Mixin(PlayerList.class)
public interface PlayerListAccessor
{
	//#if MC >= 1.19.4 && MC < 1.20.2
	//$$ @Accessor("synchronizedRegistries")
	//$$ RegistryAccess.Frozen getSynchronizedRegistries$TISCM();
	//#elseif MC >= 1.16.5 && MC < 1.18.2
	//$$ @Accessor("registryHolder")
	//$$ RegistryAccess.RegistryHolder getRegistryHolder$TISCM();
	//#endif

	@Invoker("updateEntireScoreboard")
	void invokeUpdateEntireScoreboard$TISCM(ServerScoreboard scoreboard, ServerPlayer player);
}
