package hylex;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.multiplayer.WorldClient;

public final class ModHooks {

	public static class Hook {

		public void renderHud(Minecraft mc, net.minecraft.client.gui.ScaledResolution res, float partialTicks) {
		}

		public void renderWorld(Minecraft mc, float partialTicks) {
		}

		public void gameStart(Minecraft mc) {
		}

		public void gameStop(Minecraft mc) {
		}

		public void tickStart(Minecraft mc) {
		}

		public void tickEnd(Minecraft mc) {
		}

		public GuiScreen guiOpen(Minecraft mc, GuiScreen screen) {
			return screen;
		}

		public void worldChange(Minecraft mc, WorldClient world) {
		}

		public void keyPressed(Minecraft mc, int key) {
		}
	}

	private static final List<Hook> HOOKS = new ArrayList<Hook>();
	private static boolean loaded;

	private ModHooks() {
	}

	public static void register(Hook hook) {
		HOOKS.add(hook);
	}

	private static Hook[] all() {
		if (!loaded) {
			loaded = true;
			try {
				GeneratedHooks.registerAll();
			} catch (Throwable t) {
				System.out.println("[Hylex] hook registration failed: " + t);
			}
		}
		return HOOKS.toArray(new Hook[0]);
	}

	private static void fail(String what, Throwable t) {
		System.out.println("[Hylex] hook " + what + " failed: " + t);
	}

	public static void gameStart(Minecraft mc) {
		Hook[] hooks = all();
		for (int i = 0; i < hooks.length; ++i) {
			try {
				hooks[i].gameStart(mc);
			} catch (Throwable t) {
				fail("gameStart", t);
			}
		}
	}

	public static void gameStop(Minecraft mc) {
		Hook[] hooks = all();
		for (int i = 0; i < hooks.length; ++i) {
			try {
				hooks[i].gameStop(mc);
			} catch (Throwable t) {
				fail("gameStop", t);
			}
		}
	}

	public static void tickStart(Minecraft mc) {
		Hook[] hooks = all();
		for (int i = 0; i < hooks.length; ++i) {
			try {
				hooks[i].tickStart(mc);
			} catch (Throwable t) {
				fail("tickStart", t);
			}
		}
	}

	public static void tickEnd(Minecraft mc) {
		Hook[] hooks = all();
		for (int i = 0; i < hooks.length; ++i) {
			try {
				hooks[i].tickEnd(mc);
			} catch (Throwable t) {
				fail("tickEnd", t);
			}
		}
	}

	public static GuiScreen guiOpen(Minecraft mc, GuiScreen screen) {
		Hook[] hooks = all();
		for (int i = 0; i < hooks.length; ++i) {
			try {
				screen = hooks[i].guiOpen(mc, screen);
			} catch (Throwable t) {
				fail("guiOpen", t);
			}
		}
		return screen;
	}

	public static void worldChange(Minecraft mc, WorldClient world) {
		Hook[] hooks = all();
		for (int i = 0; i < hooks.length; ++i) {
			try {
				hooks[i].worldChange(mc, world);
			} catch (Throwable t) {
				fail("worldChange", t);
			}
		}
	}

	public static void keyPressed(Minecraft mc, int key) {
		Hook[] hooks = all();
		for (int i = 0; i < hooks.length; ++i) {
			try {
				hooks[i].keyPressed(mc, key);
			} catch (Throwable t) {
				fail("keyPressed", t);
			}
		}
	}

	public static void renderHud(Minecraft mc, net.minecraft.client.gui.ScaledResolution res, float partialTicks) {
		Hook[] hooks = all();
		for (int i = 0; i < hooks.length; ++i) {
			try {
				hooks[i].renderHud(mc, res, partialTicks);
			} catch (Throwable t) {
				fail("renderHud", t);
			}
		}
	}

	public static void renderWorld(Minecraft mc, float partialTicks) {
		Hook[] hooks = all();
		for (int i = 0; i < hooks.length; ++i) {
			try {
				hooks[i].renderWorld(mc, partialTicks);
			} catch (Throwable t) {
				fail("renderWorld", t);
			}
		}
	}
}
