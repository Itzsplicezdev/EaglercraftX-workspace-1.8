package net.minecraft.client.gui.inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.lax1dude.eaglercraft.v1_8.Keyboard;
import net.lax1dude.eaglercraft.v1_8.opengl.GlStateManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.RecipeMatcher;
import net.minecraft.item.crafting.ShapedRecipes;
import net.minecraft.item.crafting.ShapelessRecipes;
import net.minecraft.util.ChatComponentText;

/**
 * The recipe book that sits beside a container screen, with a search box.
 * Shared by GuiCrafting (3x3 table), GuiInventory (2x2 grid) and GuiFurnace.
 *
 * Screens call: init (initGui), tick (updateScreen), setPosition + draw +
 * getTooltip (drawScreen), mouseClicked / keyTyped / mouseWheel (input) and
 * close (onGuiClosed). mouseClicked and keyTyped return true when the panel
 * used the event, so the screen must NOT pass it on to super.
 *
 * Empty search box: crafting lists recipes you hold at least one ingredient
 * for; furnace lists what you carry that can be smelted. Typing something
 * searches EVERY recipe by item name (greyed out = you lack the items).
 *
 * Panel by Hylex; original recipe-book GUI idea and layout from the
 * Itzsplicez pack (see copyright.txt: free to use, do not claim the gui).
 */
public class RecipeBookPanel {

	public static final int WIDTH = 100;
	public static final int HEIGHT = 166;

	private static final int COLS = 5;
	private static final int ROWS = 7;
	private static final int PER_PAGE = COLS * ROWS;
	private static final int GRID_X = 6;
	private static final int GRID_Y = 32;
	private static final int TRACK_X = 95;
	private static final int TRACK_H = ROWS * 18;
	private static final int ANY = 32767;

	private static class Entry {
		ItemStack icon; // what is drawn
		ItemStack result; // smelting only: what comes out
		ItemStack key; // smelting only: the recipe's input (meta may be a wildcard)
		IRecipe recipe; // crafting only
		String name = ""; // lower case, for searching
		boolean ok; // craftable / owned
	}

	private final boolean smelting;
	private final int gridSize; // crafting: 2 or 3
	private final int gridFirst; // crafting: first grid slot of the container
	private final int invFirst; // first / last container slot holding the player's items
	private final int invLast;
	private final int inputSlot; // smelting: furnace input slot

	private Minecraft mc;
	private Container container;
	private GuiTextField search;
	private String query = "";
	private final List<String> tokens = new ArrayList<String>();
	private List<Entry> craftIndex; // every listable recipe, built once
	private final List<Entry> shown = new ArrayList<Entry>();
	private boolean dirty = true;
	private int age;
	private int scrollRow;
	private int x, y;
	private int mx, my;
	private List<String> tooltip;

	private RecipeBookPanel(boolean smelting, int gridSize, int gridFirst, int inputSlot, int invFirst, int invLast) {
		this.smelting = smelting;
		this.gridSize = gridSize;
		this.gridFirst = gridFirst;
		this.inputSlot = inputSlot;
		this.invFirst = invFirst;
		this.invLast = invLast;
	}

	/** Workbench: crafting(3, 10, 45).  Player inventory: crafting(2, 9, 44).  (grid starts at slot 1 in both) */
	public static RecipeBookPanel crafting(int gridSize, int invFirst, int invLast) {
		return new RecipeBookPanel(false, gridSize, 1, 0, invFirst, invLast);
	}

	/** Furnace: smelting(0, 3, 38). */
	public static RecipeBookPanel smelting(int inputSlot, int invFirst, int invLast) {
		return new RecipeBookPanel(true, 0, 0, inputSlot, invFirst, invLast);
	}

	// ------------------------------------------------------------------ lifecycle

	public void init(Minecraft mc, Container container) {
		this.mc = mc;
		this.container = container;
		this.search = new GuiTextField(0, mc.fontRendererObj, 0, 0, WIDTH - 12, 12);
		this.search.setMaxStringLength(32);
		this.search.setText(this.query);
		Keyboard.enableRepeatEvents(true);
		this.dirty = true;
	}

	public void close() {
		Keyboard.enableRepeatEvents(false);
	}

	public void setPosition(int px, int py) {
		this.x = px;
		this.y = py;
		if (this.search != null) {
			this.search.xPosition = px + 6;
			this.search.yPosition = py + 16;
		}
	}

	/** Call every game tick (updateScreen). */
	public void tick() {
		if (this.search != null) {
			this.search.updateCursorCounter();
		}
		if (++this.age >= 10) { // inventory contents change all the time
			this.age = 0;
			this.dirty = true;
		}
	}

