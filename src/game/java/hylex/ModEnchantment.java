package hylex;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;

public class ModEnchantment extends Enchantment {

	private final String displayName;
	private final int maxLevel;

	public ModEnchantment(int id, String key, String displayName, int weight, EnumEnchantmentType type, int maxLevel) {
		super(check(id), new ResourceLocation(key), weight, type);
		this.displayName = displayName;
		this.maxLevel = maxLevel;
		this.setName(key);
		addToBookList(this);
	}

	private static int check(int id) {
		if (id < 64 || id > 255) {
			throw new IllegalArgumentException("enchantment ids must be 64..255");
		}
		return id;
	}

	@Override
	public int getMaxLevel() {
		return this.maxLevel;
	}

	@Override
	public String getTranslatedName(int level) {
		return this.displayName + " " + StatCollector.translateToLocal("enchantment.level." + level);
	}
}
