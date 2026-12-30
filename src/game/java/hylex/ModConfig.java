package hylex;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.lax1dude.eaglercraft.v1_8.internal.vfs2.VFile2;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;

public final class ModConfig {

	private static final String PACKET = "hylex:config";
	private static final Map<String, ModConfig> ALL = new LinkedHashMap<String, ModConfig>();
	private static boolean loaded;

	public final String id, modName;
	private final Map<String, String> defaults = new LinkedHashMap<String, String>();
	private final Map<String, String> values = new LinkedHashMap<String, String>();
	private boolean read;

	private ModConfig(String id, String modName) {
		this.id = id;
		this.modName = modName;
	}

	private static void ensure() {
		if (!loaded) {
			loaded = true;
			GeneratedConfigs.registerAll();
		}
	}

	public static void declare(String id, String modName, String[] keys, String[] defaultValues) {
		ModConfig c = new ModConfig(id, modName);
		for (int i = 0; i < keys.length; ++i) {
			c.defaults.put(keys[i], defaultValues[i]);
		}
		ALL.put(id, c);
	}

	public static ModConfig of(String id) {
		ensure();
		ModConfig c = ALL.get(id);
		if (c == null) {
			c = new ModConfig(id, id);
			ALL.put(id, c);
		}
		return c;
	}

	public static ModConfig forMod(String modName) {
		ensure();
		for (ModConfig c : ALL.values()) {
			if (c.modName.equals(modName) && !c.defaults.isEmpty()) {
				return c;
			}
		}
		return null;
	}

	private VFile2 file() {
		return new VFile2("hylex/config/" + this.id + ".cfg");
	}

	private void read() {
		if (this.read) {
			return;
		}
		this.read = true;
		this.values.putAll(this.defaults);
		try {
			VFile2 f = file();
			if (f.exists()) {
				for (String line : f.getAllLines()) {
					int eq = line.indexOf('=');
					if (eq > 0) {
						this.values.put(line.substring(0, eq), line.substring(eq + 1));
					}
				}
			}
		} catch (Throwable t) {
			System.out.println("[Hylex] could not read config " + this.id + ": " + t);
		}
	}

	public List<String> keys() {
		read();
		return new ArrayList<String>(this.defaults.keySet());
	}

	public boolean isBoolean(String key) {
		String d = this.defaults.get(key);
		return "true".equals(d) || "false".equals(d);
	}

	public String getString(String key, String fallback) {
		read();
		String v = this.values.get(key);
		return v != null ? v : fallback;
	}

	public boolean getBool(String key, boolean fallback) {
		return Boolean.parseBoolean(getString(key, String.valueOf(fallback)));
	}

	public int getInt(String key, int fallback) {
		try {
			return Integer.parseInt(getString(key, String.valueOf(fallback)).trim());
		} catch (NumberFormatException e) {
			return fallback;
		}
	}

	public float getFloat(String key, float fallback) {
		try {
			return Float.parseFloat(getString(key, String.valueOf(fallback)).trim());
		} catch (NumberFormatException e) {
			return fallback;
		}
	}

	public void set(String key, String value) {
		read();
		this.values.put(key, value.replace("\n", " "));
	}

	public void save() {
		read();
		StringBuilder sb = new StringBuilder();
		for (Map.Entry<String, String> e : this.values.entrySet()) {
			sb.append(e.getKey()).append('=').append(e.getValue()).append('\n');
		}
		try {
			file().setAllChars(sb.toString());
		} catch (Throwable t) {
			System.out.println("[Hylex] could not save config " + this.id + ": " + t);
		}
	}

	public void sync() {
		if (Minecraft.getMinecraft().thePlayer == null) {
			return;
		}
		NBTTagCompound d = new NBTTagCompound();
		d.setString("#id", this.id);
		for (String key : keys()) {
			d.setString(key, getString(key, ""));
		}
		ModNet.sendToServer(PACKET, d);
	}

	static void init() {
		ModNet.onServer(PACKET, (EntityPlayerMP player, NBTTagCompound d) -> {
			if (!player.mcServer.isSinglePlayer() || !player.getName().equals(player.mcServer.getServerOwner())) {
				return;
			}
			ensure();
			ModConfig c = ALL.get(d.getString("#id"));
			if (c != null) {
				for (String key : c.keys()) {
					if (d.hasKey(key, 8)) {
						c.set(key, d.getString(key));
					}
				}
				c.save();
			}
		});
	}

	static void clientInit() {
		ModHooks.register(new ModHooks.Hook() {
			private WorldClient synced;

			@Override
			public void tickEnd(Minecraft mc) {
				if (mc.thePlayer != null && mc.theWorld != null && mc.theWorld != this.synced) {
					this.synced = mc.theWorld;
					ensure();
					for (ModConfig c : ALL.values()) {
						if (!c.defaults.isEmpty()) {
							c.sync();
						}
					}
				}
			}
		});
	}
}
