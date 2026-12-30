package hylex;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

public final class ModData {

	private ModData() {
	}

	public static NBTTagCompound world(World world, String modId) {
		ModSaveData data = (ModSaveData) world.loadItemData(ModSaveData.class, ModSaveData.NAME);
		if (data == null) {
			data = new ModSaveData(ModSaveData.NAME);
			world.setItemData(ModSaveData.NAME, data);
		}
		return data.section(modId);
	}

	public static NBTTagCompound entity(Entity entity, String modId) {
		if (entity.hylexData == null) {
			entity.hylexData = new NBTTagCompound();
		}
		if (!entity.hylexData.hasKey(modId, 10)) {
			entity.hylexData.setTag(modId, new NBTTagCompound());
		}
		return entity.hylexData.getCompoundTag(modId);
	}
}
