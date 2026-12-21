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
import net.minecraft.world.phys.Vec3;

public final class LineShape extends Shape
{
	public static final String ID = "line";

	public final Vec3 from;
	public final Vec3 to;
	public final int color;
	public final float lineWidth;

	public LineShape(Vec3 from, Vec3 to, int color, float lineWidth, boolean seeThrough, boolean precise)
	{
		super(ID, seeThrough, precise);
		this.from = from;
		this.to = to;
		this.color = color;
		this.lineWidth = lineWidth;
	}

	@Override
	protected void writeNbt(CompoundTag nbt, Level world)
	{
		nbt.put("from", NbtUtils.vec3ToNbt(this.from));
		nbt.put("to", NbtUtils.vec3ToNbt(this.to));
		nbt.putInt("color", this.color);
		nbt.putFloat("width", this.lineWidth);
	}

	public static LineShape readNbt(CompoundTag nbt, boolean seeThrough, boolean precise, Level world)
	{
		Vec3 from = NbtUtils.getVec3(nbt, "from");
		Vec3 to = NbtUtils.getVec3(nbt, "to");
		int color = NbtUtils.getIntOrZero(nbt, "color");
		float lineWidth = NbtUtils.getFloatOrZero(nbt, "width");
		return new LineShape(from, to, color, lineWidth, seeThrough, precise);
	}
}
