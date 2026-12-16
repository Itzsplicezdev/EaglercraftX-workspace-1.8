package hylex;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

public final class ModFuel {

	private static final Map<String, Integer> FUEL = new HashMap<String, Integer>();
	private static boolean loaded;

	private ModFuel() {
	}

	public static void add(String name, int ticks) {
		FUEL.put(name, Integer.valueOf(ticks));
	}

	private static void ensure() {
		if (!loaded) {
			loaded = true;
			GeneratedFuel.registerAll();
		}
	}

	public static int burnTime(ItemStack stack) {
		ensure();
		Item item = stack.getItem();
		if (item == null) {
			return -1;
		}
		if (!FUEL.isEmpty()) {
			ResourceLocation rl = (ResourceLocation) Item.itemRegistry.getNameForObject(item);
			if (rl != null) {
				Integer t = FUEL.get(rl.getResourcePath());
				if (t == null) {
					t = FUEL.get(rl.toString());
				}
				if (t != null) {
					return t.intValue();
				}
			}
		}

		if (item instanceof ModSword || item instanceof ModPickaxe || item instanceof ModAxe
				|| item instanceof ModShovel || item instanceof ModHoe) {
			return 0;
		}
		return -1;
	}
}
