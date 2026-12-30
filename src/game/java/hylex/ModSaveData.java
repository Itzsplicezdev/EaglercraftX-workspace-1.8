package hylex;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldSavedData;

public class ModSaveData extends WorldSavedData {

	public static final String NAME = "hylex_data";

	private NBTTagCompound root = new NBTTagCompound();

	public ModSaveData(String name) {
		super(name);
	}

	NBTTagCompound section(String key) {
		if (!this.root.hasKey(key, 10)) {
			this.root.setTag(key, new NBTTagCompound());
		}
		return this.root.getCompoundTag(key);
	}

	@Override
	public boolean isDirty() {
		return true;
	}

	@Override
	public void readFromNBT(NBTTagCompound nbt) {
		this.root = nbt.getCompoundTag("mods");
	}

	@Override
	public void writeToNBT(NBTTagCompound nbt) {
		nbt.setTag("mods", this.root);
	}
}
