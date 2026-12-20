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
