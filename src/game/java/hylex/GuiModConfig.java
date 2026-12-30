package hylex;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;

public class GuiModConfig extends GuiScreen {

	private final GuiScreen parent;
	private final ModConfig config;
	private final List<GuiTextField> fields = new ArrayList<GuiTextField>();
	private final List<String> shown = new ArrayList<String>();
	private int page;

	public GuiModConfig(GuiScreen parent, ModConfig config) {
		this.parent = parent;
		this.config = config;
	}

	private int rows() {
		return Math.max(1, (this.height - 80) / 24);
	}

	@Override
	public void initGui() {
		this.buttonList.clear();
		this.fields.clear();
		this.shown.clear();
		List<String> keys = this.config.keys();
		int rows = rows();
		if (this.page * rows >= keys.size()) {
			this.page = 0;
		}
		for (int i = 0; i < rows && this.page * rows + i < keys.size(); ++i) {
			String key = keys.get(this.page * rows + i);
			this.shown.add(key);
			int y = 40 + i * 24;
			if (this.config.isBoolean(key)) {
				this.buttonList.add(new GuiButton(100 + i, this.width / 2 + 5, y, 150, 20,
						this.config.getBool(key, false) ? "ON" : "OFF"));
				this.fields.add(null);
			} else {
				GuiTextField field = new GuiTextField(i, this.fontRendererObj, this.width / 2 + 6, y + 1, 148, 18);
				field.setMaxStringLength(128);
				field.setText(this.config.getString(key, ""));
				this.fields.add(field);
			}
		}
		this.buttonList.add(new GuiButton(0, this.width / 2 - 100, this.height - 28, 200, 20, "Done"));
		if (keys.size() > rows) {
			this.buttonList.add(new GuiButton(1, this.width / 2 + 104, this.height - 28, 50, 20, "Next"));
		}
	}

	private void apply() {
		for (int i = 0; i < this.fields.size(); ++i) {
			if (this.fields.get(i) != null) {
				this.config.set(this.shown.get(i), this.fields.get(i).getText());
			}
		}
		this.config.save();
		this.config.sync();
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		if (button.id >= 100) {
			String key = this.shown.get(button.id - 100);
			boolean value = !this.config.getBool(key, false);
			this.config.set(key, String.valueOf(value));
			button.displayString = value ? "ON" : "OFF";
		} else if (button.id == 1) {
			apply();
			++this.page;
			initGui();
		} else {
			apply();
			this.mc.displayGuiScreen(this.parent);
		}
	}

	@Override
	protected void keyTyped(char typedChar, int keyCode) {
		if (keyCode == 1) {
			apply();
			this.mc.displayGuiScreen(this.parent);
			return;
		}
		for (GuiTextField field : this.fields) {
			if (field != null) {
				field.textboxKeyTyped(typedChar, keyCode);
			}
		}
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int button) {
		super.mouseClicked(mouseX, mouseY, button);
		for (GuiTextField field : this.fields) {
			if (field != null) {
				field.mouseClicked(mouseX, mouseY, button);
			}
		}
	}

	@Override
	public void updateScreen() {
		for (GuiTextField field : this.fields) {
			if (field != null) {
				field.updateCursorCounter();
			}
		}
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj, this.config.modName + " settings", this.width / 2, 16, 0xFFFFFF);
		for (int i = 0; i < this.shown.size(); ++i) {
			this.drawString(this.fontRendererObj, this.shown.get(i), this.width / 2 - 155, 46 + i * 24, 0xDDDDDD);
			if (this.fields.get(i) != null) {
				this.fields.get(i).drawTextBox();
			}
		}
		super.drawScreen(mouseX, mouseY, partialTicks);
	}
}
