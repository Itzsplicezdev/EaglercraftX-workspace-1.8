package hylex;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.lax1dude.eaglercraft.v1_8.EaglercraftRandom;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;


public final class ModLoot {

	private ModLoot() {
	}

	private static final class Entry {
		Item item;
		int meta, min, max, weight;
	}

	private static final class Table {
		int minPicks, maxPicks;
		boolean unique;
		final List<Entry> entries = new ArrayList<Entry>();
	}

	private static final Map<String, Table> TABLES = new HashMap<String, Table>();
	private static final Map<String, List<int[]>> FIXED_SLOTS = new HashMap<String, List<int[]>>();
	private static final Map<String, List<ItemStack>> FIXED_STACKS = new HashMap<String, List<ItemStack>>();

	public static void table(String id, int minPicks, int maxPicks, boolean unique, String[] entries) {
		Table t = new Table();
		t.minPicks = Math.max(0, minPicks);
		t.maxPicks = Math.max(t.minPicks, maxPicks);
		t.unique = unique;
		for (String raw : entries) {
			String[] tok = raw.trim().split(":");
			List<String> nums = new ArrayList<String>();
			int end = tok.length;
			while (end > 1 && nums.size() < 2 && tok[end - 1].matches("[0-9]+(-[0-9]+)?")) {
				nums.add(0, tok[--end]);
			}
			StringBuilder name = new StringBuilder();
			for (int i = 0; i < end; ++i) {
				name.append(i > 0 ? ":" : "").append(tok[i]);
			}
			String nm = name.toString();
			int meta = 0;
			int at = nm.indexOf('@');
			if (at > 0) {
				meta = Integer.parseInt(nm.substring(at + 1));
				nm = nm.substring(0, at);
			}
			Item item = ModItems.lookup(nm);
			if (item == null) {
				System.out.println("[Hylex] loot '" + id + "': unknown item '" + nm + "', entry skipped");
				continue;
			}
			Entry e = new Entry();
			e.item = item;
			e.meta = meta;
			e.min = e.max = 1;
			e.weight = 1;
			if (!nums.isEmpty()) {
				String c = nums.get(0);
				int dash = c.indexOf('-');
				e.min = Integer.parseInt(dash < 0 ? c : c.substring(0, dash));
				e.max = dash < 0 ? e.min : Integer.parseInt(c.substring(dash + 1));
			}
			if (nums.size() > 1) {
				e.weight = Math.max(1, Integer.parseInt(nums.get(1)));
			}
			e.min = Math.max(1, e.min);
			e.max = Math.max(e.min, e.max);
			t.entries.add(e);
		}
		TABLES.put(id, t);
	}

	public static void fixed(String id, String[] slots) {
		List<int[]> idx = new ArrayList<int[]>();
		List<ItemStack> stacks = new ArrayList<ItemStack>();
		for (String raw : slots) {
			int c = raw.indexOf(':');
			ModItems.Spec s = c < 0 ? null : ModItems.parse(raw.substring(c + 1));
			if (s == null) {
				System.out.println("[Hylex] chest '" + id + "': bad entry '" + raw + "', skipped");
				continue;
			}
			idx.add(new int[] { Integer.parseInt(raw.substring(0, c).trim()) });
			stacks.add(s.stack(s.count));
		}
		FIXED_SLOTS.put(id, idx);
		FIXED_STACKS.put(id, stacks);
	}

	public static void fillInventory(IInventory inv, String tableId, EaglercraftRandom rnd) {
		Table t = TABLES.get(tableId);
		if (t == null || t.entries.isEmpty()) {
			return;
		}
		List<Integer> slots = new ArrayList<Integer>();
		for (int i = 0; i < inv.getSizeInventory(); ++i) {
			if (inv.getStackInSlot(i) == null) {
				slots.add(Integer.valueOf(i));
			}
		}
		shuffle(slots, rnd);
		List<Entry> pool = new ArrayList<Entry>(t.entries);
		int picks = t.minPicks + rnd.nextInt(t.maxPicks - t.minPicks + 1);
		for (int k = 0; k < picks && !slots.isEmpty() && !pool.isEmpty(); ++k) {
			int total = 0;
			for (Entry e : pool) {
				total += e.weight;
			}
			int roll = rnd.nextInt(total);
			Entry chosen = pool.get(pool.size() - 1);
			for (Entry e : pool) {
				roll -= e.weight;
				if (roll < 0) {
					chosen = e;
					break;
				}
			}
			if (t.unique) {
				pool.remove(chosen);
			}
			int n = chosen.min + rnd.nextInt(chosen.max - chosen.min + 1);
			inv.setInventorySlotContents(slots.remove(slots.size() - 1).intValue(),
					new ItemStack(chosen.item, n, chosen.meta));
		}
	}

	public static void fillFixed(IInventory inv, String chestId) {
		List<int[]> idx = FIXED_SLOTS.get(chestId);
		if (idx == null) {
			return;
		}
		List<ItemStack> stacks = FIXED_STACKS.get(chestId);
		for (int i = 0; i < idx.size(); ++i) {
			int slot = idx.get(i)[0];
			if (slot >= 0 && slot < inv.getSizeInventory()) {
				inv.setInventorySlotContents(slot, stacks.get(i).copy());
			}
		}
	}

	public static boolean hasTable(String id) {
		return TABLES.containsKey(id);
	}

	public static boolean hasFixed(String id) {
		return FIXED_SLOTS.containsKey(id);
	}

	private static void shuffle(List<Integer> l, EaglercraftRandom rnd) {
		for (int i = l.size() - 1; i > 0; --i) {
			int j = rnd.nextInt(i + 1);
			Integer t = l.get(i);
			l.set(i, l.get(j));
			l.set(j, t);
		}
	}

	static void fillChest(World world, BlockPos pos, boolean fixed, String id) {
		TileEntity te = world.getTileEntity(pos);
		if (!(te instanceof IInventory)) {
			return;
		}
		if (fixed) {
			fillFixed((IInventory) te, id);
		} else {
			long h = world.getSeed() ^ ((long) pos.getX() * 341873128712L) ^ ((long) pos.getZ() * 132897987541L)
					^ ((long) pos.getY() << 48) ^ (long) id.hashCode();
			fillInventory((IInventory) te, id, new EaglercraftRandom(h));
		}
	}
}