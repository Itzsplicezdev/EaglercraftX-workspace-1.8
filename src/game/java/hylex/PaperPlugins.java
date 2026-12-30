package hylex;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.server.MinecraftServer;

public final class PaperPlugins {

	private static final List<PaperPlugin> PLUGINS = new ArrayList<PaperPlugin>();
	private static MinecraftServer server;

	private PaperPlugins() {
	}

	public static void register(PaperPlugin plugin) {
		if (get(plugin.name) == null) {
			PLUGINS.add(plugin);
		}
	}

	public static List<PaperPlugin> all() {
		return PLUGINS;
	}

	public static PaperPlugin get(String name) {
		for (PaperPlugin p : PLUGINS) {
			if (p.name.equalsIgnoreCase(name)) {
				return p;
			}
		}
		return null;
	}

	static void enableAll(MinecraftServer s) {
		server = s;
		for (PaperPlugin p : PLUGINS) {
			enable(p);
		}
	}

	static boolean enable(PaperPlugin p) {
		if (p.enabled) {
			return true;
		}
		try {
			p.enabled = true;
			p.onEnable(server);
			return true;
		} catch (Throwable t) {
			p.enabled = false;
			System.out.println("[Paper] Could not enable " + p.name + ": " + t);
			return false;
		}
	}

	static void disable(PaperPlugin p) {
		if (!p.enabled) {
			return;
		}
		p.enabled = false;
		try {
			p.onDisable();
		} catch (Throwable t) {
			System.out.println("[Paper] Error disabling " + p.name + ": " + t);
		}
	}

	public static void disableAll() {
		for (PaperPlugin p : PLUGINS) {
			disable(p);
		}
	}
}