	public boolean contains(int px, int py) {
		return px >= x && px < x + WIDTH && py >= y && py < y + HEIGHT;
	}

	// ------------------------------------------------------------------ the list

	private void buildIndex() {
		this.craftIndex = new ArrayList<Entry>();
		List<?> all = CraftingManager.getInstance().getRecipeList();
		for (int i = 0; i < all.size(); ++i) {
			IRecipe r = (IRecipe) all.get(i);
			if (r == null || !RecipeMatcher.isSupported(r) || !RecipeMatcher.fits(r, this.gridSize)) {
				continue;
			}
			Entry e = new Entry();
			e.recipe = r;
			e.icon = r.getRecipeOutput();
			e.name = e.icon.getDisplayName().toLowerCase();
			this.craftIndex.add(e);
		}
	}

	private void applyQuery() {
		this.query = this.search.getText();
		this.tokens.clear();
		StringBuilder cur = new StringBuilder();
		String q = this.query.toLowerCase();
		for (int i = 0; i <= q.length(); ++i) {
			char c = i < q.length() ? q.charAt(i) : ' ';
			if (c == ' ') {
				if (cur.length() > 0) {
					this.tokens.add(cur.toString());
					cur.setLength(0);
				}
			} else {
				cur.append(c);
			}
		}
		this.scrollRow = 0;
		this.dirty = true;
	}

	private boolean matchesQuery(String name) {
		for (int i = 0; i < this.tokens.size(); ++i) {
			if (name.indexOf(this.tokens.get(i)) < 0) {
				return false;
			}
		}
		return true;
	}

	private void rebuild() {
		this.dirty = false;
		this.shown.clear();
		EntityPlayer player = this.mc.thePlayer;
		if (player == null) {
			return;
		}
		boolean searching = !this.tokens.isEmpty();
		List<Entry> good = new ArrayList<Entry>();
		List<Entry> rest = new ArrayList<Entry>();

		if (!this.smelting) {
			if (this.craftIndex == null) {
				buildIndex();
			}
			for (int i = 0; i < this.craftIndex.size(); ++i) {
				Entry e = this.craftIndex.get(i);
				if (searching ? !matchesQuery(e.name) : !RecipeMatcher.hasAnyIngredient(player, e.recipe)) {
					continue;
				}
				e.ok = RecipeMatcher.canCraft(player, e.recipe);
				(e.ok ? good : rest).add(e);
			}
		} else if (!searching) {
			for (int i = this.invFirst; i <= this.invLast; ++i) {
				ItemStack s = this.container.getSlot(i).getStack();
				ItemStack out = s == null ? null : FurnaceRecipes.instance().getSmeltingResult(s);
				if (out == null || listed(good, s)) {
					continue;
				}
				Entry e = new Entry();
				e.icon = new ItemStack(s.getItem(), 1, s.getMetadata());
				e.key = e.icon;
				e.result = out;
				e.ok = true;
				good.add(e);
			}
		} else {
			for (Map.Entry<?, ?> m : FurnaceRecipes.instance().getSmeltingList().entrySet()) {
				ItemStack in = (ItemStack) m.getKey();
				ItemStack out = (ItemStack) m.getValue();
				Entry e = new Entry();
				e.icon = new ItemStack(in.getItem(), 1, in.getMetadata() == ANY ? 0 : in.getMetadata());
				e.key = in;
				e.result = out;
				e.name = e.icon.getDisplayName().toLowerCase() + " " + out.getDisplayName().toLowerCase();
				if (!matchesQuery(e.name)) {
					continue;
				}
				e.ok = findInInventory(in) >= 0;
				(e.ok ? good : rest).add(e);
			}
		}
		this.shown.addAll(good);
		this.shown.addAll(rest);
		clampScroll();
	}

	private static boolean listed(List<Entry> list, ItemStack s) {
		for (int i = 0; i < list.size(); ++i) {
			ItemStack o = list.get(i).icon;
			if (o.getItem() == s.getItem() && o.getMetadata() == s.getMetadata()) {
				return true;
			}
		}
		return false;
	}

	private int totalRows() {
		return (this.shown.size() + COLS - 1) / COLS;
	}

	private void clampScroll() {
		int max = Math.max(0, totalRows() - ROWS);
		if (this.scrollRow > max) {
			this.scrollRow = max;
		}
		if (this.scrollRow < 0) {
			this.scrollRow = 0;
		}
	}

	// ------------------------------------------------------------------ drawing

