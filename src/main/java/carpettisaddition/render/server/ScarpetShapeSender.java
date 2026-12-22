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

package carpettisaddition.render.server;

import carpet.script.utils.ShapeDispatcher;
import carpet.script.value.NumericValue;
import carpettisaddition.helpers.carpet.shape.ShapeHolder;
import carpettisaddition.helpers.carpet.shape.ShapeUtil;
import carpettisaddition.render.ShapeGroup;
import carpettisaddition.render.shape.BoxShape;
import carpettisaddition.render.shape.LineShape;
import carpettisaddition.render.shape.Shape;
import carpettisaddition.render.shape.TextShape;
import carpettisaddition.utils.compat.DimensionWrapper;
import com.google.common.collect.Lists;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.List;

//#if MC < 26.4
import carpet.script.value.StringValue;
import carpettisaddition.helpers.carpet.shape.ScarpetDisplayedTextHack;
//#endif

//#if MC < 1.17 || MC >= 26.4
import carpet.script.value.Value;
//#endif

//#if MC < 1.17
import org.apache.commons.lang3.tuple.Pair;

import java.util.Map;
//#endif

public class ScarpetShapeSender
{
	public static void send(List<ServerPlayer> players, Iterable<ShapeGroup> groups, boolean add)
	{
		List<
				//#if MC >= 1.17
				//$$ ShapeDispatcher.ShapeWithConfig
				//#else
				Pair<ShapeDispatcher.ExpiringShape, Map<String, Value>>
				//#endif
				> shapeData = Lists.newArrayList();
		for (ShapeGroup group : groups)
		{
			if (!add && group.key == null)
			{
				continue;
			}
			for (Shape shape : group.shapes)
			{
				ShapeHolder<?> holder;
				if (shape instanceof BoxShape)
				{
					holder = convertBox((BoxShape)shape, group.dimension);
				}
				else if (shape instanceof LineShape)
				{
					holder = convertLine((LineShape)shape, group.dimension);
				}
				else if (shape instanceof TextShape)
				{
					holder = convertText((TextShape)shape, group.dimension);
				}
				else
				{
					continue;
				}

				//#if MC >= 26.4
				//$$ if (shape.seeThrough)
				//$$ {
				//$$ 	holder.setValue("seethrough", Value.TRUE);
				//$$ }
				//#endif
				holder.setDuration(group.durationTicks).setPrecise(shape.precise);
				shapeData.add(holder.toPair(add));
			}
		}
		if (!shapeData.isEmpty())
		{
			ShapeDispatcher.sendShape(players, shapeData
					//#if MC >= 1.20.5
					//$$ , players.get(0).registryAccess()
					//#endif
			);
		}
	}

	private static ShapeHolder<?> convertBox(BoxShape shape, DimensionWrapper dimension)
	{
		Vec3 min = new Vec3(shape.box.minX, shape.box.minY, shape.box.minZ);
		Vec3 max = new Vec3(shape.box.maxX, shape.box.maxY, shape.box.maxZ);
		ShapeHolder<?> box = ShapeUtil.createBox(min, max, dimension, Integer.toUnsignedLong(shape.lineColor));
		box.setValue("line", new NumericValue(shape.lineWidth));
		box.setValue("fill", new NumericValue(Integer.toUnsignedLong(shape.fillColor)));
		return box;
	}

	private static ShapeHolder<?> convertLine(LineShape shape, DimensionWrapper dimension)
	{
		ShapeHolder<?> line = ShapeUtil.createLine(shape.from, shape.to, dimension, Integer.toUnsignedLong(shape.color));
		line.setValue("line", new NumericValue(shape.lineWidth));
		return line;
	}

	private static ShapeHolder<?> convertText(TextShape shape, DimensionWrapper dimension)
	{
		ShapeHolder<?> label = ShapeUtil.createLabel(shape.getText(), shape.pos, dimension, null);

		//#if MC < 26.4
		if (shape.seeThrough)
		{
			label.setValue("align", new StringValue(ScarpetDisplayedTextHack.MICRO_TIMING_TEXT_MAGIC_STRING));
		}
		//#endif

		int size = Math.max(1, Math.round(shape.scale * 400.0F / 64.0F));
		label.setValue("size", new NumericValue(size));
		return label;
	}
}
