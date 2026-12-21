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
import com.google.common.collect.ImmutableMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.Objects;

public abstract class Shape
{
	@FunctionalInterface
	private interface Reader
	{
		Shape read(CompoundTag nbt, boolean seeThrough, boolean precise, Level world);
	}

	private static final Map<String, Reader> READERS = ImmutableMap.<String, Reader>builder().
			put(BoxShape.ID, BoxShape::readNbt).
			put(LineShape.ID, LineShape::readNbt).
			put(TextShape.ID, TextShape::readNbt).
			build();

	private final String type;
	public final boolean seeThrough;
	public final boolean precise;  // avoid position offsets when supported

	protected Shape(String type, boolean seeThrough, boolean precise)
	{
		this.type = type;
		this.seeThrough = seeThrough;
		this.precise = precise;
	}

	public final CompoundTag toNbt(Level world)
	{
		CompoundTag nbt = new CompoundTag();
		nbt.putString("type", this.type);
		nbt.putBoolean("see_through", this.seeThrough);
		nbt.putBoolean("precise", this.precise);
		this.writeNbt(nbt, world);
		return nbt;
	}

	protected abstract void writeNbt(CompoundTag nbt, Level world);

	public static Shape fromNbt(CompoundTag nbt, Level world)
	{
		String type = NbtUtils.getStringOrEmpty(nbt, "type");
		Reader reader = Objects.requireNonNull(READERS.get(type), type);
		boolean seeThrough = NbtUtils.getBooleanOrFalse(nbt, "see_through");
		boolean precise = NbtUtils.getBooleanOrFalse(nbt, "precise");
		return reader.read(nbt, seeThrough, precise, world);
	}
}
