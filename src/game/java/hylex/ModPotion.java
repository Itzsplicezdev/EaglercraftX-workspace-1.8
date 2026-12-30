package hylex;

import net.minecraft.potion.Potion;
import net.minecraft.util.ResourceLocation;

public class ModPotion extends Potion {

	public ModPotion(int id, String key, String displayName, boolean bad, int color) {
		super(check(id), new ResourceLocation(key), bad, color);
		this.setPotionName(displayName);
	}

	private static int check(int id) {
		if (id < 24 || id >= Potion.potionTypes.length || Potion.potionTypes[id] != null) {
			throw new IllegalArgumentException("potion id " + id + " is out of range or taken");
		}
		return id;
	}

	public ModPotion icon(int x, int y) {
		this.setIconIndex(x, y);
		return this;
	}
}
