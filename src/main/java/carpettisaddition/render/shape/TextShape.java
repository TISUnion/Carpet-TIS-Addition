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

import carpettisaddition.utils.Messenger;
import carpettisaddition.utils.NbtUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.BaseComponent;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class TextShape extends Shape
{
	public static final String ID = "text";

	public final Vec3 pos;
	private final BaseComponent text;
	public final float scale;  // 1 font pixel = scale / 64 blocks

	public TextShape(Vec3 pos, BaseComponent text, float scale, boolean seeThrough, boolean precise)
	{
		super(ID, seeThrough, precise);
		this.pos = pos;
		this.text = Messenger.copy(text);
		this.scale = scale;
	}

	public BaseComponent getText()
	{
		return Messenger.copy(this.text);
	}

	@Override
	protected void writeNbt(CompoundTag nbt, Level world)
	{
		nbt.put("pos", NbtUtils.vec3ToNbt(this.pos));
		nbt.putString("text", Messenger.toJson(this.text, world));
		nbt.putFloat("scale", this.scale);
	}

	public static TextShape readNbt(CompoundTag nbt, boolean seeThrough, boolean precise, Level world)
	{
		Vec3 pos = NbtUtils.getVec3(nbt, "pos");
		BaseComponent text = Messenger.fromJson(NbtUtils.getStringOrEmpty(nbt, "text"), world);
		float scale = NbtUtils.getFloatOrZero(nbt, "scale");
		return new TextShape(pos, text, scale, seeThrough, precise);
	}
}
