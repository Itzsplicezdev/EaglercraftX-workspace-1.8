package net.minecraft.item.crafting;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

public class RecipeMatcher {

    public static boolean isSupported(IRecipe recipe) {
        return (recipe instanceof ShapedRecipes || recipe instanceof ShapelessRecipes)
                && recipe.getRecipeOutput() != null;
    }

    public static boolean fits(IRecipe recipe, int gridSize) {
        if (recipe instanceof ShapedRecipes) {
            ShapedRecipes shaped = (ShapedRecipes) recipe;
            return shaped.recipeWidth <= gridSize && shaped.recipeHeight <= gridSize;
        }
        if (recipe instanceof ShapelessRecipes) {
            return ((ShapelessRecipes) recipe).recipeItems.size() <= gridSize * gridSize;
        }
        return false;
    }

    public static boolean hasAnyIngredient(EntityPlayer player, IRecipe recipe) {
        List<ItemStack> requirements = getRecipeIngredients(recipe);
        if (requirements.isEmpty()) return true;

        for (ItemStack req : requirements) {
            if (req == null) continue;
            if (countItem(player, req) > 0) {
                return true;
            }
        }
        return false;
    }

    public static boolean canCraft(EntityPlayer player, IRecipe recipe) {
        return getMissingIngredients(player, recipe).isEmpty();
    }

    public static List<ItemStack> getMissingIngredients(EntityPlayer player, IRecipe recipe) {
        List<ItemStack> missing = new ArrayList<ItemStack>();
        List<ItemStack> requirements = getRecipeIngredients(recipe);

        for (ItemStack req : requirements) {
            if (req == null) continue;
            int count = countItem(player, req);
            if (count < req.stackSize) {
                ItemStack missingItem = req.copy();
                missingItem.stackSize = req.stackSize - count;
                missing.add(missingItem);
            }
        }
        return missing;
    }

    private static List<ItemStack> getRecipeIngredients(IRecipe recipe) {
        List<ItemStack> list = new ArrayList<ItemStack>();

        if (recipe instanceof ShapedRecipes) {
            ShapedRecipes shaped = (ShapedRecipes) recipe;
            for (ItemStack item : shaped.recipeItems) {
                if (item != null) {
                    addItemToList(list, item);
                }
            }
        } else if (recipe instanceof ShapelessRecipes) {
            ShapelessRecipes shapeless = (ShapelessRecipes) recipe;
            for (Object obj : shapeless.recipeItems) {
                if (obj instanceof ItemStack) {
                    addItemToList(list, (ItemStack) obj);
                }
            }
        }
        return list;
    }

    private static void addItemToList(List<ItemStack> list, ItemStack toAdd) {
        for (ItemStack existing : list) {
            if (existing.getItem() == toAdd.getItem() && existing.getMetadata() == toAdd.getMetadata()) {
                existing.stackSize += toAdd.stackSize;
                return;
            }
        }
        list.add(toAdd.copy());
    }

    private static int countItem(EntityPlayer player, ItemStack target) {
        int count = 0;
        ItemStack[] main = player.inventory.mainInventory;
        for (int i = 0; i < main.length; i++) {
            ItemStack stack = main[i];
            if (stack != null && stack.getItem() == target.getItem()
                    && (target.getMetadata() == 32767 || stack.getMetadata() == target.getMetadata())) {
                count += stack.stackSize;
            }
        }
        return count;
    }
}
