package net.minecraft.client.gui;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import hylex.ModLoader;
import net.lax1dude.eaglercraft.v1_8.Mouse;
import net.lax1dude.eaglercraft.v1_8.internal.EnumCursorType;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.util.ResourceLocation;

public class GuiMods extends GuiScreen {

	private static final int MARGIN = 12;
	private static final int GAP = 8;
	private static final int ROW_HEIGHT = 36;
	private static final int LIST_TOP = 70;

	private final GuiScreen parentScreen;
	private GuiTextField searchField;
	private final List<ModLoader.ModInfo> filtered = new ArrayList<ModLoader.ModInfo>();
	private ModLoader.ModInfo selected = null;
	private int scroll = 0;

	public GuiMods(GuiScreen parent) {
		this.parentScreen = parent;
	}

	private int listLeft() {
		return MARGIN;
	}

	private int listWidth() {
		return (this.width - MARGIN * 2 - GAP) / 2;
	}

	private int detailLeft() {
		return listLeft() + listWidth() + GAP;
	}

	private int detailRight() {
		return this.width - MARGIN;
	}

	private int listBottom() {
		return this.height - 40;
	}

	private int visibleRows() {
		return Math.max(1, (listBottom() - LIST_TOP) / ROW_HEIGHT);
	}

	public void initGui() {
		this.buttonList.clear();
		String oldText = this.searchField != null ? this.searchField.getText() : "";
		this.searchField = new GuiTextField(1, this.fontRendererObj, listLeft(), 30, listWidth(), 20);
		this.searchField.setMaxStringLength(64);
		this.searchField.setFocused(true);
		this.searchField.setText(oldText);
		this.buttonList.add(new GuiButton(0, this.width / 2 - 100, this.height - 28, 200, 20, "Done"));
this.buttonList.add(new GuiButton(1, this.width / 2 + 104, this.height - 28, 60, 20, "Config"));
		refilter();
	}

	public void updateScreen() {
		this.searchField.updateCursorCounter();
	}

	private void refilter() {
		String q = this.searchField.getText().trim().toLowerCase();
		this.filtered.clear();
		List<ModLoader.ModInfo> all = ModLoader.getMods();
		for (int i = 0; i < all.size(); ++i) {
			ModLoader.ModInfo m = all.get(i);
			if (q.isEmpty() || m.name.toLowerCase().contains(q) || m.description.toLowerCase().contains(q)
					|| m.author.toLowerCase().contains(q)) {
				this.filtered.add(m);
			}
		}
		if (this.selected == null || !this.filtered.contains(this.selected)) {
			this.selected = this.filtered.isEmpty() ? null : this.filtered.get(0);
		}
		clampScroll();
	}

	private void clampScroll() {
		int max = Math.max(0, this.filtered.size() - visibleRows());
		if (this.scroll > max) {
			this.scroll = max;
		}
		if (this.scroll < 0) {
			this.scroll = 0;
		}
	}

	protected void actionPerformed(GuiButton button) {
if (button.id == 1 && this.selected != null) {
hylex.ModConfig config = hylex.ModConfig.forMod(this.selected.name);
if (config != null) {
this.mc.displayGuiScreen(new hylex.GuiModConfig(this, config));
}
}
		if (button.id == 0) {
			this.mc.displayGuiScreen(this.parentScreen);
		}
	}

	protected void keyTyped(char typedChar, int keyCode) {
		if (keyCode == 1) {
			this.mc.displayGuiScreen(this.parentScreen);
			return;
		}
		if (this.searchField.textboxKeyTyped(typedChar, keyCode)) {
			refilter();
		}
	}

	public void handleMouseInput() throws IOException {
		super.handleMouseInput();
		int wheel = Mouse.getEventDWheel();
		if (wheel != 0) {
			this.scroll += wheel > 0 ? -1 : 1;
			clampScroll();
		}
	}

	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
		super.mouseClicked(mouseX, mouseY, mouseButton);
		this.searchField.mouseClicked(mouseX, mouseY, mouseButton);

		if (mouseButton == 0 && mouseX >= listLeft() && mouseX < listLeft() + listWidth() && mouseY >= LIST_TOP
				&& mouseY < listBottom()) {
			int row = (mouseY - LIST_TOP) / ROW_HEIGHT;
			int idx = this.scroll + row;
			if (row < visibleRows() && idx < this.filtered.size()) {
				this.selected = this.filtered.get(idx);
				this.mc.getSoundHandler()
						.playSound(PositionedSoundRecord.create(new ResourceLocation("gui.button.press"), 1.0F));
			}
		}
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();

		int lL = listLeft();
		int lR = lL + listWidth();
		int dL = detailLeft();
		int dR = detailRight();
		int bottom = listBottom();

