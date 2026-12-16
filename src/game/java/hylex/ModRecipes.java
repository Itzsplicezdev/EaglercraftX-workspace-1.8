package hylex;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.item.crafting.ShapedRecipes;
import net.minecraft.item.crafting.ShapelessRecipes;


public class ModRecipes {

    public static final int ANY = 32767;


    public static void shaped(CraftingManager mgr, String id, String pattern, String keys, String result) {
        try {
            ItemStack out = parse(id, "result", result, false);
            if (out == null) return;

            Map<Character, ItemStack> map = new HashMap<Character, ItemStack>();
            String[] pairs = keys.split(",");
            for (int i = 0; i < pairs.length; i++) {
                String pair = pairs[i].trim();
                if (pair.length() == 0) continue;
                if (pair.length() < 3 || pair.charAt(1) != '=') {
                    fail(id, "bad key '" + pair + "' (want X=item)");
                    return;
                }
                ItemStack st = parse(id, "key " + pair.charAt(0), pair.substring(2), true);
                if (st == null) return;
                st.stackSize = 1;
                map.put(Character.valueOf(pair.charAt(0)), st);
            }

            String[] rows = pattern.split("/");
            int h = rows.length;
            int w = rows[0].length();
            if (h < 1 || h > 3 || w < 1 || w > 3) {
                fail(id, "pattern must be 1-3 rows of 1-3 characters");
                return;
            }
            for (int y = 0; y < h; y++) {
                if (rows[y].length() != w) {
                    fail(id, "pattern rows must all be the same length");
                    return;
                }
            }

            int minX = 3, minY = 3, maxX = -1, maxY = -1;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    if (rows[y].charAt(x) != '.') {
                        if (x < minX) minX = x;
                        if (x > maxX) maxX = x;
                        if (y < minY) minY = y;
                        if (y > maxY) maxY = y;
                    }
                }
            }
            if (maxX < 0) {
                fail(id, "pattern is empty");
                return;
            }
            int tw = maxX - minX + 1;
            int th = maxY - minY + 1;
            ItemStack[] items = new ItemStack[tw * th];
            for (int y = 0; y < th; y++) {
                for (int x = 0; x < tw; x++) {
                    char c = rows[minY + y].charAt(minX + x);
                    if (c == '.') continue;
                    ItemStack st = map.get(Character.valueOf(c));
                    if (st == null) {
                        fail(id, "pattern uses '" + c + "' but no key defines it");
                        return;
                    }
                    items[x + y * tw] = st.copy();
                }
            }
            mgr.addRecipe(new ShapedRecipes(tw, th, items, out));
        } catch (RuntimeException e) {
            fail(id, e.toString());
        }
    }

    public static void shapeless(CraftingManager mgr, String id, String ingredients, String result) {
        try {
            ItemStack out = parse(id, "result", result, false);
            if (out == null) return;

            List<ItemStack> list = new ArrayList<ItemStack>();
            String[] parts = ingredients.split(",");
            for (int i = 0; i < parts.length; i++) {
                String part = parts[i].trim();
                if (part.length() == 0) continue;
                ItemStack st = parse(id, "ingredient", part, true);
                if (st == null) return;
                int n = st.stackSize;         
                st.stackSize = 1;
                for (int k = 0; k < n; k++) list.add(st.copy());
            }
            if (list.isEmpty() || list.size() > 9) {
                fail(id, "a shapeless recipe needs 1-9 ingredients (got " + list.size() + ")");
                return;
            }
            mgr.addRecipe(new ShapelessRecipes(out, list));
        } catch (RuntimeException e) {
            fail(id, e.toString());
        }
    }


    public static void smelting(FurnaceRecipes furnace, String id, String input, String result, float xp) {
        try {
            ItemStack in = parse(id, "input", input, true);
            ItemStack out = parse(id, "result", result, false);
            if (in == null || out == null) return;
            in.stackSize = 1;
            furnace.addSmeltingRecipe(in, out, xp);
        } catch (RuntimeException e) {
            fail(id, e.toString());
        }
    }


    private static ItemStack parse(String id, String what, String spec, boolean ingredient) {
        String s = spec.trim();
        int count = 1;
        int meta = ingredient ? ANY : 0;

        int colon = s.indexOf(':');
        if (colon >= 0) {
            count = number(s.substring(colon + 1));
            s = s.substring(0, colon);
            if (count < 1 || count > 64) {
                fail(id, what + " '" + spec + "': count must be 1-64");
                return null;
            }
        }
        int at = s.indexOf('@');
        if (at >= 0) {
            String m = s.substring(at + 1);
            s = s.substring(0, at);
            if (m.equals("*")) {
                if (!ingredient) {
                    fail(id, what + " '" + spec + "': @* is only allowed on ingredients");
                    return null;
                }
                meta = ANY;
            } else {
                meta = number(m);
                if (meta < 0) {
                    fail(id, what + " '" + spec + "': bad @meta");
                    return null;
                }
            }
        }
        Item item = ModItems.lookup(s);
        if (item == null) {
            fail(id, what + ": unknown item '" + s + "'");
            return null;
        }
        return new ItemStack(item, count, meta);
    }

    private static int number(String t) {
        if (t.length() == 0 || t.length() > 6) return -1;
        int v = 0;
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (c < '0' || c > '9') return -1;
            v = v * 10 + (c - '0');
        }
        return v;
    }

    private static void fail(String id, String msg) {
        System.out.println("[Hylex] recipe '" + id + "': " + msg + " (recipe skipped)");
    }
}
