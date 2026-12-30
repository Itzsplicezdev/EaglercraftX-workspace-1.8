package hylex;

import java.util.List;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

public final class ModGuiEvents {

	public static class Init extends ModEvent {
		public final GuiScreen screen;
		public final List<GuiButton> buttons;

		public Init(GuiScreen screen) {
			this.screen = screen;
			this.buttons = screen.hylexButtons();
		}
	}

	public static class Draw extends ModEvent {
		public final GuiScreen screen;
		public final int mouseX, mouseY;

		public Draw(GuiScreen screen, int mouseX, int mouseY) {
			this.screen = screen;
			this.mouseX = mouseX;
			this.mouseY = mouseY;
		}
	}

	public static class Click extends ModEvent {
		public final GuiScreen screen;
		public final GuiButton button;

		public Click(GuiScreen screen, GuiButton button) {
			this.screen = screen;
			this.button = button;
		}

		@Override
		public boolean cancellable() {
			return true;
		}
	}

	public static class Key extends ModEvent {
		public final GuiScreen screen;
		public final char character;
		public final int key;

		public Key(GuiScreen screen, char character, int key) {
			this.screen = screen;
			this.character = character;
			this.key = key;
		}

		@Override
		public boolean cancellable() {
			return true;
		}
	}

	private ModGuiEvents() {
	}

	public static void init(GuiScreen screen) {
		if (ModBus.has(Init.class)) {
			ModBus.post(new Init(screen));
		}
	}

	public static void draw(GuiScreen screen, int mouseX, int mouseY) {
		if (screen != null && ModBus.has(Draw.class)) {
			ModBus.post(new Draw(screen, mouseX, mouseY));
		}
	}

	public static boolean click(GuiScreen screen, GuiButton button) {
		return ModBus.has(Click.class) && ModBus.post(new Click(screen, button)).isCancelled();
	}

	public static boolean key(GuiScreen screen, char character, int key) {
		return ModBus.has(Key.class) && ModBus.post(new Key(screen, character, key)).isCancelled();
	}
}
