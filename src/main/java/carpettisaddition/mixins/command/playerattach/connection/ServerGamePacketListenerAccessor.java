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

import net.minecraft.network.Connection;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

//#if MC < 1.17.1
import it.unimi.dsi.fastutil.ints.Int2ShortMap;
//#endif

@Mixin(ServerGamePacketListenerImpl.class)
public interface ServerGamePacketListenerAccessor
{
	@Accessor("connection")
	Connection getConnection$TISCM();

	@Accessor("awaitingPositionFromClient")
	void setAwaitingPositionFromClient$TISCM(Vec3 position);

	@Accessor("clientIsFloating")
	void setClientIsFloating$TISCM(boolean floating);

	@Accessor("aboveGroundTickCount")
	void setAboveGroundTickCount$TISCM(int ticks);

	@Accessor("clientVehicleIsFloating")
	void setClientVehicleIsFloating$TISCM(boolean floating);

	@Accessor("aboveGroundVehicleTickCount")
	void setAboveGroundVehicleTickCount$TISCM(int ticks);

	@Accessor("lastVehicle")
	void setLastVehicle$TISCM(Entity entity);

	//#if MC < 1.17.1
	@Accessor("expectedAcks")
	Int2ShortMap getExpectedAcks$TISCM();
	//#endif
}
