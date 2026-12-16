package hylex;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;


public final class ModItems {

	private ModItems() {
	}

	public static final class Spec {
		public final Item item;
		public final int meta, count;

		Spec(Item item, int meta, int count) {
			this.item = item;
			this.meta = meta;
			this.count = count;
		}

		public boolean matches(ItemStack st) {
			return st != null && st.getItem() == this.item && (this.meta < 0 || st.getMetadata() == this.meta);
		}

		public ItemStack stack(int n) {
			return new ItemStack(this.item, n, Math.max(0, this.meta));
		}
	}

	private static final Map<String, Item> CACHE = new HashMap<String, Item>();

	public static Item lookup(String name) {
		if (name.equals("cobweb")) {
			name = "web";
		}
		Item it = CACHE.get(name);
		if (it != null) {
			return it;
		}
		it = GeneratedItems.byId(name);
		if (it == null) {
			Block b = GeneratedBlocks.byId(name);
			if (b != null) {
				it = Item.getItemFromBlock(b);
			}
		}
		if (it == null) {
			it = Item.getByNameOrId(name);
		}
		if (it != null) {
			CACHE.put(name, it);
		}
		return it;
	}

	public static Spec parse(String spec) {
		String s = spec.trim();
		int count = 1;
		int c = s.lastIndexOf(':');
		if (c > 0 && s.substring(c + 1).matches("[0-9]+")) {
			count = Integer.parseInt(s.substring(c + 1));
			s = s.substring(0, c);
		}
		int meta = -1;
		int at = s.indexOf('@');
		if (at > 0) {
			try {
				meta = Integer.parseInt(s.substring(at + 1));
			} catch (NumberFormatException e) {
				meta = -1;
			}
			s = s.substring(0, at);
		}
		Item item = lookup(s);
		if (item == null) {
			System.out.println("[Hylex] unknown item '" + s + "' in '" + spec + "', ignored");
			return null;
		}
		return new Spec(item, meta, Math.max(1, count));
	}

	public static int count(EntityPlayer p, Spec s, String where) {
		int n = 0;
		if ("hand".equals(where)) {
			ItemStack h = p.inventory.getCurrentItem();
			return s.matches(h) ? h.stackSize : 0;
		}
		ItemStack[] armor = p.inventory.armorInventory;
		for (int i = 0; i < armor.length; ++i) {
			if (s.matches(armor[i])) {
				n += armor[i].stackSize;
			}
		}
		if ("armor".equals(where)) {
			return n;
		}
		ItemStack[] main = p.inventory.mainInventory;
		for (int i = 0; i < main.length; ++i) {
			if (s.matches(main[i])) {
				n += main[i].stackSize;
			}
		}
		return n;
	}

	public static int take(EntityPlayer p, Spec s, int amount) {
		int left = amount;
		ItemStack[][] sets = { p.inventory.mainInventory, p.inventory.armorInventory };
		for (int k = 0; k < sets.length && left > 0; ++k) {
			for (int i = 0; i < sets[k].length && left > 0; ++i) {
				ItemStack st = sets[k][i];
				if (s.matches(st)) {
					int t = Math.min(left, st.stackSize);
					st.stackSize -= t;
					left -= t;
					if (st.stackSize <= 0) {
						sets[k][i] = null;
					}
				}
			}
		}
		return amount - left;
	}

	public static void give(EntityPlayer p, ItemStack st) {
		p.inventory.addItemStackToInventory(st);
		if (st.stackSize > 0) {
			p.dropPlayerItemWithRandomChoice(st, false);
		}
	}
}