	public void draw(int mouseX, int mouseY) {
		if (this.mc == null || this.search == null) {
			return;
		}
		this.mx = mouseX;
		this.my = mouseY;
		this.tooltip = null;
		if (this.dirty) {
			rebuild();
		}

		GlStateManager.disableLighting();
		GlStateManager.disableDepth();
		Gui.drawRect(x, y, x + WIDTH, y + HEIGHT, 0xFF000000);
		Gui.drawRect(x + 1, y + 1, x + WIDTH - 1, y + HEIGHT - 1, 0xFFC6C6C6);
		this.mc.fontRendererObj.drawString(this.smelting ? "Smeltables" : "Recipe Book", x + 6, y + 5, 4210752);
		this.search.drawTextBox();
		if (this.query.length() == 0 && !this.search.isFocused()) {
			this.mc.fontRendererObj.drawString("Search...", x + 9, y + 18, 0x707070);
		}
		if (this.shown.isEmpty()) {
			String a = this.tokens.isEmpty() ? (this.smelting ? "Nothing to smelt." : "Nothing yet.") : "No match.";
			this.mc.fontRendererObj.drawString(a, x + 8, y + GRID_Y + 4, 0x555555);
			if (this.tokens.isEmpty() && !this.smelting) {
				this.mc.fontRendererObj.drawString("Search to browse", x + 8, y + GRID_Y + 16, 0x555555);
				this.mc.fontRendererObj.drawString("all recipes.", x + 8, y + GRID_Y + 26, 0x555555);
			}
		}

		// scroll bar
		int tx = x + TRACK_X, ty = y + GRID_Y;
		Gui.drawRect(tx, ty, tx + 3, ty + TRACK_H, 0xFF555555);
		int rows = totalRows();
		if (rows > ROWS) {
			int hh = Math.max(10, ROWS * TRACK_H / rows);
			int hy = ty + this.scrollRow * (TRACK_H - hh) / (rows - ROWS);
			Gui.drawRect(tx, hy, tx + 3, hy + hh, 0xFFCCCCCC);
		} else {
			Gui.drawRect(tx, ty, tx + 3, ty + TRACK_H, 0xFFCCCCCC);
		}
		GlStateManager.enableDepth();

		// icons
		Entry hovered = null;
		int first = this.scrollRow * COLS;
		for (int i = 0; i < PER_PAGE && first + i < this.shown.size(); ++i) {
			Entry e = this.shown.get(first + i);
			int ix = x + GRID_X + (i % COLS) * 18;
			int iy = y + GRID_Y + (i / COLS) * 18;
			RenderHelper.enableGUIStandardItemLighting();
			this.mc.getRenderItem().renderItemIntoGUI(e.icon, ix, iy);
			if (!this.smelting && e.icon.stackSize > 1) {
				this.mc.getRenderItem().renderItemOverlayIntoGUI(this.mc.fontRendererObj, e.icon, ix, iy, null);
			}
			if (!e.ok) {
				GlStateManager.disableLighting();
				GlStateManager.disableDepth();
				Gui.drawRect(ix, iy, ix + 16, iy + 16, 0x80000000);
				GlStateManager.enableDepth();
				GlStateManager.enableLighting();
			}
			if (mouseX >= ix && mouseX < ix + 16 && mouseY >= iy && mouseY < iy + 16) {
				hovered = e;
			}
		}
		GlStateManager.enableLighting();
		if (hovered != null) {
			this.tooltip = tooltipFor(hovered);
		}
	}

	/** Lines for the hovered icon, or null. The screen draws them with drawHoveringText (it is protected). */
	public List<String> getTooltip() {
		return this.tooltip;
	}

	private List<String> tooltipFor(Entry e) {
		List<String> t = new ArrayList<String>();
		t.add(e.icon.getDisplayName());
		if (this.smelting) {
			t.add("\u00a77Smelts into: " + e.result.getDisplayName());
			t.add(e.ok ? "\u00a77Click to put it in the furnace" : "\u00a7cYou don't have this");
		} else if (e.ok) {
			t.add("\u00a77Click to fill the crafting grid");
		} else {
			t.add("\u00a7cMissing ingredients:");
			List<ItemStack> missing = RecipeMatcher.getMissingIngredients(this.mc.thePlayer, e.recipe);
			for (int k = 0; k < missing.size(); ++k) {
				ItemStack m = missing.get(k);
				t.add("\u00a77- " + m.stackSize + "x " + m.getDisplayName());
			}
		}
		return t;
	}

	// ------------------------------------------------------------------ input

