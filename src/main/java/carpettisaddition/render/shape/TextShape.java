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
