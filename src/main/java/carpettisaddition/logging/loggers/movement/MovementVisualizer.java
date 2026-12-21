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

package carpettisaddition.logging.loggers.movement;

import carpettisaddition.render.ShapeGroup;
import carpettisaddition.render.shape.BoxShape;
import carpettisaddition.render.shape.LineShape;
import carpettisaddition.render.shape.Shape;
import carpettisaddition.utils.compat.DimensionWrapper;
import com.google.common.collect.Lists;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

class MovementVisualizer
{
	private static final int DURATION = 100;
	private static final double POSITION_TOLERANCE = 1e-12;
	private static final int POSITION_ROUNDING_ULPS = 4;
	private static final double MAX_ARROW_LENGTH = 0.1;
	private static final float LINE_WIDTH = 2.0F;
	private static final float MOVEMENT_LINE_WIDTH = 3.0F;
	private static final int CANDIDATE_COLOR = 0xFF55FFFF;
	private static final int CALCULATED_COLOR = 0xFFFF00FF;
	private static final int END_COLOR = 0x0000FFFF;

	private final int movementColor;
	private final List<Shape> shapes = Lists.newArrayList();

	private MovementVisualizer(MoverType movementType)
	{
		this.movementColor = getMovementColor(movementType);
	}

	public static ShapeGroup createShapeGroup(Vec3 startPos, AABB startBox, List<Vec3> movements, Vec3 endPos, AABB endBox, DimensionWrapper dimension, MoverType movementType)
	{
		MovementVisualizer visualizer = new MovementVisualizer(movementType);
		Vec3 tolerance = new Vec3(
				getCoordinateTolerance(startPos.x, endPos.x, startBox.minX, startBox.maxX, endBox.minX, endBox.maxX),
				getCoordinateTolerance(startPos.y, endPos.y, startBox.minY, startBox.maxY, endBox.minY, endBox.maxY),
				getCoordinateTolerance(startPos.z, endPos.z, startBox.minZ, startBox.maxZ, endBox.minZ, endBox.maxZ)
		);
		for (int i = 0; i < movements.size(); i++)
		{
			Vec3 movement = movements.get(i);
			Vec3 candidatePos = startPos.add(movement);
			if (isSamePosition(candidatePos, endPos, tolerance) || movement.lengthSqr() == 0)
			{
				continue;
			}
			// all candidates start at the original position; they are not successive path segments
			int color = i == movements.size() - 1 ? CALCULATED_COLOR : CANDIDATE_COLOR;
			visualizer.drawBox(startBox.move(movement), color);
			visualizer.drawLine(startPos, candidatePos, color, LINE_WIDTH);
		}
		visualizer.drawArrow(startPos, endPos);
		visualizer.drawBox(endBox, END_COLOR);
		return new ShapeGroup(dimension, DURATION, visualizer.shapes);
	}

	private void drawArrow(Vec3 start, Vec3 end)
	{
		Vec3 movement = end.subtract(start);
		double length = Math.sqrt(movement.lengthSqr());
		if (length == 0)
		{
			return;
		}
		this.drawLine(start, end, this.movementColor, MOVEMENT_LINE_WIDTH);
		// Vec3.normalize() discards very short vectors in older versions
		Vec3 direction = movement.scale(1.0 / length);
		Vec3 reference = Math.abs(direction.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
		double arrowLength = Math.min(length * 0.25, MAX_ARROW_LENGTH);
		Vec3 side = direction.cross(reference).normalize().scale(arrowLength * 0.5);
		Vec3 otherSide = direction.cross(side);
		Vec3 base = end.subtract(direction.scale(arrowLength));
		// two perpendicular V shapes keep the arrow visible from different viewing angles
		this.drawLine(base.add(side), end, this.movementColor, MOVEMENT_LINE_WIDTH);
		this.drawLine(base.subtract(side), end, this.movementColor, MOVEMENT_LINE_WIDTH);
		this.drawLine(base.add(otherSide), end, this.movementColor, MOVEMENT_LINE_WIDTH);
		this.drawLine(base.subtract(otherSide), end, this.movementColor, MOVEMENT_LINE_WIDTH);
	}

	private void drawBox(AABB box, int color)
	{
		this.shapes.add(new BoxShape(box, color, 0, LINE_WIDTH, false, true));
	}

	private void drawLine(Vec3 start, Vec3 end, int color, float lineWidth)
	{
		if (!start.equals(end))
		{
			this.shapes.add(new LineShape(start, end, color, lineWidth, false, true));
		}
	}

	private static double getCoordinateTolerance(double start, double end, double startMin, double startMax, double endMin, double endMax)
	{
		double magnitude = Math.max(Math.abs(start), Math.abs(end));
		magnitude = Math.max(magnitude, Math.max(Math.abs(startMin), Math.abs(startMax)));
		magnitude = Math.max(magnitude, Math.max(Math.abs(endMin), Math.abs(endMax)));
		// account for rounding when the final position is reconstructed from the bounding box
		return Math.max(POSITION_TOLERANCE, Math.ulp(magnitude) * POSITION_ROUNDING_ULPS);
	}

	private static int getMovementColor(MoverType movementType)
	{
		switch (movementType)
		{
			case PLAYER:
				return 0x55FF55FF;
			case PISTON:
				return 0xFFAA00FF;
			case SHULKER_BOX:
				return 0xAA88FFFF;
			case SHULKER:
				return 0x55FFFFFF;
			case SELF:
			default:
				return 0xFFFFFFFF;
		}
	}

	private static boolean isSamePosition(Vec3 first, Vec3 second, Vec3 tolerance)
	{
		return Math.abs(first.x - second.x) <= tolerance.x && Math.abs(first.y - second.y) <= tolerance.y && Math.abs(first.z - second.z) <= tolerance.z;
	}
}

