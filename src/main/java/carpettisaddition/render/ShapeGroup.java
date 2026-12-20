package carpettisaddition.render;

import carpettisaddition.render.shape.Shape;
import carpettisaddition.utils.NbtUtils;
import carpettisaddition.utils.compat.DimensionWrapper;
import com.google.common.collect.ImmutableList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class ShapeGroup
{
	public final DimensionWrapper dimension;
	public final @Nullable String key;
	public final int durationTicks;
	public final List<Shape> shapes;

	public ShapeGroup(DimensionWrapper dimension, int durationTicks, Iterable<Shape> shapes)
	{
		this(dimension, null, durationTicks, shapes);
	}

	public ShapeGroup(DimensionWrapper dimension, @Nullable String key, int durationTicks, Iterable<Shape> shapes)
	{
		this.dimension = dimension;
		this.key = key;
		this.durationTicks = durationTicks;
		this.shapes = ImmutableList.copyOf(shapes);
	}

	public CompoundTag toKeyNbt()
	{
		CompoundTag nbt = new CompoundTag();
		nbt.putString("dim", this.dimension.getIdentifierString());
		if (this.key != null)
		{
			nbt.putString("key", this.key);
		}
		return nbt;
	}

	public CompoundTag toNbt(Level world)
	{
		CompoundTag nbt = this.toKeyNbt();
		nbt.putInt("duration", this.durationTicks);

		ListTag list = new ListTag();
		for (Shape shape : this.shapes)
		{
			list.add(shape.toNbt(world));
		}
		nbt.put("shapes", list);
		return nbt;
	}

	public static ShapeGroup fromNbt(CompoundTag nbt, Level world)
	{
		DimensionWrapper dimension = DimensionWrapper.fromIdentifier(NbtUtils.getStringOrEmpty(nbt, "dim"));
		String key = nbt.contains("key") ? NbtUtils.getStringOrEmpty(nbt, "key") : null;
		int durationTicks = NbtUtils.getIntOrZero(nbt, "duration");

		ImmutableList.Builder<Shape> shapes = ImmutableList.builder();
		for (Tag tag : NbtUtils.getList(nbt, "shapes"))
		{
			shapes.add(Shape.fromNbt((CompoundTag)tag, world));
		}
		return new ShapeGroup(dimension, key, durationTicks, shapes.build());
	}
}
