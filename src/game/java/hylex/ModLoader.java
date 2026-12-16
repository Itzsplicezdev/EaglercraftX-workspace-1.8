package hylex;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;


public class ModLoader {

	public static class ModInfo {
		public final String name;
		public final String version;
		public final String author;
		public final String description;

		public ModInfo(String name, String version, String author, String description) {
			this.name = name;
			this.version = version;
			this.author = author;
			this.description = description;
		}
	}

	private static final List<ModInfo> MODS = new ArrayList<ModInfo>();

	static {
		GeneratedMods.registerAll();
	}

	static void register(String name, String version, String author, String description) {
		MODS.add(new ModInfo(name, version, author, description));
	}

	public static List<ModInfo> getMods() {
		return Collections.unmodifiableList(MODS);
	}
}