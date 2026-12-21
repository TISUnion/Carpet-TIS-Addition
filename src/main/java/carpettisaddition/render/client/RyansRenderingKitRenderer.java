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

package carpettisaddition.render.client;

import carpettisaddition.render.ShapeGroup;
import carpettisaddition.render.shape.BoxShape;
import carpettisaddition.render.shape.LineShape;
import carpettisaddition.render.shape.Shape;
import carpettisaddition.render.shape.TextShape;
import com.google.common.collect.Lists;
import ml.mypals.ryansrenderingkit.builders.shapeBuilders.ShapeGenerator;
import ml.mypals.ryansrenderingkit.shape.RenderHint;
import ml.mypals.ryansrenderingkit.shape.minecraftBuiltIn.TextShape.BillBoardMode;
import ml.mypals.ryansrenderingkit.shapeManagers.ShapeHandle;
import ml.mypals.ryansrenderingkit.shapeManagers.ShapeRegistry;
import net.minecraft.world.phys.Vec3;

import java.awt.Color;
import java.util.List;

public class RyansRenderingKitRenderer
{
	public static final boolean IS_DUMMY = false;

	private final List<ShapeHandle> handles = Lists.newArrayList();

	public void render(ShapeGroup group)
	{
		for (Shape shape : group.shapes)
		{
			if (shape instanceof BoxShape)
			{
				this.renderBox((BoxShape)shape);
			}
			else if (shape instanceof LineShape)
			{
				this.renderLine((LineShape)shape);
			}
			else if (shape instanceof TextShape)
			{
				this.renderText((TextShape)shape);
			}
		}
	}

	public void clear()
	{
		this.handles.forEach(ShapeHandle::remove);
		this.handles.clear();
	}

	private void addShape(ml.mypals.ryansrenderingkit.shape.Shape shape)
	{
		this.handles.add(ShapeRegistry.add(shape));
	}

	private void renderBox(BoxShape shape)
	{
		Vec3 min = new Vec3(shape.box.minX, shape.box.minY, shape.box.minZ);
		Vec3 max = new Vec3(shape.box.maxX, shape.box.maxY, shape.box.maxZ);
		if ((shape.lineColor & 0xFF) != 0)
		{
			this.addShape(ShapeGenerator.generateBoxWireframe().
					aabb(min, max).
					color(toColor(shape.lineColor)).
					edgeWidth(shape.lineWidth).
					seeThrough(shape.seeThrough).
					build(RenderHint.DYNAMIC)
			);
		}
		if ((shape.fillColor & 0xFF) != 0)
		{
			this.addShape(ShapeGenerator.generateBoxFace().
					aabb(min, max).
					color(toColor(shape.fillColor)).
					seeThrough(shape.seeThrough).
					build(RenderHint.DYNAMIC)
			);
		}
	}

	private void renderLine(LineShape shape)
	{
		this.addShape(ShapeGenerator.generateLine().
				start(shape.from).
				end(shape.to).
				color(toColor(shape.color)).
				lineWidth(shape.lineWidth).
				seeThrough(shape.seeThrough).
				build(RenderHint.DYNAMIC)
		);
	}

	private void renderText(TextShape shape)
	{
		ml.mypals.ryansrenderingkit.shape.minecraftBuiltIn.TextShape text = ShapeGenerator.generateText().
				pos(shape.pos).
				texts(shape.getText()).
				billBoardMode(BillBoardMode.ALL).
				seeThrough(shape.seeThrough).
				build();
		text.forceSetLocalScale(new Vec3(shape.scale, shape.scale, shape.scale));
		this.addShape(text);
	}

	private static Color toColor(int rgba)
	{
		return new Color(Integer.rotateRight(rgba, 8), true);
	}
}
