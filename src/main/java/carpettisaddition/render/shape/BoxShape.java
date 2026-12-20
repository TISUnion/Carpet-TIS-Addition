package carpettisaddition.render.shape;

import carpettisaddition.utils.NbtUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public final class BoxShape extends Shape
{
	public static final String ID = "box";

	public final AABB box;
	public final int lineColor;
	public final int fillColor;
	public final float lineWidth;

	public BoxShape(AABB box, int lineColor, float lineWidth, boolean seeThrough)
	{
		this(box, lineColor, 0, lineWidth, seeThrough);
	}

	public BoxShape(AABB box, int lineColor, int fillColor, float lineWidth, boolean seeThrough)
	{
		super(ID, seeThrough);
		this.box = box;
		this.lineColor = lineColor;
		this.fillColor = fillColor;
		this.lineWidth = lineWidth;
	}

	@Override
	protected void writeNbt(CompoundTag nbt, Level world)
	{
		nbt.put("min", NbtUtils.vec3ToNbt(this.box.minX, this.box.minY, this.box.minZ));
		nbt.put("max", NbtUtils.vec3ToNbt(this.box.maxX, this.box.maxY, this.box.maxZ));
		nbt.putInt("color", this.lineColor);
		nbt.putInt("fill", this.fillColor);
		nbt.putFloat("width", this.lineWidth);
	}

	public static BoxShape readNbt(CompoundTag nbt, boolean seeThrough, Level world)
	{
		AABB box = new AABB(NbtUtils.getVec3(nbt, "min"), NbtUtils.getVec3(nbt, "max"));
		int lineColor = NbtUtils.getIntOrZero(nbt, "color");
		int fillColor = NbtUtils.getIntOrZero(nbt, "fill");
		float lineWidth = NbtUtils.getFloatOrZero(nbt, "width");
		return new BoxShape(box, lineColor, fillColor, lineWidth, seeThrough);
	}
}
