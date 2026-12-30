package hylex;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;

public final class ModMains {

	private static final List<ModMain> MAINS = new ArrayList<ModMain>();
	private static boolean loaded;

	private ModMains() {
	}

	static void add(ModMain main) {
		MAINS.add(main);
	}

	private static void load() {
		if (loaded) {
			return;
		}
		loaded = true;
		ModConfig.init();
		try {
			GeneratedMains.registerAll();
		} catch (Throwable t) {
			fail("registration", t);
		}
		for (ModMain m : MAINS) {
			try {
				m.init();
			} catch (Throwable t) {
				fail("init", t);
			}
		}
	}

	private static void fail(String what, Throwable t) {
		System.out.println("[Hylex] mod " + what + " failed: " + t);
		t.printStackTrace();
	}

	public static void clientInit(Minecraft mc) {
		load();
		ModConfig.clientInit();
		for (ModMain m : MAINS) {
			try {
				m.clientInit(mc);
			} catch (Throwable t) {
				fail("clientInit", t);
			}
		}
	}

	public static void serverStarting(MinecraftServer server) {
		load();
		for (ModMain m : MAINS) {
			try {
				m.serverStarting(server);
			} catch (Throwable t) {
				fail("serverStarting", t);
			}
		}
	}

	public static void serverStarted(MinecraftServer server) {
		for (ModMain m : MAINS) {
			try {
				m.serverStarted(server);
			} catch (Throwable t) {
				fail("serverStarted", t);
			}
		}
	}

	public static void serverStopping(MinecraftServer server) {
		for (ModMain m : MAINS) {
			try {
				m.serverStopping(server);
			} catch (Throwable t) {
				fail("serverStopping", t);
			}
		}
	}
}
