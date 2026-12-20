/*
 * This file is part of the Carpet TIS Addition project, licensed under the
 * GNU Lesser General Public License v3.0
 *
 * Copyright (C) 2023  Fallen_Breath and contributors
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

package carpettisaddition.utils;

import com.google.common.collect.Lists;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Objects;

public class NbtUtils
{
	// ============= Element Accessors =============

	public static String getStringOrEmpty(CompoundTag nbt, String key)
	{
		//#if MC >= 12105
		//$$ return nbt.getStringOr(key, "");
		//#else
		return nbt.getString(key);
		//#endif
	}

	public static int getIntOrZero(CompoundTag nbt, String key)
	{
		//#if MC >= 12105
		//$$ return nbt.getIntOr(key, 0);
		//#else
		return nbt.getInt(key);
		//#endif
	}

	public static long getLongOrZero(CompoundTag nbt, String key)
	{
		//#if MC >= 12105
		//$$ return nbt.getLongOr(key, 0);
		//#else
		return nbt.getLong(key);
		//#endif
	}

	public static float getFloatOrZero(CompoundTag nbt, String key)
	{
		//#if MC >= 12105
		//$$ return nbt.getFloatOr(key, 0);
		//#else
		return nbt.getFloat(key);
		//#endif
	}

	public static double getDoubleOrZero(ListTag list, int index)
	{
		//#if MC >= 12105
		//$$ return list.getDoubleOr(index, 0);
		//#else
		return list.getDouble(index);
		//#endif
	}

	public static boolean getBooleanOrFalse(CompoundTag nbt, String key)
	{
		//#if MC >= 12105
		//$$ return nbt.getBooleanOr(key, false);
		//#else
		return nbt.getBoolean(key);
		//#endif
	}

	public static CompoundTag getNbtOrEmpty(CompoundTag nbt, String key)
	{
		//#if MC >= 12105
		//$$ return nbt.getCompound(key).orElseGet(CompoundTag::new);
		//#else
		return nbt.getCompound(key);
		//#endif
	}

	public static ListTag getList(CompoundTag nbt, String key)
	{
		return Objects.requireNonNull((ListTag)nbt.get(key));
	}

	// ============= Conversion Utils =============

	private static DoubleTag createDoubleTag(double value)
	{
		//#if MC >= 11500
		return DoubleTag.valueOf(value);
		//#else
		//$$ return new DoubleTag(value);
		//#endif
	}

	public static ListTag vec3ToNbt(Vec3 pos)
	{
		return vec3ToNbt(pos.x, pos.y, pos.z);
	}

	public static ListTag vec3ToNbt(double x, double y, double z)
	{
		ListTag list = new ListTag();
		list.add(createDoubleTag(x));
		list.add(createDoubleTag(y));
		list.add(createDoubleTag(z));
		return list;
	}

	public static Vec3 getVec3(CompoundTag nbt, String key)
	{
		ListTag list = getList(nbt, key);
		return new Vec3(getDoubleOrZero(list, 0), getDoubleOrZero(list, 1), getDoubleOrZero(list, 2));
	}

	public static CompoundTag stringList2Nbt(List<String> list)
	{
		CompoundTag nbt = new CompoundTag();
		nbt.putInt("length", list.size());
		for (int i = 0; i < list.size(); i++)
		{
			nbt.putString(String.valueOf(i), list.get(i));
		}
		return nbt;
	}

	public static List<String> nbt2StringList(CompoundTag nbt)
	{
		List<String> list = Lists.newArrayList();
		int length = getIntOrZero(nbt, "length");
		for (int i = 0; i < length; i++)
		{
			list.add(getStringOrEmpty(nbt, String.valueOf(i)));
		}
		return list;
	}
}
