package hylex;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;

public final class ModAnvil {

	public static final class Recipe {
		ItemStack left, right, result;
		public int cost, materialCost;

		public ItemStack output() {
			return this.result.copy();
		}
	}

	private static final List<Recipe> RECIPES = new ArrayList<Recipe>();
	private static boolean loaded;

	private ModAnvil() {
	}

	public static void add(String left, String right, String result, int cost) {
		Recipe r = new Recipe();
		r.left = ModStacks.parse(left, ModStacks.ANY);
		r.right = ModStacks.parse(right, ModStacks.ANY);
		r.result = ModStacks.parse(result, 0);
		if (r.left != null && r.right != null && r.result != null) {
			r.cost = Math.max(1, Math.min(39, cost));
			r.materialCost = r.right.stackSize;
			RECIPES.add(r);
		}
	}

	public static Recipe find(ItemStack left, ItemStack right) {
		if (!loaded) {
			loaded = true;
			GeneratedAnvil.registerAll();
		}
		for (Recipe r : RECIPES) {
			if (ModStacks.matches(r.left, left) && left.stackSize == r.left.stackSize && ModStacks.matches(r.right, right)
					&& right.stackSize >= r.materialCost) {
				return r;
			}
		}
		return null;
	}
}
