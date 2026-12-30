package hylex;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;

public final class ModKeys {

	private static final class Entry {
		final KeyBinding key;
		final Runnable onPress;

		Entry(KeyBinding key, Runnable onPress) {
			this.key = key;
			this.onPress = onPress;
		}
	}

	private static final List<Entry> KEYS = new ArrayList<Entry>();
	private static boolean hooked;

	private ModKeys() {
	}

	public static KeyBinding register(String description, int keyCode, String category, Runnable onPress) {
		Minecraft mc = Minecraft.getMinecraft();
		KeyBinding key = new KeyBinding(description, keyCode, category);
		KeyBinding[] old = mc.gameSettings.keyBindings;
		KeyBinding[] all = new KeyBinding[old.length + 1];
		System.arraycopy(old, 0, all, 0, old.length);
		all[old.length] = key;
		mc.gameSettings.keyBindings = all;
		mc.gameSettings.loadOptions();
		KeyBinding.resetKeyBindingArrayAndHash();
		KEYS.add(new Entry(key, onPress));
		hook();
		return key;
	}

	private static void hook() {
		if (hooked) {
			return;
		}
		hooked = true;
		ModHooks.register(new ModHooks.Hook() {
			@Override
			public void keyPressed(Minecraft mc, int code) {
				if (mc.currentScreen != null) {
					return;
				}
				for (Entry e : KEYS) {
					if (e.onPress != null && e.key.getKeyCode() == code) {
						e.onPress.run();
					}
				}
			}
		});
	}
}
