package hylex;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;

public final class ModBrewing {

	private static final class Recipe {
		ItemStack input, ingredient, result;
	}

	private static final List<Recipe> RECIPES = new ArrayList<Recipe>();
	private static boolean loaded;

	private ModBrewing() {
	}

	private static void ensure() {
		if (!loaded) {
			loaded = true;
			GeneratedBrewing.registerAll();
		}
	}

	public static void add(String input, String ingredient, String result) {
		Recipe r = new Recipe();
		r.input = ModStacks.parse(input, ModStacks.ANY);
		r.ingredient = ModStacks.parse(ingredient, ModStacks.ANY);
		r.result = ModStacks.parse(result, 0);
		if (r.input != null && r.ingredient != null && r.result != null) {
			RECIPES.add(r);
		}
	}

	private static Recipe find(ItemStack input, ItemStack ingredient) {
		for (Recipe r : RECIPES) {
			if (ModStacks.matches(r.input, input) && ModStacks.matches(r.ingredient, ingredient)) {
				return r;
			}
		}
		return null;
	}

	public static boolean isIngredient(ItemStack stack) {
		ensure();
		for (Recipe r : RECIPES) {
			if (ModStacks.matches(r.ingredient, stack)) {
				return true;
			}
		}
		return false;
	}

	public static boolean isInput(ItemStack stack) {
		ensure();
		for (Recipe r : RECIPES) {
			if (ModStacks.matches(r.input, stack)) {
				return true;
			}
		}
		return false;
	}

	public static boolean canBrew(ItemStack[] slots) {
		ensure();
		for (int i = 0; i < 3; ++i) {
			if (find(slots[i], slots[3]) != null) {
				return true;
			}
		}
		return false;
	}

	public static boolean[] brew(ItemStack[] slots) {
		ensure();
		boolean[] done = new boolean[3];
		for (int i = 0; i < 3; ++i) {
			Recipe r = find(slots[i], slots[3]);
			if (r != null) {
				slots[i] = r.result.copy();
				done[i] = true;
			}
		}
		return done;
	}
}