		GuiTheme.drawTitle(this, "Mods", this.width / 2, 12);
		this.searchField.drawTextBox();
		this.drawString(this.fontRendererObj,
				"Showing " + this.filtered.size() + (this.filtered.size() == 1 ? " mod" : " mods"), lL, 56,
				GuiTheme.MUTED);

		GuiTheme.drawPanel(lL, LIST_TOP, lR, bottom);
		int rows = visibleRows();
		boolean needsScrollbar = this.filtered.size() > rows;
		int textWidth = listWidth() - 16 - (needsScrollbar ? 8 : 0);

		for (int r = 0; r < rows; ++r) {
			int idx = this.scroll + r;
			if (idx >= this.filtered.size()) {
				break;
			}
			ModLoader.ModInfo mod = this.filtered.get(idx);
			int y = LIST_TOP + r * ROW_HEIGHT;
			int rowRight = needsScrollbar ? lR - 8 : lR;
			boolean hover = mouseX >= lL && mouseX < rowRight && mouseY >= y && mouseY < y + ROW_HEIGHT;

			if (mod == this.selected) {
				drawRect(lL + 2, y, rowRight, y + ROW_HEIGHT, 0x33FFFFFF);
				drawRect(lL, y, lL + 2, y + ROW_HEIGHT, GuiTheme.WHITE);
			} else if (hover) {
				drawRect(lL + 2, y, rowRight, y + ROW_HEIGHT, 0x18FFFFFF);
			}
			if (hover) {
				Mouse.showCursor(EnumCursorType.HAND);
			}
			drawRect(lL + 6, y + ROW_HEIGHT - 1, rowRight - 6, y + ROW_HEIGHT, 0x22FFFFFF);

			this.drawString(this.fontRendererObj, this.fontRendererObj.trimStringToWidth(mod.name, textWidth), lL + 10,
					y + 5, mod == this.selected || hover ? GuiTheme.WHITE : GuiTheme.LIGHT);
			List<String> lines = this.fontRendererObj.listFormattedStringToWidth(mod.description, textWidth);
			for (int j = 0; j < lines.size() && j < 2; ++j) {
				String line = lines.get(j);
				if (j == 1 && lines.size() > 2) {
					line = this.fontRendererObj.trimStringToWidth(line, textWidth - 10) + "...";
				}
				this.drawString(this.fontRendererObj, line, lL + 10, y + 17 + j * 10, GuiTheme.MUTED);
			}
		}

		if (needsScrollbar) {
			int trackTop = LIST_TOP;
			int trackH = bottom - LIST_TOP;
			int thumbH = Math.max(16, trackH * rows / this.filtered.size());
			int maxScroll = this.filtered.size() - rows;
			int thumbY = trackTop + (trackH - thumbH) * this.scroll / Math.max(1, maxScroll);
			drawRect(lR - 5, trackTop, lR - 2, bottom, 0x66000000);
			drawRect(lR - 5, thumbY, lR - 2, thumbY + thumbH, 0xAAFFFFFF);
		}

		if (this.selected != null) {
			ModLoader.ModInfo m = this.selected;
			this.drawString(this.fontRendererObj, m.name, dL + 4, 30, GuiTheme.WHITE);
			this.drawString(this.fontRendererObj, "v" + m.version, dL + 4, 42, GuiTheme.MUTED);
			this.drawString(this.fontRendererObj, "By " + m.author, dL + 4, 54, GuiTheme.MUTED);
		}

		GuiTheme.drawPanel(dL, LIST_TOP, dR, bottom);

		if (this.selected != null) {
			List<String> lines = new ArrayList<String>();
			lines.addAll(this.fontRendererObj.listFormattedStringToWidth(this.selected.description, dR - dL - 20));
			lines.add("");
			lines.add("Credits:");
			lines.add("  Authors:");
			lines.add("    " + this.selected.author);

			int y = LIST_TOP + 8;
			for (int i = 0; i < lines.size(); ++i) {
				if (y + 9 > bottom) {
					break;
				}
				int color = (i >= lines.size() - 3 && !lines.get(i).isEmpty()) ? GuiTheme.LIGHT : 0xFFDDDDDD;
				this.drawString(this.fontRendererObj, lines.get(i), dL + 8, y, color);
				y += 10;
			}
		} else {
			this.drawCenteredString(this.fontRendererObj, "No mods found", (dL + dR) / 2, LIST_TOP + 10,
					GuiTheme.MUTED);
		}

for (int b = 0; b < this.buttonList.size(); ++b) {
GuiButton button = (GuiButton) this.buttonList.get(b);
if (button.id == 1) {
button.enabled = this.selected != null && hylex.ModConfig.forMod(this.selected.name) != null;
}
}
		super.drawScreen(mouseX, mouseY, partialTicks);
	}
}