package hylex;

import java.util.IdentityHashMap;
import java.util.Map;

import net.minecraft.item.Item;

public final class ModNames {

	private static final Map<Item, String> ITEMS = new IdentityHashMap<Item, String>();

	private ModNames() {
	}

	public static void item(Item item, String name) {
		ITEMS.put(item, name);
	}

	public static String item(Item item) {
		return ITEMS.get(item);
	}
}
