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
import carpettisaddition.utils.ModIds;
import carpettisaddition.utils.compat.DimensionWrapper;
import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Lists;
import com.google.common.collect.Table;
import me.fallenbreath.conditionalmixin.api.util.VersionChecker;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ShapeClientManager
{
	private static final ShapeClientManager INSTANCE = new ShapeClientManager();

	private final boolean canRender;
	private final Table<DimensionWrapper, String, Entry> keyedGroups = HashBasedTable.create();
	private final List<Entry> anonymousGroups = Lists.newArrayList();

	private ShapeClientManager()
	{
		this.canRender = !RyansRenderingKitRenderer.IS_DUMMY && VersionChecker.doesModVersionSatisfyPredicate(ModIds.ryansrenderingkit, ">=2.1.0");
	}

	public static ShapeClientManager getInstance()
	{
		return INSTANCE;
	}

	public boolean canRender()
	{
		return this.canRender;
	}

	public void add(ShapeGroup group)
	{
		if (!this.canRender)
		{
			return;
		}

		Entry entry = new Entry(group);
		if (group.key == null)
		{
			this.anonymousGroups.add(entry);
		}
		else
		{
			this.remove(group.dimension, group.key);
			this.keyedGroups.put(group.dimension, group.key, entry);
		}

		Level world = Minecraft.getInstance().level;
		if (world != null)
		{
			entry.updateVisibility(DimensionWrapper.of(world));
		}
	}

	public void add(Iterable<ShapeGroup> groups)
	{
		groups.forEach(this::add);
	}

	public void remove(DimensionWrapper dimension, String key)
	{
		Entry entry = this.keyedGroups.remove(dimension, key);
		if (entry != null)
		{
			entry.hide();
		}
	}

	public void remove(ShapeGroup group)
	{
		if (group.key != null)
		{
			this.remove(group.dimension, group.key);
		}
	}

	public void remove(Iterable<ShapeGroup> groups)
	{
		groups.forEach(this::remove);
	}

	public void tick(Minecraft client)
	{
		if (client.level == null || client.isPaused() || (this.keyedGroups.isEmpty() && this.anonymousGroups.isEmpty()))
		{
			return;
		}

		DimensionWrapper dimension = DimensionWrapper.of(client.level);
		this.keyedGroups.values().removeIf(entry -> entry.tickAndCheckExpiration(dimension));
		this.anonymousGroups.removeIf(entry -> entry.tickAndCheckExpiration(dimension));
	}

	public void clear()
	{
		this.keyedGroups.values().forEach(Entry::hide);
		this.anonymousGroups.forEach(Entry::hide);
		this.keyedGroups.clear();
		this.anonymousGroups.clear();
	}

	private static class Entry
	{
		private final ShapeGroup group;
		private int remainingTicks;
		private @Nullable Runnable clearRenderer;

		private Entry(ShapeGroup group)
		{
			this.group = group;
			this.remainingTicks = group.durationTicks;
		}

		private boolean tickAndCheckExpiration(DimensionWrapper dimension)
		{
			if (this.remainingTicks <= 0)
			{
				this.hide();
				return true;
			}
			this.remainingTicks--;
			this.updateVisibility(dimension);
			return false;
		}

		private void updateVisibility(DimensionWrapper dimension)
		{
			if (!this.group.dimension.equals(dimension))
			{
				this.hide();
			}
			else if (this.clearRenderer == null)
			{
				this.clearRenderer = RyansRenderingKitRendererAccess.render(this.group);
			}
		}

		private void hide()
		{
			if (this.clearRenderer != null)
			{
				this.clearRenderer.run();
				this.clearRenderer = null;
			}
		}
	}

	private static class RyansRenderingKitRendererAccess
	{
		private static Runnable render(ShapeGroup group)
		{
			RyansRenderingKitRenderer renderer = new RyansRenderingKitRenderer();
			renderer.render(group);
			return renderer::clear;
		}
	}
}