	public boolean mouseClicked(int mouseX, int mouseY, int button) {
		if (this.search == null) {
			return false;
		}
		if (!contains(mouseX, mouseY)) {
			if (this.search.isFocused()) {
				this.search.setFocused(false);
			}
			return false;
		}
		this.search.mouseClicked(mouseX, mouseY, button); // focuses itself when the click is inside the box

		int tx = x + TRACK_X, ty = y + GRID_Y;
		if (mouseX >= tx - 1 && mouseX < tx + 4 && mouseY >= ty && mouseY < ty + TRACK_H) {
			int max = Math.max(0, totalRows() - ROWS);
			this.scrollRow = Math.max(0, Math.min(max, (mouseY - ty) * (max + 1) / TRACK_H));
			return true;
		}
		int col = (mouseX - (x + GRID_X)) / 18;
		int row = (mouseY - (y + GRID_Y)) / 18;
		int inX = (mouseX - (x + GRID_X)) % 18;
		int inY = (mouseY - (y + GRID_Y)) % 18;
		if (button == 0 && mouseX >= x + GRID_X && mouseY >= y + GRID_Y && col < COLS && row < ROWS && inX < 16
				&& inY < 16) {
			int idx = (this.scrollRow + row) * COLS + col;
			if (idx < this.shown.size()) {
				activate(this.shown.get(idx));
			}
		}
		return true;
	}

	/** True when the search box ate the key (the screen must then not call super.keyTyped). */
	public boolean keyTyped(char c, int key) {
		if (this.search == null || !this.search.isFocused()) {
			return false;
		}
		if (key == 1 || key == 28 || key == 156) { // Esc / Enter: just leave the box
			this.search.setFocused(false);
			return true;
		}
		if (this.search.textboxKeyTyped(c, key)) {
			applyQuery();
		}
		return true;
	}

	public void mouseWheel(int dWheel) {
		if (dWheel != 0 && contains(this.mx, this.my)) {
			this.scrollRow += dWheel > 0 ? -1 : 1;
			clampScroll();
		}
	}

	// ------------------------------------------------------------------ click actions

	private void tell(String s) {
		this.mc.thePlayer.addChatMessage(new ChatComponentText(s));
	}

	private void activate(Entry e) {
		if (this.mc.thePlayer.inventory.getItemStack() != null) {
			tell("\u00a7eEmpty your cursor first.");
			return;
		}
		if (this.smelting) {
			int slot = findInInventory(e.key);
			if (slot < 0) {
				tell("\u00a7eYou don't have " + e.icon.getDisplayName() + ".");
				return;
			}
			click(slot, 0, 0);
			click(this.inputSlot, 0, 0);
			click(slot, 0, 0);
			this.dirty = true;
			return;
		}
		List<ItemStack> missing = RecipeMatcher.getMissingIngredients(this.mc.thePlayer, e.recipe);
		if (!missing.isEmpty()) {
			tell("\u00a7eMissing for " + e.icon.getDisplayName() + ":");
			for (int k = 0; k < missing.size(); ++k) {
				ItemStack m = missing.get(k);
				tell("\u00a77- " + m.stackSize + "x " + m.getDisplayName());
			}
			return;
		}
		autoFill(e.recipe);
		this.dirty = true;
	}

	private void click(int slot, int button, int mode) {
		this.mc.playerController.windowClick(this.container.windowId, slot, button, mode, this.mc.thePlayer);
	}

	private void autoFill(IRecipe recipe) {
		for (int i = this.gridFirst; i < this.gridFirst + this.gridSize * this.gridSize; ++i) {
			if (this.container.getSlot(i).getHasStack()) {
				click(i, 0, 1); // shift-click: grid -> inventory
			}
		}
		if (recipe instanceof ShapedRecipes) {
			ShapedRecipes shaped = (ShapedRecipes) recipe;
			for (int gy = 0; gy < shaped.recipeHeight; ++gy) {
				for (int gx = 0; gx < shaped.recipeWidth; ++gx) {
					ItemStack req = shaped.recipeItems[gx + gy * shaped.recipeWidth];
					if (req != null) {
						putInGrid(req, this.gridFirst + gx + gy * this.gridSize);
					}
				}
			}
		} else if (recipe instanceof ShapelessRecipes) {
			int slot = this.gridFirst;
			for (Object o : ((ShapelessRecipes) recipe).recipeItems) {
				if (o instanceof ItemStack) {
					putInGrid((ItemStack) o, slot++);
				}
			}
		}
	}

	private void putInGrid(ItemStack req, int gridSlot) {
		int inv = findInInventory(req);
		if (inv >= 0) {
			click(inv, 0, 0); // pick the stack up
			click(gridSlot, 1, 0); // drop ONE into the grid
			click(inv, 0, 0); // put the rest back
		}
	}

	private int findInInventory(ItemStack req) {
		for (int i = this.invFirst; i <= this.invLast; ++i) {
			ItemStack s = this.container.getSlot(i).getStack();
			if (s != null && s.getItem() == req.getItem() && (req.getMetadata() == ANY || s.getMetadata() == req.getMetadata())) {
				return i;
			}
		}
		return -1;
	}
}
