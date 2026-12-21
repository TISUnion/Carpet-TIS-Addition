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

package carpettisaddition.logging.loggers.microtiming.marker;

import carpettisaddition.logging.loggers.microtiming.MicroTimingLogger;
import carpettisaddition.logging.loggers.microtiming.utils.MicroTimingUtil;
import carpettisaddition.render.ShapeGroup;
import carpettisaddition.render.shape.BoxShape;
import carpettisaddition.render.shape.Shape;
import carpettisaddition.render.shape.TextShape;
import carpettisaddition.utils.ColorUtils;
import carpettisaddition.utils.Messenger;
import carpettisaddition.utils.TextUtils;
import carpettisaddition.utils.compat.DimensionWrapper;
import com.google.common.collect.ImmutableList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.BaseComponent;
import net.minecraft.world.item.DyeColor;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

public class MicroTimingMarker
{
	public static final int MARKER_SYNC_INTERVAL = 5 * 20;  // 5sec
	public static final int MARKER_RENDER_DURATION = Integer.MAX_VALUE;

	private final ServerLevel serverWorld;
	private final BlockPos blockPos;
	public final DyeColor color;
	@Nullable
	private final BaseComponent markerName;
	private MicroTimingMarkerType markerType;
	private ShapeGroup shapeGroup;
	private boolean movable;

	public long tickCounter;

	private MicroTimingMarker(ServerLevel serverWorld, BlockPos blockPos, DyeColor color, @Nullable BaseComponent markerName, MicroTimingMarkerType markerType, boolean movable)
	{
		this.serverWorld = serverWorld;
		this.blockPos = blockPos;
		this.color = color;
		this.markerName = markerName;
		this.markerType = markerType;
		this.shapeGroup = this.createShapeGroup();
		this.movable = movable;
	}

	public MicroTimingMarker(ServerLevel serverWorld, BlockPos blockPos, DyeColor color, @Nullable BaseComponent markerName)
	{
		this(serverWorld, blockPos, color, markerName, MicroTimingMarkerType.REGULAR, false);
	}

	public boolean isMovable()
	{
		return this.movable;
	}

	public void setMovable(boolean movable)
	{
		this.movable = movable;
	}

	@Nullable
	public String getMarkerNameString()
	{
		return this.markerName != null ? this.markerName.getString() : null;
	}

	public MicroTimingMarkerType getMarkerType()
	{
		return this.markerType;
	}

	public boolean rollMarkerType()
	{
		if (this.markerType != MicroTimingMarkerType.REGULAR)
		{
			return false;
		}
		this.markerType = MicroTimingMarkerType.END_ROD;
		this.shapeGroup = this.createShapeGroup();
		return true;
	}

	private ShapeGroup createShapeGroup()
	{
		ImmutableList.Builder<Shape> shapes = ImmutableList.builder();
		AABB box = new AABB(this.blockPos);
		int lineColor = (ColorUtils.getTextColor(this.color) << 8) | 0xAF;
		shapes.add(new BoxShape(box, lineColor, 0, this.markerType.getLineWidth(), false, false));
		if (this.markerName != null)
		{
			BaseComponent text = Messenger.c(this.withFormattingSymbol("# "), Messenger.copy(this.markerName));
			shapes.add(new TextShape(box.getCenter(), text, 1.6F, true, false));
		}
		String key = MicroTimingLogger.NAME + ":" + TextUtils.coord(this.blockPos);
		return new ShapeGroup(DimensionWrapper.of(this.serverWorld), key, MARKER_RENDER_DURATION, shapes.build());
	}

	public ShapeGroup getShapeGroup()
	{
		return this.shapeGroup;
	}

	public StorageKey getStorageKey()
	{
		return new StorageKey(this.serverWorld, this.blockPos);
	}

	/**
	 * Create a copied marker at offset direction
	 */
	public MicroTimingMarker offsetCopy(Direction direction)
	{
		return new MicroTimingMarker(this.serverWorld, this.blockPos.relative(direction), this.color, this.markerName, this.markerType, this.movable);
	}

	// 1.15 client cannot response to text component color, so just use Formatting symbol here
	private BaseComponent withFormattingSymbol(String text)
	{
		//#if MC >= 11600
		//$$ return Messenger.s(text, MicroTimingUtil.getColorStyle(this.color));
		//#else
		return Messenger.s(Messenger.parseCarpetStyle(MicroTimingUtil.getColorStyle(this.color)).getColor() + text + ChatFormatting.RESET);
		//#endif
	}

	// [1, 2, 3]
	public BaseComponent toShortText()
	{
		return this.withFormattingSymbol(TextUtils.coord(this.blockPos));
	}

	// [1, 2, 3] red
	public BaseComponent toFullText()
	{
		return Messenger.c(
				Messenger.s(TextUtils.coord(this.blockPos)),
				this.withFormattingSymbol(" " + this.color.toString())
		);
	}
}
