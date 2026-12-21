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

package carpettisaddition.render.shape;

import carpettisaddition.utils.NbtUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public final class BoxShape extends Shape
{
	public static final String ID = "box";

	public final AABB box;
	public final int lineColor;
	public final int fillColor;
	public final float lineWidth;

	public BoxShape(AABB box, int lineColor, int fillColor, float lineWidth, boolean seeThrough, boolean precise)
	{
		super(ID, seeThrough, precise);
		this.box = box;
		this.lineColor = lineColor;
		this.fillColor = fillColor;
		this.lineWidth = lineWidth;
	}

	@Override
	protected void writeNbt(CompoundTag nbt, Level world)
	{
		nbt.put("min", NbtUtils.vec3ToNbt(this.box.minX, this.box.minY, this.box.minZ));
		nbt.put("max", NbtUtils.vec3ToNbt(this.box.maxX, this.box.maxY, this.box.maxZ));
		nbt.putInt("color", this.lineColor);
		nbt.putInt("fill", this.fillColor);
		nbt.putFloat("width", this.lineWidth);
	}

	public static BoxShape readNbt(CompoundTag nbt, boolean seeThrough, boolean precise, Level world)
	{
		AABB box = new AABB(NbtUtils.getVec3(nbt, "min"), NbtUtils.getVec3(nbt, "max"));
		int lineColor = NbtUtils.getIntOrZero(nbt, "color");
		int fillColor = NbtUtils.getIntOrZero(nbt, "fill");
		float lineWidth = NbtUtils.getFloatOrZero(nbt, "width");
		return new BoxShape(box, lineColor, fillColor, lineWidth, seeThrough, precise);
	}
}
