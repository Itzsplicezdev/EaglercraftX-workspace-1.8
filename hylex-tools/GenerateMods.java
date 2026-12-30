import java.io.BufferedWriter;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.zip.GZIPInputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class GenerateMods {

	private static final String META_FILE = "hylex.mod.properties";
	private static final String MANIFEST = "hylex-tools/generated-assets.txt";

	private static final String DEFAULT_RESOURCES = "desktopRuntime/resources/assets/minecraft";

	private static final int ITEM_ID_MIN = 4096, ITEM_ID_MAX = 32000;
	private static final int BLOCK_ID_MIN = 2300, BLOCK_ID_MAX = 4095;

	private static class ItemDef {
		String id, displayName, type, crop, cls = "", tab = "", gui = "";
		boolean stackSet;
		int hunger, stack, numId;
		float saturation;
		boolean alwaysEdible;
		String toolMat = "", armorMat = "";
		float damage = Float.NaN, efficiency = Float.NaN;
		int harvest = -1;
		int durability = 384, drawTicks = 20, bowEnchant = 1, punch = 0;
		float velocity = 2.0F, bowDamage = 0.0F;
		String repair = "", ammo = "arrow";
		boolean flame;
		String ironOrBetter = "";
	}

	private static class DimDef {
		String id, displayName, generator = "overworld", portalFrame = "glowstone", portalBlock = "", hooks = "";
		String returnName = "overworld", timeText = "normal";
		int numId = -1, biomeScale = 6, platformY = 72, portalMinWidth = 2, portalMinHeight = 3;
		List<String> biomes = new ArrayList<String>();
		List<Float> weights = new ArrayList<Float>();
		List<String> igniters = new ArrayList<String>();
		boolean mapFeatures, noSky, surface = true, skyColored = true, sunriseColors = true, waterVaporizes, showFog,
				canRespawn;
		float cloudHeight = 128.0F, ambientLight = 0.0F, timeAngle = -1.0F;
		int fogColor = -1, skyColor = -1;
		double voidFog = 0.03125D, coordScale = 1.0D;
	}

	private static final Map<String, Integer> DIM_IDS = new TreeMap<String, Integer>();

	private static class OreDef {
		String id, block, dimension = "overworld";
		String[] replace;
		int veinSize = 8, count = 8, minY = 0, maxY = 64;
		float chance = 1.0F;
		boolean triangle;
	}

	private static class ToolMatDef {
		String id, repair = "";
		int durability = 250, harvest = 1, enchant = 10;
		float efficiency = 4.0F, damage = 0.0F;
	}

	private static class ArmorMatDef {
		String id, repair = "", texture, setEffects = "";
		int durability = 15, enchant = 10;
		int[] defense = { 2, 5, 4, 1 };
	}

	private static final String[] TOOL_TYPES = { "sword", "pickaxe", "axe", "shovel", "hoe" };
	private static final String[] ARMOR_TYPES = { "helmet", "chestplate", "leggings", "boots" };

	private static boolean isTool(String t) {
		return java.util.Arrays.asList(TOOL_TYPES).contains(t);
	}

	private static boolean isArmor(String t) {
		return java.util.Arrays.asList(ARMOR_TYPES).contains(t);
	}

	private static boolean isBow(String t) {
		return t.equals("bow");
	}

	private static boolean isGear(String t) {
		return isTool(t) || isArmor(t) || isBow(t);
	}

	private static class BlockDef {
		String id, displayName, material, sound, tab, layer;
		float hardness, resistance;
		String cls = "", itemCls = "", drop = "", gui = "";
		boolean hasHard, hasRes, hasSound, hasBounds;
		int light = -1, lightOpacity = -1, dropMin = 1, dropMax = 1;
		float slip = -1.0F;
		boolean opaque;
		int[] bounds;
		int numId;
		boolean crop;
		boolean needsIron;
		boolean plant;
		String seed, produce;
		int produceMin, produceMax, seedMin, seedMax;
		float growthChance;
	}

	private static class MobDef {
		String id, displayName, entityClass, rendererClass, dropItem, spawnType;
		String[] biomes;
		int weight, minGroup, maxGroup, dropMin, dropMax, eggPrimary, eggSecondary, numId;
		double health, damage, speed;
	}

	private static class SoundDef {
		String id, category;
		float volume = 1.0F, pitch = 1.0F;
		List<String> files = new ArrayList<String>();
	}

	private static class BiomeDef {
		String id, displayName, jar;
		int numId = -1;
		int grass = -1, foliage = -1, water = -1;
		float temperature = 0.8F, rainfall = 0.4F, rootHeight = 0.1F, variation = 0.2F;
		int trees = 0, flowers = 4, tallGrass = 10;
		List<String[]> features = new ArrayList<String[]>();
		float rarity;
		String replaces = "land";
		String dimension = "overworld";
		String terrain = "normal";
		int skyHeight = 90, skyRange = 20, skyThickness = 28;
		float skyDensity = 0.35F, skyScale = 0.012F;
		boolean home = true;
		Map<String, String> skyOpts = new TreeMap<String, String>();
		String structures = "";
		int fog = -1, skyTint = -1;
		String surface = "", filler = "";
		List<String> clearSpawns = new ArrayList<String>();
		List<String[]> spawns = new ArrayList<String[]>();
	}

	private static class StructDef {
		String id, jar, file, placement = "ground", foundation = "", chestLoot = "";
		String[] biomes = { "all" };
		int dim;
		float chance = 0.02F;
		int offsetY, minY = 100, maxY = 160;
		boolean rotate = true, carveAir;
		int w, h, l;
		List<String> palette = new ArrayList<String>();
		int[] cells;
	}

	private static class LootDef {
		String id;
		int minPicks = 1, maxPicks = 1;
		boolean unique = true;
		List<String> entries = new ArrayList<String>();
	}

	private static class ChestDef {
		String id;
		List<String> slots = new ArrayList<String>();
	}

	private static class RuleDef {
		String id, kind, target;
		String[] requires = new String[0], removeOn = new String[0];
		boolean any, once;
		String where = "inventory", deny = "", scope = "inside", removeMessage = "";
		int radius = 64;
		List<String> onEnter = new ArrayList<String>(), onLeave = new ArrayList<String>();
	}

	private static class RecipeDef {
		String id, type, result;
		String pattern = "", keys = "", ingredients = "", input = "";
		float xp;
	}

	private static final Set<String> CUSTOM_BIOMES = new HashSet<String>();

	private static class BiomeRule {
		String biome, replacement, jar;
	}

	private static final String SOUND_PREFIX = "hylex.";
	private static final String[] SOUND_CATEGORIES = { "master", "music", "record", "weather", "block", "hostile",
			"neutral", "player", "ambient" };

	private static final int MOB_ID_MIN = 500, MOB_ID_MAX = 32767;

	private static final String[] SPAWN_TYPES = { "creature", "monster", "water", "underwater", "ambient" };

	private static final String[] KNOWN_MOBS = { "zombie", "skeleton", "creeper", "spider", "cavespider", "enderman",
			"witch", "slime", "ghast", "pigzombie", "blaze", "magmacube", "silverfish", "guardian", "cow", "pig", "sheep",
			"chicken", "rabbit", "horse", "wolf", "ocelot", "squid", "bat", "mooshroom" };

	private static final String[] KNOWN_BIOMES = { "ocean", "plains", "desert", "extremehills", "forest", "taiga",
			"swampland", "river", "hell", "theend", "frozenocean", "frozenriver", "iceplains", "icemountains",
			"mushroomisland", "mushroomislandshore", "beach", "deserthills", "foresthills", "taigahills",
			"extremehillsedge", "jungle", "junglehills", "jungleedge", "deepocean", "stonebeach", "coldbeach",
			"birchforest", "birchforesthills", "roofedforest", "coldtaiga", "coldtaigahills", "megataiga",
			"megataigahills", "extremehills+", "savanna", "savannaplateau", "mesa", "mesaplateauf", "mesaplateau" };

	public static void main(String[] args) throws Exception {
		Path modsDir = Paths.get(args.length > 0 ? args[0] : "src/game/java/hylex/mods");
		Path outFile = Paths.get(args.length > 1 ? args[1] : "src/game/java/hylex/GeneratedMods.java");
		Path resRoot = Paths.get(args.length > 2 ? args[2] : DEFAULT_RESOURCES);

		List<Path> jars = new ArrayList<Path>();
		if (Files.isDirectory(modsDir)) {
			try (DirectoryStream<Path> ds = Files.newDirectoryStream(modsDir, "*.jar")) {
				for (Path p : ds) {
					jars.add(p);
				}
			}
		} else {
			System.out.println("[Hylex] Mods folder not found: " + modsDir + " (generating empty mod list)");
		}
		Collections.sort(jars);

		StringBuilder body = new StringBuilder();
		Map<String, byte[]> assets = new TreeMap<String, byte[]>();
		Map<String, ItemDef> items = new TreeMap<String, ItemDef>();
		Map<String, BlockDef> blocks = new TreeMap<String, BlockDef>();
		Map<String, MobDef> mobs = new TreeMap<String, MobDef>();
		Map<String, OreDef> ores = new TreeMap<String, OreDef>();
		Map<String, Integer> fuels = new TreeMap<String, Integer>();
		Map<String, ToolMatDef> toolMats = new TreeMap<String, ToolMatDef>();
		Map<String, ArmorMatDef> armorMats = new TreeMap<String, ArmorMatDef>();
		Map<String, byte[]> sources = new TreeMap<String, byte[]>();
		Map<String, SoundDef> sounds = new TreeMap<String, SoundDef>();
		Map<String, BiomeRule> disabledBiomes = new TreeMap<String, BiomeRule>();
		Map<String, BiomeDef> newBiomes = new TreeMap<String, BiomeDef>();
		Map<String, StructDef> structs = new TreeMap<String, StructDef>();
		Map<String, LootDef> loots = new TreeMap<String, LootDef>();
		Map<String, ChestDef> chests = new TreeMap<String, ChestDef>();
		Map<String, RuleDef> rules = new TreeMap<String, RuleDef>();
		Map<String, RecipeDef> recipes = new LinkedHashMap<String, RecipeDef>();
		List<String> listeners = new ArrayList<String>();
		List<String> hooks = new ArrayList<String>();
		List<String> guis = new ArrayList<String>();
		List<String> mains = new ArrayList<String>();
		Path srcRoot = Paths.get(args.length > 3 ? args[3] : defaultSrcRoot(outFile));
		Map<String, DimDef> dims = new TreeMap<String, DimDef>();
		prescanDimensions(jars);
Extras.prescan(jars);
		lockDimensionIds();
		int count = 0;
		for (Path jar : jars) {
			Properties props = readMeta(jar);
			if (props == null) {
				System.out.println("[Hylex] SKIPPED " + jar.getFileName() + " (no " + META_FILE + " inside)");
				continue;
			}
			String name = props.getProperty("name", "").trim();
			if (name.isEmpty()) {
				System.out.println("[Hylex] SKIPPED " + jar.getFileName() + " (missing 'name' in " + META_FILE + ")");
				continue;
			}
			String version = props.getProperty("version", "?").trim();
			String author = props.getProperty("author", "Unknown").trim();
			String desc = props.getProperty("description", "").trim();

			body.append("\t\tModLoader.register(").append(lit(name)).append(", ").append(lit(version)).append(", ")
					.append(lit(author)).append(", ").append(lit(desc)).append(");\n");
			System.out.println("[Hylex] Loaded " + name + " v" + version + " by " + author + "  <- " + jar.getFileName());
			++count;

			readAssets(jar, assets);
			readSources(jar, sources);
			readMaterials(props, jar, toolMats, armorMats);
			readItems(props, jar, items);
			readBlocks(props, jar, blocks, false);
			readBlocks(props, jar, blocks, true);
			readPlants(props, jar, blocks);
			readMobs(props, jar, mobs);
			readSounds(props, jar, sounds);
			readBiomes(props, jar, newBiomes);
			readDisabledBiomes(props, jar, disabledBiomes);
			readStructures(props, jar, structs);
			readLoot(props, jar, loots, chests);
			readRules(props, jar, rules);
			readRecipes(props, jar, recipes);
			readListeners(props, listeners);
			readHooks(props, hooks);
			readGuis(props, guis);
			readMains(props, mains);
Extras.read(props, jar);
Content.read(props, jar);
			readOres(props, jar, ores);
			readFuel(props, jar, fuels);
			readDimensions(props, jar, dims);
		}
		List<String> gear = buildGear(items, toolMats, armorMats, assets);
		assignIds(items, blocks);
		checkMobs(mobs, items);
		assignMobIds(mobs);
		lockIds(items, blocks, mobs);
Extras.lockIds();
Extras.assets(assets);
		addDefaults(assets, items, blocks);
		checkMobAssets(assets, sources, mobs);
		checkClasses(items, blocks, sources);
		checkSounds(assets, sounds);
		checkBiomes(newBiomes, blocks, mobs);
		checkBiomeRules(disabledBiomes);
		checkStructures(structs, blocks, loots, chests);
		checkOres(ores, blocks);
		checkAnimations(assets);
		checkDimensions(dims, newBiomes, blocks, items, sources);
		checkBiomeNames(newBiomes);
		checkRules(rules, structs, sources, listeners);
		checkHooks(hooks, sources);
		checkGuis(guis, sources);

		Path dir = outFile.getParent();
		if (dir != null) {
			Files.createDirectories(dir);
		}
		try (BufferedWriter w = Files.newBufferedWriter(outFile, StandardCharsets.UTF_8)) {
			w.write("package hylex;\n\n");
			w.write("/**\n * AUTO-GENERATED by hylex-tools/GenerateMods.java - do not edit by hand.\n");
			w.write(" * Re-run the generator after adding or removing jars in the mods folder.\n */\n");
			w.write("final class GeneratedMods {\n\n");
			w.write("\tprivate GeneratedMods() {\n\t}\n\n");
			w.write("\tstatic void registerAll() {\n");
			w.write(body.toString());
			w.write("\t}\n}\n");
		}
		System.out.println("[Hylex] Wrote " + count + " mod(s) to " + outFile);

		writeItems(outFile.resolveSibling("GeneratedItems.java"), items, gear);
		writeBlocks(outFile.resolveSibling("GeneratedBlocks.java"), blocks, items);
		writeMobs(outFile.resolveSibling("GeneratedMobs.java"), mobs);
		writeBiomes(outFile.resolveSibling("GeneratedBiomes.java"), disabledBiomes, newBiomes, mobs);
		writeStructures(outFile.resolveSibling("GeneratedStructures.java"), structs);
		writeOres(outFile.resolveSibling("GeneratedOres.java"), ores);
		writeDimensions(outFile.resolveSibling("GeneratedDimensions.java"), dims, newBiomes);
		writeFuel(outFile.resolveSibling("GeneratedFuel.java"), fuels);
		writeRules(outFile.resolveSibling("GeneratedRules.java"), loots, chests, rules, listeners);
		writeRecipes(outFile.resolveSibling("GeneratedRecipes.java"), recipes);
		writeHooks(outFile.resolveSibling("GeneratedHooks.java"), hooks);
		writeGuis(outFile.resolveSibling("GeneratedGuis.java"), guis);
		writeMains(outFile.resolveSibling("GeneratedMains.java"), mains, sources);
Extras.write(outFile);
Content.write(outFile);
		writeAssets(resRoot, assets, srcRoot, sources);
		writeSounds(resRoot, sounds);
	}

	private static String defaultSrcRoot(Path outFile) {
		Path dir = outFile.toAbsolutePath().getParent();
		return (dir != null && dir.getParent() != null ? dir.getParent() : dir).toString();
	}

	private static byte[] readAll(InputStream in) throws Exception {
		ByteArrayOutputStream bos = new ByteArrayOutputStream();
		byte[] buf = new byte[4096];
		int r;
		while ((r = in.read(buf)) != -1) {
			bos.write(buf, 0, r);
		}
		return bos.toByteArray();
	}

	private static void readSources(Path jar, Map<String, byte[]> out) throws Exception {
		try (ZipFile zf = new ZipFile(jar.toFile())) {
			Enumeration<? extends ZipEntry> en = zf.entries();
			while (en.hasMoreElements()) {
				ZipEntry e = en.nextElement();
				String n = e.getName();
				if (e.isDirectory() || !n.startsWith("java/") || !n.endsWith(".java") || n.contains("..")
						|| n.contains("\\")) {
					continue;
				}
				byte[] data;
				try (InputStream in = zf.getInputStream(e)) {
					data = readAll(in);
				}
				String rel = n.substring("java/".length());
				if (out.containsKey(rel)) {
					System.out.println("[Hylex] WARNING: source '" + rel + "' is in more than one jar, using "
							+ jar.getFileName());
				}
				out.put(rel, data);
				System.out.println("[Hylex] Source " + rel + "  <- " + jar.getFileName());
			}
		}
	}

	private static byte[] readJarBytes(Path jar, String name) throws Exception {
		try (ZipFile zf = new ZipFile(jar.toFile())) {
			ZipEntry e = zf.getEntry(name);
			if (e == null || e.isDirectory()) {
				return null;
			}
			try (InputStream in = zf.getInputStream(e)) {
				return readAll(in);
			}
		}
	}

	private static Properties readMeta(Path jar) throws Exception {
		try (ZipFile zf = new ZipFile(jar.toFile())) {
			ZipEntry e = zf.getEntry(META_FILE);
			if (e == null) {
				return null;
			}
			Properties props = new Properties();
			try (InputStream in = zf.getInputStream(e);
					InputStreamReader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
				props.load(r);
			}
			return props;
		}
	}

	private static boolean wantedAsset(String n) {
		if (n.contains("..") || n.contains("\\") || n.startsWith("/")) {
			return false;
		}
		return (n.startsWith("textures/") && (n.endsWith(".png") || n.endsWith(".png.mcmeta")))
				|| (n.startsWith("sounds/") && n.endsWith(".ogg"))
				|| ((n.startsWith("models/") || n.startsWith("blockstates/")) && n.endsWith(".json"));
	}

	private static void readAssets(Path jar, Map<String, byte[]> out) throws Exception {
		try (ZipFile zf = new ZipFile(jar.toFile())) {
			Enumeration<? extends ZipEntry> en = zf.entries();
			while (en.hasMoreElements()) {
				ZipEntry e = en.nextElement();
				String n = e.getName();
				if (e.isDirectory() || !wantedAsset(n)) {
					continue;
				}
				byte[] data;
				try (InputStream in = zf.getInputStream(e)) {
					data = readAll(in);
				}
				if (n.endsWith(".png") && !isPng(data)) {
					System.out.println("[Hylex] SKIPPED texture " + n + " in " + jar.getFileName() + " (not a valid PNG)");
					continue;
				}
				if (n.endsWith(".ogg") && !isOgg(data)) {
					System.out.println("[Hylex] SKIPPED sound " + n + " in " + jar.getFileName() + " (not a valid .ogg file)");
					continue;
				}
				if (out.containsKey(n)) {
					System.out.println("[Hylex] WARNING: '" + n + "' is in more than one jar, using " + jar.getFileName());
				}
				out.put(n, data);
			}
		}
	}

	private static String[] ids(Properties p, String key) {
		String list = p.getProperty(key, "").trim();
		List<String> out = new ArrayList<String>();
		for (String raw : list.split(",")) {
			String id = raw.trim();
			if (!id.isEmpty()) {
				out.add(id);
			}
		}
		return out.toArray(new String[0]);
	}

	private static boolean validId(String id, String what, Path jar) {
		if (!id.matches("[a-z0-9_]+")) {
			System.out.println("[Hylex] SKIPPED " + what + " '" + id + "' in " + jar.getFileName()
					+ " (id may only contain a-z, 0-9 and _)");
			return false;
		}
		return true;
	}

	private static void readItems(Properties p, Path jar, Map<String, ItemDef> out) {
		for (String id : ids(p, "items")) {
			if (!validId(id, "item", jar)) {
				continue;
			}
			if (out.containsKey(id)) {
				System.out.println("[Hylex] WARNING: item '" + id + "' is declared by more than one jar, using "
						+ jar.getFileName());
			}
			String k = "item." + id + ".";
			ItemDef d = new ItemDef();
			d.id = id;
			d.type = p.getProperty(k + "type", "food").trim().toLowerCase();
			d.displayName = p.getProperty(k + "name", id).trim();
			d.hunger = Integer.parseInt(p.getProperty(k + "hunger", "2").trim());
			d.saturation = Float.parseFloat(p.getProperty(k + "saturation", "0.3").trim());
			d.stack = Integer.parseInt(p.getProperty(k + "stack", "64").trim());
			d.alwaysEdible = Boolean.parseBoolean(p.getProperty(k + "alwaysEdible", "false").trim());
			d.crop = p.getProperty(k + "crop", "").trim();
			d.cls = p.getProperty(k + "class", "").trim();
			d.tab = p.getProperty(k + "tab", "").trim().toLowerCase();
			d.stackSet = p.containsKey(k + "stack");
			d.gui = p.getProperty(k + "gui", "").trim();
			if (!d.cls.isEmpty() && !d.cls.matches("[A-Za-z0-9_.$]+")) {
				System.out.println("[Hylex] SKIPPED item '" + id + "' (item." + id + ".class must be a full class name like my.pkg.MyItem)");
				continue;
			}
			if (!d.cls.isEmpty() && d.type.equals("seeds")) {
				System.out.println("[Hylex] WARNING: item '" + id + "' is type seeds, item." + id + ".class is ignored for seeds");
				d.cls = "";
			}
			if (!d.tab.isEmpty() && tabOf(d.tab) == null) {
				System.out.println("[Hylex] WARNING: item '" + id + "' tab '" + d.tab + "' unknown, using the default tab");
				d.tab = "";
			}
			if (!d.type.equals("food") && !d.type.equals("seeds") && !d.type.equals("material") && !isGear(d.type)) {
				System.out.println("[Hylex] SKIPPED item '" + id + "' (type must be food, seeds, material, sword, pickaxe, axe, shovel, hoe, bow, helmet, chestplate, leggings or boots)");
				continue;
			}
			if (isBow(d.type)) {
				try {
					d.durability = Integer.parseInt(p.getProperty(k + "durability", "384").trim());
					d.drawTicks = Integer.parseInt(p.getProperty(k + "drawTicks", "20").trim());
					d.velocity = Float.parseFloat(p.getProperty(k + "velocity", "2.0").trim());
					d.bowDamage = Float.parseFloat(p.getProperty(k + "damage", "0").trim());
					d.bowEnchant = Integer.parseInt(p.getProperty(k + "enchantability", "1").trim());
					d.punch = Integer.parseInt(p.getProperty(k + "punch", "0").trim());
				} catch (NumberFormatException e) {
					System.out.println("[Hylex] SKIPPED item '" + id + "' (a bow property is not a number)");
					continue;
				}
				if (d.durability < 1 || d.drawTicks < 1 || d.velocity <= 0.0F || d.bowEnchant < 0 || d.punch < 0) {
					System.out.println("[Hylex] SKIPPED item '" + id + "' (bow durability and drawTicks must be 1 or more, velocity above 0)");
					continue;
				}
				d.repair = p.getProperty(k + "repair", "").trim();
				d.ammo = p.getProperty(k + "ammo", "arrow").trim();
				d.flame = Boolean.parseBoolean(p.getProperty(k + "flame", "false").trim());
			}
			if (isTool(d.type) || isArmor(d.type)) {
				d.ironOrBetter = p.getProperty(k + "ironOrBetter", "").trim().toLowerCase();
				if (!d.ironOrBetter.isEmpty() && !d.ironOrBetter.equals("true") && !d.ironOrBetter.equals("false")) {
					System.out.println("[Hylex] WARNING: item '" + id + "' ironOrBetter must be true or false, ignored");
					d.ironOrBetter = "";
				}
				if (!d.ironOrBetter.isEmpty() && !d.type.equals("pickaxe")) {
					System.out.println("[Hylex] WARNING: item '" + id + "' ironOrBetter only applies to pickaxes, ignored");
					d.ironOrBetter = "";
				}
				d.toolMat = p.getProperty(k + "toolMaterial", "").trim();
				d.armorMat = p.getProperty(k + "armorMaterial", "").trim();
				try {
					String v;
					if (!(v = p.getProperty(k + "damage", "").trim()).isEmpty()) {
						d.damage = Float.parseFloat(v);
					}
					if (!(v = p.getProperty(k + "efficiency", "").trim()).isEmpty()) {
						d.efficiency = Float.parseFloat(v);
					}
					if (!(v = p.getProperty(k + "harvestLevel", "").trim()).isEmpty()) {
						d.harvest = Integer.parseInt(v);
					}
				} catch (NumberFormatException e) {
					System.out.println("[Hylex] SKIPPED item '" + id + "' (damage/efficiency/harvestLevel must be numbers)");
					continue;
				}
			}
			if (d.type.equals("seeds") && d.crop.isEmpty()) {
				System.out.println("[Hylex] SKIPPED item '" + id + "' (seeds need item." + id + ".crop=<cropId>)");
				continue;
			}
			out.put(id, d);
			System.out.println("[Hylex]   item '" + id + "' (" + d.displayName + ", " + d.type + ")");
		}
	}

	private static void readBlocks(Properties p, Path jar, Map<String, BlockDef> out, boolean crops) {
		String list = crops ? "crops" : "blocks";
		String prefix = crops ? "crop." : "block.";
		for (String id : ids(p, list)) {
			if (!validId(id, crops ? "crop" : "block", jar)) {
				continue;
			}
			if (out.containsKey(id)) {
				System.out.println("[Hylex] WARNING: block '" + id + "' is declared by more than one jar, using "
						+ jar.getFileName());
			}
			String k = prefix + id + ".";
			BlockDef d = new BlockDef();
			d.id = id;
			d.crop = crops;
			d.displayName = p.getProperty(k + "name", id).trim();
			if (crops) {
				d.seed = p.getProperty(k + "seed", "").trim();
				d.produce = p.getProperty(k + "produce", "").trim();
				if (d.seed.isEmpty() || d.produce.isEmpty()) {
					System.out.println("[Hylex] SKIPPED crop '" + id + "' (needs crop." + id + ".seed and .produce)");
					continue;
				}
				d.produceMin = Integer.parseInt(p.getProperty(k + "produceMin", "1").trim());
				d.produceMax = Integer.parseInt(p.getProperty(k + "produceMax", "1").trim());
				d.seedMin = Integer.parseInt(p.getProperty(k + "seedMin", "1").trim());
				d.seedMax = Integer.parseInt(p.getProperty(k + "seedMax", "1").trim());
				d.growthChance = Math.max(0.0F, Math.min(1.0F,
						Float.parseFloat(p.getProperty(k + "growthChance", "0").trim())));
			} else {
				d.material = p.getProperty(k + "material", "wood").trim().toLowerCase();
				d.sound = p.getProperty(k + "sound", "wood").trim().toLowerCase();
				d.tab = p.getProperty(k + "tab", "decorations").trim().toLowerCase();
				d.layer = p.getProperty(k + "layer", "solid").trim().toLowerCase();
				d.hardness = Float.parseFloat(p.getProperty(k + "hardness", "1.0").trim());
				d.resistance = Float.parseFloat(p.getProperty(k + "resistance", "5.0").trim());
				d.cls = p.getProperty(k + "class", "").trim();
				d.hasHard = p.containsKey(k + "hardness");
				d.hasRes = p.containsKey(k + "resistance");
				d.hasSound = p.containsKey(k + "sound");
				d.hasBounds = !p.getProperty(k + "bounds", "").trim().isEmpty();
				if (!d.cls.isEmpty() && !d.cls.matches("[A-Za-z0-9_.$]+")) {
					System.out.println("[Hylex] SKIPPED block '" + id + "' (block." + id + ".class must be a full class name like my.pkg.MyBlock)");
					continue;
				}
				d.itemCls = p.getProperty(k + "itemClass", "").trim();
				if (!d.itemCls.isEmpty() && !d.itemCls.matches("[A-Za-z0-9_.$]+")) {
					System.out.println("[Hylex] WARNING: block '" + id + "' itemClass '" + d.itemCls + "' is not a class name, ignored");
					d.itemCls = "";
				}
				d.light = Math.max(-1, Math.min(15, Integer.parseInt(p.getProperty(k + "light", "-1").trim())));
				d.lightOpacity = Math.max(-1, Math.min(255, Integer.parseInt(p.getProperty(k + "lightOpacity", "-1").trim())));
				d.slip = Float.parseFloat(p.getProperty(k + "slipperiness", "-1").trim());
				d.drop = p.getProperty(k + "drop", "").trim();
				d.dropMin = Integer.parseInt(p.getProperty(k + "dropMin", "1").trim());
				d.dropMax = Math.max(d.dropMin, Integer.parseInt(p.getProperty(k + "dropMax", "" + d.dropMin).trim()));
				if (!d.drop.isEmpty() && !d.cls.isEmpty()) {
					System.out.println("[Hylex] WARNING: block '" + id + "' has a class, drop= is ignored (override getItemDropped in your class)");
					d.drop = "";
				}
				d.gui = p.getProperty(k + "gui", "").trim();
				if (!d.gui.isEmpty() && !d.cls.isEmpty()) {
					System.out.println("[Hylex] WARNING: block '" + id + "' has a class, gui= is ignored (call ModGuis.open in your class)");
					d.gui = "";
				}
				d.needsIron = Boolean.parseBoolean(p.getProperty(k + "needsIron", "false").trim());
				if (d.needsIron && !d.material.equals("rock") && !d.material.equals("iron")) {
					System.out.println("[Hylex] WARNING: block '" + id + "' needsIron only works with material rock or iron (other materials need no tool, so anything can break them)");
				}
				d.opaque = Boolean.parseBoolean(p.getProperty(k + "opaque", "true").trim());
				d.bounds = new int[] { 0, 0, 0, 16, 16, 16 };
				String b = p.getProperty(k + "bounds", "").trim();
				if (!b.isEmpty()) {
					String[] parts = b.split(",");
					if (parts.length == 6) {
						for (int i = 0; i < 6; ++i) {
							d.bounds[i] = Integer.parseInt(parts[i].trim());
						}
					} else {
						System.out.println("[Hylex] WARNING: block '" + id + "' bounds needs 6 numbers, using full block");
					}
				}
				if (matOf(d.material) == null || soundOf(d.sound) == null || tabOf(d.tab) == null
						|| layerOf(d.layer) == null) {
					System.out.println("[Hylex] SKIPPED block '" + id + "' (unknown material/sound/tab/layer)");
					continue;
				}
			}
			out.put(id, d);
			System.out.println("[Hylex]   " + (crops ? "crop" : "block") + " '" + id + "' (" + d.displayName + ")");
		}
	}

	private static final Set<String> SKY_OPTIONS = new HashSet<String>(java.util.Arrays.asList("height", "range",
			"density", "thickness", "scale", "hills", "hillscale", "roughness", "edge", "flatness", "coast", "terrace",
			"underside", "bottomnoise", "fillerdepth", "peaks", "peakheight", "peakscale", "home", "homeradius",
			"homeheight", "homedepth", "layergap", "layershrink", "driftscale", "minthickness", "layers", "octaves", "blend", "seed",
			"engine", "stone", "bottom", "top", "filler"));

	private static String skyNorm(String key) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < key.length(); ++i) {
			char c = Character.toLowerCase(key.charAt(i));
			if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')) {
				sb.append(c);
			}
		}
		String s = sb.toString();
		return s.startsWith("sky") && s.length() > 3 ? s.substring(3) : s;
	}

	private static String matOf(String s) {
		String[] ok = { "wood", "rock", "iron", "cloth", "plants", "glass", "ground", "grass", "sand", "leaves", "gourd" };
		for (String o : ok) {
			if (o.equals(s)) {
				return "Material." + s;
			}
		}
		return null;
	}

	private static String soundOf(String s) {
		String[] ok = { "wood", "stone", "gravel", "grass", "cloth", "sand", "glass", "metal", "snow" };
		for (String o : ok) {
			if (o.equals(s)) {
				return "Block.soundType" + Character.toUpperCase(s.charAt(0)) + s.substring(1);
			}
		}
		return null;
	}

	private static String tabOf(String s) {
if (Extras.TABS.containsKey(s)) {
return "hylex.ModTabs.get(" + lit(s) + ")";
}
		String[] ok = { "block", "decorations", "redstone", "transport", "misc", "food", "tools", "combat", "brewing",
				"materials" };
		for (String o : ok) {
			if (o.equals(s) || (s.equals("blocks") && o.equals("block"))) {
				return "CreativeTabs.tab" + Character.toUpperCase(o.charAt(0)) + o.substring(1);
			}
		}
		return null;
	}

	private static String layerOf(String s) {
		if (s.equals("solid")) {
			return "EnumWorldBlockLayer.SOLID";
		} else if (s.equals("cutout")) {
			return "EnumWorldBlockLayer.CUTOUT";
		} else if (s.equals("cutout_mipped")) {
			return "EnumWorldBlockLayer.CUTOUT_MIPPED";
		} else if (s.equals("translucent")) {
			return "EnumWorldBlockLayer.TRANSLUCENT";
		}
		return null;
	}

	private static int pick(String name, int min, int max, Set<Integer> used) {
		int id = min + (name.hashCode() & 0x7FFFFFFF) % (max - min);
		while (!used.add(id)) {
			id = id + 1 > max ? min : id + 1;
		}
		return id;
	}

	private static void assignIds(Map<String, ItemDef> items, Map<String, BlockDef> blocks) {
		Set<Integer> usedItems = new HashSet<Integer>();
		for (ItemDef d : items.values()) {
			d.numId = pick(d.id, ITEM_ID_MIN, ITEM_ID_MAX, usedItems);
		}
		Set<Integer> usedBlocks = new HashSet<Integer>();
		for (int i = 256; i <= 431; ++i) {
			usedBlocks.add(i);
		}
		for (int i = 2256; i <= 2267; ++i) {
			usedBlocks.add(i);
		}
		for (BlockDef d : blocks.values()) {
			d.numId = pick(d.id, BLOCK_ID_MIN, BLOCK_ID_MAX, usedBlocks);
		}
	}

	private static void addDefaults(Map<String, byte[]> assets, Map<String, ItemDef> items,
			Map<String, BlockDef> blocks) {
		List<String> keys = new ArrayList<String>(assets.keySet());
		for (String k : keys) {
			if (k.startsWith("textures/items/") && k.endsWith(".png")) {
				String id = k.substring("textures/items/".length(), k.length() - 4);
				if (id.isEmpty() || id.contains("/")) {
					continue;
				}
				String m = "models/item/" + id + ".json";
				if (!assets.containsKey(m)) {
					ItemDef idf = items.get(id);
					ItemDef bd = items.get(id.replaceAll("_pulling_[0-2]$", ""));
					boolean bow = (idf != null && isBow(idf.type)) || (bd != null && isBow(bd.type));
					boolean held = idf != null && isTool(idf.type);
					assets.put(m, (bow ? bowModel(id) : held ? handheldModel(id) : itemModel(id))
							.getBytes(StandardCharsets.UTF_8));
				}
			}
		}
		for (ItemDef d : items.values()) {
			if (!assets.containsKey("textures/items/" + d.id + ".png")) {
				System.out.println("[Hylex] WARNING: item '" + d.id + "' has no textures/items/" + d.id + ".png");
			}
			if (isBow(d.type)) {
				for (int n = 0; n < 3; ++n) {
					String pm = "models/item/" + d.id + "_pulling_" + n + ".json";
					if (!assets.containsKey(pm)) {
						assets.put(pm, bowModel(d.id).getBytes(StandardCharsets.UTF_8));
					}
				}
			}
		}
		for (BlockDef d : blocks.values()) {
			if (!d.crop) {
				if (!assets.containsKey("models/block/" + d.id + ".json")) {
					System.out.println("[Hylex] WARNING: block '" + d.id + "' has no models/block/" + d.id + ".json");
				}
				if (d.plant && !assets.containsKey("models/item/" + d.id + ".json")) {
					System.out.println("[Hylex] WARNING: plant '" + d.id + "' has no models/item/" + d.id
							+ ".json (the default would draw the cross model in the inventory; use parent item/generated)");
				}
				if (!assets.containsKey("models/item/" + d.id + ".json")) {
					assets.put("models/item/" + d.id + ".json",
							("{\n    \"parent\": \"block/" + d.id + "\"\n}\n").getBytes(StandardCharsets.UTF_8));
				}
				if (!assets.containsKey("blockstates/" + d.id + ".json")) {
					assets.put("blockstates/" + d.id + ".json",
							("{\n    \"variants\": {\n        \"normal\": { \"model\": \"" + d.id + "\" }\n    }\n}\n")
									.getBytes(StandardCharsets.UTF_8));
				}
			} else {
				if (!assets.containsKey("blockstates/" + d.id + ".json")) {
					System.out.println("[Hylex] WARNING: crop '" + d.id + "' needs blockstates/" + d.id
							+ ".json with age=0..7 variants");
				}
				if (!items.containsKey(d.seed)) {
					System.out.println("[Hylex] WARNING: crop '" + d.id + "' seed item '" + d.seed
							+ "' is not declared in items=");
				}
				if (!items.containsKey(d.produce)) {
					System.out.println("[Hylex] WARNING: crop '" + d.id + "' produce item '" + d.produce
							+ "' is not declared in items= (fine if it is a vanilla item id)");
				}
			}
		}
		for (ItemDef d : items.values()) {
			if (d.type.equals("seeds")) {
				BlockDef c = blocks.get(d.crop);
				if (c == null || !c.crop) {
					System.out.println("[Hylex] WARNING: seeds '" + d.id + "' point at crop '" + d.crop
							+ "' which is not declared in crops=");
				}
			}
		}
	}

	private static String gearCtor(ItemDef d) {
		switch (d.type) {
		case "sword":
			return "ModSword(" + lit(d.id) + ")";
		case "pickaxe":
			return "ModPickaxe(" + lit(d.id) + ")";
		case "axe":
			return "ModAxe(" + lit(d.id) + ")";
		case "shovel":
			return "ModShovel(" + lit(d.id) + ")";
		case "hoe":
			return "ModHoe(" + lit(d.id) + ")";
		case "bow":
			return "ModBow(" + lit(d.id) + ")";
		default:
			return "ModArmor(" + lit(d.armorMat) + ", " + java.util.Arrays.asList(ARMOR_TYPES).indexOf(d.type) + ")";
		}
	}

	private static void readMaterials(Properties p, Path jar, Map<String, ToolMatDef> tools,
			Map<String, ArmorMatDef> armors) {
		for (String id : ids(p, "toolMaterials")) {
			if (!validId(id, "tool material", jar)) {
				continue;
			}
			String k = "tool." + id + ".";
			ToolMatDef m = new ToolMatDef();
			m.id = id;
			try {
				m.durability = Math.max(1, Integer.parseInt(p.getProperty(k + "durability", "250").trim()));
				m.efficiency = Float.parseFloat(p.getProperty(k + "efficiency", "4.0").trim());
				m.harvest = Math.max(0, Integer.parseInt(p.getProperty(k + "harvestLevel", "1").trim()));
				m.damage = Float.parseFloat(p.getProperty(k + "damage", "0").trim());
				m.enchant = Math.max(0, Integer.parseInt(p.getProperty(k + "enchantability", "10").trim()));
			} catch (NumberFormatException e) {
				System.out.println("[Hylex] SKIPPED tool material '" + id + "' (a number property is not a number)");
				continue;
			}
			m.repair = p.getProperty(k + "repair", "").trim();
			tools.put(id, m);
			System.out.println("[Hylex]   tool material '" + id + "' (durability " + m.durability + ", harvest level " + m.harvest + ")");
		}
		for (String id : ids(p, "armorMaterials")) {
			if (!validId(id, "armor material", jar)) {
				continue;
			}
			String k = "armor." + id + ".";
			ArmorMatDef m = new ArmorMatDef();
			m.id = id;
			try {
				m.durability = Math.max(1, Integer.parseInt(p.getProperty(k + "durability", "15").trim()));
				m.enchant = Math.max(0, Integer.parseInt(p.getProperty(k + "enchantability", "10").trim()));
				String[] parts = p.getProperty(k + "defense", "2,5,4,1").split(",");
				if (parts.length != 4) {
					System.out.println("[Hylex] SKIPPED armor material '" + id + "' (defense needs 4 numbers: helmet,chestplate,leggings,boots)");
					continue;
				}
				for (int i = 0; i < 4; ++i) {
					m.defense[i] = Math.max(0, Integer.parseInt(parts[i].trim()));
				}
			} catch (NumberFormatException e) {
				System.out.println("[Hylex] SKIPPED armor material '" + id + "' (a number property is not a number)");
				continue;
			}
			m.repair = p.getProperty(k + "repair", "").trim();
			m.setEffects = p.getProperty(k + "setEffects", "").trim();
			m.texture = p.getProperty(k + "texture", id).trim();
			if (!m.texture.matches("[a-z0-9_]+")) {
				System.out.println("[Hylex] SKIPPED armor material '" + id + "' (texture may only contain a-z, 0-9 and _)");
				continue;
			}
			if (!p.getProperty(k + "toughness", "").trim().isEmpty()) {
				System.out.println("[Hylex] WARNING: armor material '" + id + "' toughness is ignored (1.8.8 has no armor toughness)");
			}
			armors.put(id, m);
			System.out.println("[Hylex]   armor material '" + id + "' (defense " + java.util.Arrays.toString(m.defense) + ")");
		}
	}

	private static List<String> buildGear(Map<String, ItemDef> items, Map<String, ToolMatDef> tools,
			Map<String, ArmorMatDef> armors, Map<String, byte[]> assets) {
		List<String> lines = new ArrayList<String>();
		Set<String> doneArmor = new HashSet<String>();
		List<String> drop = new ArrayList<String>();
		for (ItemDef d : items.values()) {
			if (isTool(d.type)) {
				ToolMatDef m = tools.get(d.toolMat);
				if (m == null) {
					System.out.println("[Hylex] SKIPPED item '" + d.id + "' (" + d.type + " needs item." + d.id
							+ ".toolMaterial=<id> declared in toolMaterials=)");
					drop.add(d.id);
					continue;
				}
				float base = d.type.equals("sword") ? 4.0F : d.type.equals("pickaxe") ? 2.0F
						: d.type.equals("axe") ? 3.0F : d.type.equals("shovel") ? 1.0F : 0.0F;
				float dmg = Float.isNaN(d.damage) ? base + m.damage : d.damage;
				float eff = Float.isNaN(d.efficiency) ? m.efficiency : d.efficiency;
				int harvest = d.harvest >= 0 ? d.harvest : m.harvest;
				lines.add("ModMaterials.tool(" + lit(d.id) + ", " + m.durability + ", " + f(eff) + ", " + harvest + ", "
						+ f(dmg) + ", " + m.enchant + ", " + lit(m.repair) + ", "
						+ (d.ironOrBetter.isEmpty() ? harvest >= 2 : d.ironOrBetter.equals("true")) + ");");
			} else if (isBow(d.type)) {
				lines.add("ModMaterials.bow(" + lit(d.id) + ", " + d.durability + ", " + d.drawTicks + ", " + f(d.velocity)
						+ ", " + f(d.bowDamage) + ", " + d.bowEnchant + ", " + d.punch + ", " + d.flame + ", "
						+ lit(d.repair) + ", " + lit(d.ammo) + ");");
				for (int n = 0; n < 3; ++n) {
					if (!assets.containsKey("textures/items/" + d.id + "_pulling_" + n + ".png")) {
						System.out.println("[Hylex] WARNING: bow '" + d.id + "' has no textures/items/" + d.id + "_pulling_" + n
								+ ".png (the standby texture is shown while drawing)");
					}
				}
			} else if (isArmor(d.type)) {
				ArmorMatDef m = armors.get(d.armorMat);
				if (m == null) {
					System.out.println("[Hylex] SKIPPED item '" + d.id + "' (" + d.type + " needs item." + d.id
							+ ".armorMaterial=<id> declared in armorMaterials=)");
					drop.add(d.id);
					continue;
				}
				if (doneArmor.add(m.id)) {
					lines.add("ModMaterials.armor(" + lit(m.id) + ", " + m.durability + ", new int[] { " + m.defense[0]
							+ ", " + m.defense[1] + ", " + m.defense[2] + ", " + m.defense[3] + " }, " + m.enchant + ", "
							+ lit(m.repair) + ", " + lit(m.texture) + ", " + lit(m.setEffects) + ");");
					for (int layer = 1; layer <= 2; ++layer) {
						String t = "textures/models/armor/" + m.texture + "_layer_" + layer + ".png";
						if (!assets.containsKey(t)) {
							System.out.println("[Hylex] WARNING: armor material '" + m.id + "' has no " + t
									+ " (the worn armor would render with the missing-texture checkerboard)");
						}
					}
				}
			}
		}
		for (String id : drop) {
			items.remove(id);
		}
		return lines;
	}

	private static void writeItems(Path file, Map<String, ItemDef> items, List<String> gear) throws Exception {
		StringBuilder sb = new StringBuilder();
		sb.append("package hylex;\n\n");
		sb.append("import net.minecraft.client.renderer.entity.RenderItem;\n");
		sb.append("import net.minecraft.client.resources.model.ModelResourceLocation;\n");
		sb.append("import net.minecraft.creativetab.CreativeTabs;\n");
		sb.append("import net.minecraft.entity.player.EntityPlayer;\n");
		sb.append("import net.minecraft.init.Blocks;\n");
		sb.append("import net.minecraft.item.Item;\n");
		sb.append("import net.minecraft.item.ItemFood;\n");
		sb.append("import net.minecraft.item.ItemSeeds;\n");
		sb.append("import net.minecraft.item.ItemStack;\n");
		sb.append("import net.minecraft.util.BlockPos;\n");
		sb.append("import net.minecraft.util.EnumFacing;\n");
		sb.append("import net.minecraft.world.World;\n\n");
		sb.append("/**\n * AUTO-GENERATED by hylex-tools/GenerateMods.java - do not edit by hand.\n */\n");
		sb.append("public final class GeneratedItems {\n\n");
		sb.append("\tprivate GeneratedItems() {\n\t}\n\n");
		for (ItemDef d : items.values()) {
			sb.append("\tpublic static Item item_").append(d.id).append(";\n");
		}
		sb.append("\n\t/** The item declared under this id, or null. Used by ModItems (loot, rules). */\n");
		sb.append("\tpublic static Item byId(String id) {\n");
		for (ItemDef d : items.values()) {
			sb.append("\t\tif (").append(lit(d.id)).append(".equals(id)) {\n\t\t\treturn item_").append(d.id).append(";\n\t\t}\n");
		}
		sb.append("\t\treturn null;\n\t}\n");
		sb.append("\n\t/** Called at the end of Item.registerItems(). */\n\tpublic static void registerAll() {\n");
		sb.append("\t\tGeneratedBlocks.registerItemBlocks();\n");
sb.append("\t\tGeneratedFluids.registerItems();\n");
		for (String g : gear) {
			sb.append("\t\t").append(g).append("\n");
		}
		for (ItemDef d : items.values()) {
			sb.append("\t\t{\n");
			sb.append("\t\t\tfinal String displayName = ").append(lit(d.displayName)).append(";\n");
			if (!d.cls.isEmpty() || isGear(d.type)) {
				sb.append("\t\t\tItem f = new ").append(!d.cls.isEmpty() ? d.cls + "()" : gearCtor(d)).append(";\n");
				sb.append("\t\t\tModNames.item(f, displayName);\n");
				sb.append("\t\t\tf.setUnlocalizedName(").append(lit("hylex_" + d.id)).append(");\n");
				if (d.stackSet) {
					sb.append("\t\t\tf.setMaxStackSize(").append(d.stack).append(");\n");
				}
				String tabExpr = !d.tab.isEmpty() ? tabOf(d.tab)
						: (isGear(d.type) ? null : (d.type.equals("food") ? "CreativeTabs.tabFood" : "CreativeTabs.tabMaterials"));
				if (tabExpr != null) {
					sb.append("\t\t\tf.setCreativeTab(").append(tabExpr).append(");\n");
				}
				sb.append("\t\t\titem_").append(d.id).append(" = f;\n");
				sb.append("\t\t\tItem.registerModItem(").append(d.numId).append(", ").append(lit(d.id)).append(", f);\n");
				sb.append("\t\t}\n");
				continue;
			}
			if (d.type.equals("seeds")) {
				sb.append("\t\t\tItemSeeds f = new ItemSeeds(GeneratedBlocks.block_").append(d.crop)
						.append(", Blocks.farmland) {\n");
			} else if (d.type.equals("material")) {
				sb.append("\t\t\tItem f = new Item() {\n");
			} else {
				sb.append("\t\t\tItemFood f = new ItemFood(").append(d.hunger).append(", ").append(d.saturation)
						.append("F, false) {\n");
			}
			sb.append("\t\t\t\t@Override\n\t\t\t\tpublic String getItemStackDisplayName(ItemStack stack) {\n");
			sb.append("\t\t\t\t\treturn displayName;\n\t\t\t\t}\n");
			sb.append("\t\t\t\t@Override\n\t\t\t\tpublic ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {\n");
			sb.append("\t\t\t\t\tModEvents.itemUsed(player, stack);\n");
			if (!d.gui.isEmpty()) {
				sb.append("\t\t\t\t\tif (!world.isRemote) {\n\t\t\t\t\t\tModGuis.open(player, ").append(lit(d.gui)).append(", null);\n\t\t\t\t\t}\n");
			}
			sb.append("\t\t\t\t\treturn super.onItemRightClick(stack, world, player);\n\t\t\t\t}\n");
			sb.append("\t\t\t\t@Override\n\t\t\t\tpublic boolean onItemUse(ItemStack stack, EntityPlayer player, World world, BlockPos pos, EnumFacing side, float hx, float hy, float hz) {\n");
			sb.append("\t\t\t\t\tModEvents.itemUsed(player, stack);\n\t\t\t\t\treturn super.onItemUse(stack, player, world, pos, side, hx, hy, hz);\n\t\t\t\t}\n");
			sb.append("\t\t\t};\n");
			sb.append("\t\t\tf.setUnlocalizedName(").append(lit("hylex_" + d.id)).append(");\n");
			sb.append("\t\t\tf.setMaxStackSize(").append(d.stack).append(");\n");
			if (d.type.equals("seeds") || d.type.equals("material")) {
				sb.append("\t\t\tf.setCreativeTab(").append(d.tab.isEmpty() ? "CreativeTabs.tabMaterials" : tabOf(d.tab)).append(");\n");
			} else {
				if (d.alwaysEdible) {
					sb.append("\t\t\tf.setAlwaysEdible();\n");
				}
				sb.append("\t\t\tf.setCreativeTab(").append(d.tab.isEmpty() ? "CreativeTabs.tabFood" : tabOf(d.tab)).append(");\n");
			}
			sb.append("\t\t\titem_").append(d.id).append(" = f;\n");
			sb.append("\t\t\tItem.registerModItem(").append(d.numId).append(", ").append(lit(d.id)).append(", f);\n");
			sb.append("\t\t}\n");
		}
		sb.append("\t}\n\n");
		sb.append("\t/** Called at the end of RenderItem.registerItems(). */\n");
		sb.append("\tpublic static void registerModels(RenderItem renderItem) {\n");
		sb.append("\t\tGeneratedBlocks.registerModels(renderItem);\n");
sb.append("\t\tGeneratedFluids.registerModels(renderItem);\n");
		for (ItemDef d : items.values()) {
			sb.append("\t\trenderItem.getItemModelMesher().register(item_").append(d.id)
					.append(", 0, new ModelResourceLocation(").append(lit(d.id)).append(", \"inventory\"));\n");
		}
		sb.append("\t}\n}\n");
		Files.write(file, sb.toString().getBytes(StandardCharsets.UTF_8));
		System.out.println("[Hylex] Wrote " + items.size() + " item(s) to " + file);
	}

	private static String f(float v) {
		return String.valueOf(v) + "F";
	}

	private static void writeBlocks(Path file, Map<String, BlockDef> blocks, Map<String, ItemDef> items)
			throws Exception {
		StringBuilder sb = new StringBuilder();
		sb.append("package hylex;\n\n");
		sb.append("import net.minecraft.block.Block;\n");
		sb.append("import net.minecraft.block.material.Material;\n");
		sb.append("import net.minecraft.client.renderer.entity.RenderItem;\n");
		sb.append("import net.minecraft.client.resources.model.ModelResourceLocation;\n");
		sb.append("import net.minecraft.creativetab.CreativeTabs;\n");
		sb.append("import net.minecraft.item.Item;\n");
		sb.append("import net.minecraft.item.ItemBlock;\n");
		sb.append("import net.minecraft.item.ItemStack;\n");
		sb.append("import net.minecraft.util.EnumWorldBlockLayer;\n\n");
		sb.append("/**\n * AUTO-GENERATED by hylex-tools/GenerateMods.java - do not edit by hand.\n */\n");
		sb.append("public final class GeneratedBlocks {\n\n");
		sb.append("\tprivate GeneratedBlocks() {\n\t}\n\n");
		for (BlockDef d : blocks.values()) {
			sb.append("\tpublic static Block block_").append(d.id).append(";\n");
		}
		sb.append("\n\t/** The block declared under this id (blocks=, crops=, plants=), or null. Used by ModBiome. */\n");
		sb.append("\tpublic static Block byId(String id) {\n");
		for (BlockDef d : blocks.values()) {
			sb.append("\t\tif (").append(lit(d.id)).append(".equals(id)) {\n\t\t\treturn block_").append(d.id)
					.append(";\n\t\t}\n");
		}
		sb.append("\t\treturn null;\n\t}\n");
		sb.append("\n\t/** Called from Block.registerBlocks(), before the block state ids are built. */\n");
		sb.append("\tpublic static void registerAll() {\n");
sb.append("\t\tGeneratedFluids.registerBlocks();\n");
		for (BlockDef d : blocks.values()) {
			sb.append("\t\t{\n");
			if (!d.crop && !d.plant && !d.cls.isEmpty()) {
				sb.append("\t\t\tBlock b = new ").append(d.cls).append("();\n");
				if (d.hasHard) {
					sb.append("\t\t\tnet.minecraft.block.ModBlockAccess.hardness(b, ").append(f(d.hardness)).append(");\n");
				}
				if (d.hasRes) {
					sb.append("\t\t\tnet.minecraft.block.ModBlockAccess.resistance(b, ").append(f(d.resistance)).append(");\n");
				}
				if (d.hasSound) {
					sb.append("\t\t\tnet.minecraft.block.ModBlockAccess.sound(b, ").append(soundOf(d.sound)).append(");\n");
				}
				if (d.hasBounds) {
					sb.append("\t\t\tnet.minecraft.block.ModBlockAccess.bounds(b");
					for (int i = 0; i < 6; ++i) {
						sb.append(", ").append(f(d.bounds[i] / 16.0F));
					}
					sb.append(");\n");
				}
				sb.append("\t\t\tb.setCreativeTab(").append(tabOf(d.tab)).append(");\n");
			} else if (d.crop) {
				sb.append("\t\t\tBlock b = new ModCrop(").append(lit(d.seed)).append(", ").append(lit(d.produce))
						.append(", ").append(d.produceMin).append(", ").append(d.produceMax).append(", ")
						.append(d.seedMin).append(", ").append(d.seedMax).append(", ").append(f(d.growthChance)).append(");\n");
			} else if (d.plant) {
				sb.append("\t\t\tBlock b = new ModPlant(").append(soundOf(d.sound)).append(", ").append(f(d.hardness));
				for (int i = 0; i < 6; ++i) {
					sb.append(", ").append(f(d.bounds[i] / 16.0F));
				}
				sb.append(");\n");
				sb.append("\t\t\tb.setCreativeTab(").append(tabOf(d.tab)).append(");\n");
			} else {
				sb.append("\t\t\tBlock b = new ModBlock(").append(matOf(d.material)).append(", ").append(f(d.hardness))
						.append(", ").append(f(d.resistance)).append(", ").append(soundOf(d.sound)).append(", ")
						.append(d.opaque).append(", ").append(layerOf(d.layer));
				for (int i = 0; i < 6; ++i) {
					sb.append(", ").append(f(d.bounds[i] / 16.0F));
				}
				sb.append(");\n");
				sb.append("\t\t\tb.setCreativeTab(").append(tabOf(d.tab)).append(");\n");
			}
			if (!d.crop) {
				if (d.light >= 0) {
					sb.append("\t\t\tnet.minecraft.block.ModBlockAccess.light(b, ").append(f(d.light / 15.0F)).append(");\n");
				}
				if (d.lightOpacity >= 0) {
					sb.append("\t\t\tnet.minecraft.block.ModBlockAccess.opacity(b, ").append(d.lightOpacity).append(");\n");
				}
				if (d.slip >= 0.0F) {
					sb.append("\t\t\tnet.minecraft.block.ModBlockAccess.slipperiness(b, ").append(f(d.slip)).append(");\n");
				}
				if (!d.plant && d.cls.isEmpty() && !d.drop.isEmpty()) {
					sb.append("\t\t\t((ModBlock) b).drop(").append(lit(d.drop)).append(", ").append(d.dropMin).append(", ")
							.append(d.dropMax).append(");\n");
				}
			}
			if (!d.crop && d.needsIron) {
				sb.append("\t\t\tModHarvest.needIron(b);\n");
			}
			if (!d.crop && !d.plant && d.cls.isEmpty() && !d.gui.isEmpty()) {
				sb.append("\t\t\t((ModBlock) b).gui(").append(lit(d.gui)).append(");\n");
			}
			sb.append("\t\t\tb.setUnlocalizedName(").append(lit("hylex_" + d.id)).append(");\n");
			sb.append("\t\t\tblock_").append(d.id).append(" = b;\n");
			sb.append("\t\t\tBlock.registerModBlock(").append(d.numId).append(", ").append(lit(d.id)).append(", b);\n");
			sb.append("\t\t}\n");
		}
		sb.append("\t}\n\n");
		sb.append("\t/** Called from GeneratedItems.registerAll(): the item form of each (non-crop) block. */\n");
		sb.append("\tpublic static void registerItemBlocks() {\n");
		for (BlockDef d : blocks.values()) {
			if (d.crop) {
				continue;
			}
			sb.append("\t\t{\n");
			sb.append("\t\t\tfinal String displayName = ").append(lit(d.displayName)).append(";\n");
			if (!d.itemCls.isEmpty()) {
				sb.append("\t\t\tItem ib = new ").append(d.itemCls).append("(block_").append(d.id).append(");\n");
				sb.append("\t\t\tModNames.item(ib, displayName);\n");
				sb.append("\t\t\tItem.registerModItemBlock(block_").append(d.id).append(", ib);\n");
				sb.append("\t\t}\n");
				continue;
			}
			sb.append("\t\t\tItemBlock ib = new ItemBlock(block_").append(d.id).append(") {\n");
			sb.append("\t\t\t\t@Override\n\t\t\t\tpublic String getItemStackDisplayName(ItemStack stack) {\n");
			sb.append("\t\t\t\t\treturn displayName;\n\t\t\t\t}\n\t\t\t};\n");
			sb.append("\t\t\tItem.registerModItemBlock(block_").append(d.id).append(", ib);\n");
			sb.append("\t\t}\n");
		}
		sb.append("\t}\n\n");
		sb.append("\t/** Called from GeneratedItems.registerModels(). */\n");
		sb.append("\tpublic static void registerModels(RenderItem renderItem) {\n");
		for (BlockDef d : blocks.values()) {
			if (d.crop) {
				continue;
			}
			sb.append("\t\trenderItem.getItemModelMesher().register(Item.getItemFromBlock(block_").append(d.id)
					.append("), 0, new ModelResourceLocation(").append(lit(d.id)).append(", \"inventory\"));\n");
		}
		sb.append("\t}\n}\n");
		Files.write(file, sb.toString().getBytes(StandardCharsets.UTF_8));
		System.out.println("[Hylex] Wrote " + blocks.size() + " block(s) to " + file);
	}

	private static String normBiome(String s) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < s.length(); ++i) {
			char c = Character.toLowerCase(s.charAt(i));
			if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '+') {
				sb.append(c);
			}
		}
		return sb.toString();
	}

	private static void readMobs(Properties p, Path jar, Map<String, MobDef> out) {
		for (String id : ids(p, "mobs")) {
			if (!validId(id, "mob", jar)) {
				continue;
			}
			if (out.containsKey(id)) {
				System.out.println("[Hylex] WARNING: mob '" + id + "' is declared by more than one jar, using "
						+ jar.getFileName());
			}
			String k = "mob." + id + ".";
			MobDef d = new MobDef();
			d.id = id;
			d.displayName = p.getProperty(k + "name", id).trim();
			d.entityClass = p.getProperty(k + "entity", "").trim();
			d.rendererClass = p.getProperty(k + "renderer", "").trim();
			if (!d.entityClass.matches("[A-Za-z0-9_.$]+") || !d.rendererClass.matches("[A-Za-z0-9_.$]+")) {
				System.out.println("[Hylex] SKIPPED mob '" + id + "' (needs mob." + id + ".entity=<full class name> and mob."
						+ id + ".renderer=<full class name>, both shipped under java/ in the jar)");
				continue;
			}
			List<String> biomes = new ArrayList<String>();
			for (String b : ids(p, k + "biomes")) {
				String n = normBiome(b);
				if (n.matches("[0-9]+")) {
					biomes.add(n);
				} else {
					biomes.add(n);
				}
			}
			d.biomes = biomes.toArray(new String[0]);
			if (d.biomes.length == 0) {
				System.out.println("[Hylex] WARNING: mob '" + id + "' has no mob." + id
						+ ".biomes=..., it will only appear from its spawn egg");
			}
			d.spawnType = p.getProperty(k + "spawnType", "creature").trim().toLowerCase();
			if (!java.util.Arrays.asList(SPAWN_TYPES).contains(d.spawnType)) {
				System.out.println("[Hylex] WARNING: mob '" + id + "' spawnType '" + d.spawnType
						+ "' unknown (creature, monster, water, ambient), using creature");
				d.spawnType = "creature";
			}
			d.weight = Integer.parseInt(p.getProperty(k + "weight", "8").trim());
			d.minGroup = Integer.parseInt(p.getProperty(k + "minGroup", "1").trim());
			d.maxGroup = Math.max(d.minGroup, Integer.parseInt(p.getProperty(k + "maxGroup", "2").trim()));
			d.health = Double.parseDouble(p.getProperty(k + "health", "55").trim());
			d.damage = Double.parseDouble(p.getProperty(k + "damage", "8").trim());
			d.speed = Double.parseDouble(p.getProperty(k + "speed", "0.25").trim());
			d.dropItem = p.getProperty(k + "drop", "").trim();
			d.dropMin = Integer.parseInt(p.getProperty(k + "dropMin", "1").trim());
			d.dropMax = Math.max(d.dropMin, Integer.parseInt(p.getProperty(k + "dropMax", "2").trim()));
			String[] egg = p.getProperty(k + "egg", "0x5C4033,0xC8A37A").split(",");
			try {
				d.eggPrimary = Integer.decode(egg[0].trim()).intValue();
				d.eggSecondary = Integer.decode(egg[1].trim()).intValue();
			} catch (RuntimeException ex) {
				System.out.println("[Hylex] WARNING: mob '" + id + "' egg needs two colours like 0x5C4033,0xC8A37A");
				d.eggPrimary = 0x5C4033;
				d.eggSecondary = 0xC8A37A;
			}
			out.put(id, d);
			System.out.println("[Hylex]   mob '" + id + "' (" + d.displayName + ", " + d.entityClass + ", " + d.spawnType
					+ ", biomes " + java.util.Arrays.toString(d.biomes) + ")");
		}
	}

	private static void checkMobs(Map<String, MobDef> mobs, Map<String, ItemDef> items) {
		Map<String, String> typeUser = new TreeMap<String, String>();
		List<String> drop = new ArrayList<String>();
		for (MobDef d : mobs.values()) {
			String other = typeUser.get(d.entityClass);
			if (other != null) {
				System.out.println("[Hylex] SKIPPED mob '" + d.id + "' (entity class " + d.entityClass
						+ " is already used by mob '" + other + "')");
				drop.add(d.id);
				continue;
			}
			typeUser.put(d.entityClass, d.id);
			for (String b : d.biomes) {
				if (!knownBiome(b)) {
					System.out.println("[Hylex] WARNING: mob '" + d.id + "' biome '" + b
							+ "' is not a vanilla or jar biome name (typo?), keeping it anyway");
				}
			}
			if (!d.dropItem.isEmpty() && !items.containsKey(d.dropItem)) {
				System.out.println("[Hylex] WARNING: mob '" + d.id + "' drop item '" + d.dropItem
						+ "' is not declared in items= (fine if it is a vanilla item id)");
			}
		}
		for (String id : drop) {
			mobs.remove(id);
		}
	}

	private static void assignMobIds(Map<String, MobDef> mobs) {
		Set<Integer> used = new HashSet<Integer>();
		int capacity = MOB_ID_MAX - MOB_ID_MIN + 1;
		List<String> over = new ArrayList<String>();
		for (MobDef d : mobs.values()) {
			if (used.size() >= capacity) {
				System.out.println("[Hylex] SKIPPED mob '" + d.id + "' (all " + capacity + " mob ids are taken)");
				over.add(d.id);
				continue;
			}
			d.numId = pick(d.id, MOB_ID_MIN, MOB_ID_MAX, used);
		}
		for (String id : over) {
			mobs.remove(id);
		}
	}

	private static void checkClasses(Map<String, ItemDef> items, Map<String, BlockDef> blocks,
			Map<String, byte[]> sources) {
		for (ItemDef d : items.values()) {
			if (!d.cls.isEmpty() && !sources.containsKey(d.cls.replace('.', '/') + ".java")) {
				System.out.println("[Hylex] WARNING: item '" + d.id + "' class " + d.cls + " has no java/"
						+ d.cls.replace('.', '/') + ".java inside a jar (fine only if it already exists in the game)");
			}
		}
		for (BlockDef d : blocks.values()) {
			if (!d.cls.isEmpty() && !sources.containsKey(d.cls.replace('.', '/') + ".java")) {
				System.out.println("[Hylex] WARNING: block '" + d.id + "' class " + d.cls + " has no java/"
						+ d.cls.replace('.', '/') + ".java inside a jar (fine only if it already exists in the game)");
			}
		}
	}

	private static void readMains(Properties p, List<String> out) {
		for (String c : ids(p, "main")) {
			if (c.matches("[A-Za-z0-9_.$]+")) {
				if (!out.contains(c)) {
					out.add(c);
				}
			} else {
				System.out.println("[Hylex] WARNING: main '" + c + "' ignored (needs a full class name like my.pkg.MyMod)");
			}
		}
	}

	private static void writeMains(Path file, List<String> mains, Map<String, byte[]> sources) throws Exception {
		StringBuilder sb = new StringBuilder();
		sb.append("package hylex;\n\n");
		sb.append("final class GeneratedMains {\n\n");
		sb.append("\tprivate GeneratedMains() {\n\t}\n\n");
		sb.append("\tstatic void registerAll() {\n");
		for (String c : mains) {
			if (!sources.containsKey(c.replace('.', '/') + ".java")) {
				System.out.println("[Hylex] WARNING: main " + c + " has no java/" + c.replace('.', '/')
						+ ".java inside a jar (fine only if it already exists in the game)");
			}
			sb.append("\t\tModMains.add(new ").append(c).append("());\n");
		}
		sb.append("\t}\n}\n");
		Files.write(file, sb.toString().getBytes(StandardCharsets.UTF_8));
		System.out.println("[Hylex] Wrote " + mains.size() + " main class(es) to " + file);
	}

	private static void readGuis(Properties p, List<String> out) {
		for (String c : ids(p, "guis")) {
			if (c.matches("[A-Za-z0-9_.$]+")) {
				if (!out.contains(c)) {
					out.add(c);
				}
			} else {
				System.out.println("[Hylex] WARNING: gui '" + c + "' ignored (needs a full class name like my.pkg.MyGui)");
			}
		}
	}

	private static void checkGuis(List<String> guis, Map<String, byte[]> sources) {
		for (String c : guis) {
			if (!sources.containsKey(c.replace('.', '/') + ".java")) {
				System.out.println("[Hylex] WARNING: gui " + c + " has no java/" + c.replace('.', '/')
						+ ".java inside a jar (fine only if it already exists in the game)");
			}
		}
	}

	private static void writeGuis(Path file, List<String> guis) throws Exception {
		StringBuilder sb = new StringBuilder();
		sb.append("package hylex;\n\n");
		sb.append("final class GeneratedGuis {\n\n");
		sb.append("\tprivate GeneratedGuis() {\n\t}\n\n");
		sb.append("\tstatic void registerAll() {\n");
		for (String c : guis) {
			sb.append("\t\tModGuis.register(new ").append(c).append("());\n");
		}
		sb.append("\t}\n}\n");
		Files.write(file, sb.toString().getBytes(StandardCharsets.UTF_8));
		System.out.println("[Hylex] Wrote " + guis.size() + " gui(s) to " + file);
	}

	private static void readHooks(Properties p, List<String> out) {
		for (String c : ids(p, "hooks")) {
			if (c.matches("[A-Za-z0-9_.$]+")) {
				if (!out.contains(c)) {
					out.add(c);
				}
			} else {
				System.out.println("[Hylex] WARNING: hook '" + c + "' ignored (needs a full class name like my.pkg.MyHook)");
			}
		}
	}

	private static void checkHooks(List<String> hooks, Map<String, byte[]> sources) {
		for (String c : hooks) {
			if (!sources.containsKey(c.replace('.', '/') + ".java")) {
				System.out.println("[Hylex] WARNING: hook " + c + " has no java/" + c.replace('.', '/')
						+ ".java inside a jar (fine only if it already exists in the game)");
			}
		}
	}

	private static void writeHooks(Path file, List<String> hooks) throws Exception {
		StringBuilder sb = new StringBuilder();
		sb.append("package hylex;\n\n");
		sb.append("final class GeneratedHooks {\n\n");
		sb.append("\tprivate GeneratedHooks() {\n\t}\n\n");
		sb.append("\tstatic void registerAll() {\n");
		for (String c : hooks) {
			sb.append("\t\tModHooks.register(new ").append(c).append("());\n");
		}
		sb.append("\t}\n}\n");
		Files.write(file, sb.toString().getBytes(StandardCharsets.UTF_8));
		System.out.println("[Hylex] Wrote " + hooks.size() + " hook(s) to " + file);
	}

	private static void checkMobAssets(Map<String, byte[]> assets, Map<String, byte[]> sources,
			Map<String, MobDef> mobs) {
		for (MobDef d : mobs.values()) {
			if (!assets.containsKey("textures/entity/" + d.id + ".png")) {
				System.out.println("[Hylex] WARNING: mob '" + d.id + "' has no textures/entity/" + d.id + ".png");
			}
			for (String cls : new String[] { d.entityClass, d.rendererClass }) {
				if (!sources.containsKey(cls.replace('.', '/') + ".java")) {
					System.out.println("[Hylex] WARNING: mob '" + d.id + "' class " + cls + " has no java/"
							+ cls.replace('.', '/') + ".java inside a jar (fine only if it already exists in the game)");
				}
			}
		}
	}

	private static void writeMobs(Path file, Map<String, MobDef> mobs) throws Exception {
		StringBuilder sb = new StringBuilder();
		sb.append("package hylex;\n\n");
		sb.append("import java.util.Map;\n\n");
		sb.append("import net.minecraft.client.renderer.entity.Render;\n");
		sb.append("import net.minecraft.client.renderer.entity.RenderManager;\n");
		sb.append("import net.minecraft.entity.Entity;\n");
		sb.append("import net.minecraft.entity.EntityList;\n\n");
		sb.append("/**\n * AUTO-GENERATED by hylex-tools/GenerateMods.java - do not edit by hand.\n */\n");
		sb.append("public final class GeneratedMobs {\n\n");
		sb.append("\tprivate GeneratedMobs() {\n\t}\n\n");
		sb.append("\t/** Called at the end of EntityList's static initialiser. */\n");
		sb.append("\tpublic static void registerEntities() {\n");
		for (MobDef d : mobs.values()) {
			sb.append("\t\t{\n");
			sb.append("\t\t\tModMobs.MobConfig c = new ModMobs.MobConfig();\n");
			sb.append("\t\t\tc.name = ").append(lit(d.displayName)).append(";\n");
			sb.append("\t\t\tc.dropItem = ").append(lit(d.dropItem)).append(";\n");
			sb.append("\t\t\tc.dropMin = ").append(d.dropMin).append(";\n");
			sb.append("\t\t\tc.dropMax = ").append(d.dropMax).append(";\n");
			sb.append("\t\t\tc.health = ").append(d.health).append(";\n");
			sb.append("\t\t\tc.damage = ").append(d.damage).append(";\n");
			sb.append("\t\t\tc.speed = ").append(d.speed).append(";\n");
			sb.append("\t\t\tModMobs.setConfig(").append(lit(d.id)).append(", c);\n");
			sb.append("\t\t\tEntityList.registerModEntity(").append(d.entityClass).append(".class, ")
					.append(d.entityClass).append("::new, ").append(lit("hylex_" + d.id)).append(", ").append(d.numId).append(", ")
					.append(d.eggPrimary).append(", ").append(d.eggSecondary).append(");\n");
			sb.append("\t\t}\n");
		}
		sb.append("\t}\n\n");
		sb.append("\t/** Display name of a mod mob by its registered name (hylex_<id>), or null. Used by spawn eggs. */\n");
		sb.append("\tpublic static String displayName(String entityName) {\n");
		for (MobDef d : mobs.values()) {
			sb.append("\t\tif (").append(lit("hylex_" + d.id)).append(".equals(entityName)) {\n\t\t\treturn ")
					.append(lit(d.displayName)).append(";\n\t\t}\n");
		}
		sb.append("\t\treturn null;\n\t}\n\n");
		sb.append("\t/** Called from the RenderManager constructor. */\n");
		sb.append("\tpublic static void registerRenderers(RenderManager mgr,\n");
		sb.append("\t\t\tMap<Class<? extends Entity>, Render<? extends Entity>> renderers) {\n");
		for (MobDef d : mobs.values()) {
			sb.append("\t\trenderers.put(").append(d.entityClass).append(".class, new ").append(d.rendererClass)
					.append("(mgr));\n");
		}
		sb.append("\t}\n\n");
		sb.append("\t/** Called at the end of BiomeGenBase's static initialiser, after every biome (and mutation) exists. */\n");
		sb.append("\tpublic static void registerBiomes() {\n");
		for (MobDef d : mobs.values()) {
			if (d.biomes.length == 0) {
				continue;
			}
			sb.append("\t\tModMobs.addSpawn(").append(d.entityClass).append(".class, ModMobs.typeOf(")
					.append(lit(d.spawnType)).append("), ").append(d.weight).append(", ")
					.append(d.minGroup).append(", ").append(d.maxGroup).append(", new String[] { ");
			for (int i = 0; i < d.biomes.length; ++i) {
				sb.append(i > 0 ? ", " : "").append(lit(d.biomes[i]));
			}
			sb.append(" });\n");
		}
		sb.append("\t}\n}\n");
		Files.write(file, sb.toString().getBytes(StandardCharsets.UTF_8));
		System.out.println("[Hylex] Wrote " + mobs.size() + " mob(s) to " + file);
	}

	private static List<String> listOggs(Path jar) throws Exception {
		List<String> out = new ArrayList<String>();
		try (ZipFile zf = new ZipFile(jar.toFile())) {
			Enumeration<? extends ZipEntry> en = zf.entries();
			while (en.hasMoreElements()) {
				ZipEntry e = en.nextElement();
				String n = e.getName();
				if (!e.isDirectory() && n.startsWith("sounds/") && n.endsWith(".ogg") && wantedAsset(n)) {
					out.add(n.substring("sounds/".length(), n.length() - ".ogg".length()));
				}
			}
		}
		Collections.sort(out);
		return out;
	}

	private static void readSounds(Properties p, Path jar, Map<String, SoundDef> out) throws Exception {
		String[] declared = ids(p, "sounds");
		if (declared.length == 0) {
			return;
		}
		List<String> oggs = listOggs(jar);
		for (String id : declared) {
			if (!id.matches("[a-z0-9_.]+")) {
				System.out.println("[Hylex] SKIPPED sound '" + id + "' in " + jar.getFileName()
						+ " (id may only contain a-z, 0-9, _ and .)");
				continue;
			}
			if (out.containsKey(id)) {
				System.out.println("[Hylex] WARNING: sound '" + id + "' is declared by more than one jar, using "
						+ jar.getFileName());
			}
			String k = "sound." + id + ".";
			SoundDef d = new SoundDef();
			d.id = id;
			d.category = p.getProperty(k + "category", "neutral").trim().toLowerCase();
			if (!java.util.Arrays.asList(SOUND_CATEGORIES).contains(d.category)) {
				System.out.println("[Hylex] WARNING: sound '" + id + "' category '" + d.category + "' is not one of "
						+ java.util.Arrays.toString(SOUND_CATEGORIES) + ", using neutral");
				d.category = "neutral";
			}
			try {
				d.volume = Float.parseFloat(p.getProperty(k + "volume", "1").trim());
				d.pitch = Float.parseFloat(p.getProperty(k + "pitch", "1").trim());
			} catch (NumberFormatException ex) {
				System.out.println("[Hylex] WARNING: sound '" + id + "' has a bad volume/pitch number, using 1");
				d.volume = 1.0F;
				d.pitch = 1.0F;
			}
			String[] listed = ids(p, k + "files");
			if (listed.length > 0) {
				for (String f : listed) {
					if (f.startsWith("sounds/")) {
						f = f.substring("sounds/".length());
					}
					if (f.endsWith(".ogg")) {
						f = f.substring(0, f.length() - ".ogg".length());
					}
					d.files.add(f);
				}
			} else {
				String base = id.replace('.', '_');
				for (String o : oggs) {
					String leaf = o.substring(o.lastIndexOf('/') + 1);
					if (leaf.equals(base)
							|| (leaf.startsWith(base + "_") && leaf.substring(base.length() + 1).matches("[0-9]+"))) {
						d.files.add(o);
					}
				}
			}
			out.put(id, d);
		}
	}

	private static int oggChannels(byte[] d) {
		for (int i = 0; i + 12 < d.length && i < 200; ++i) {
			if (d[i] == 1 && d[i + 1] == 'v' && d[i + 2] == 'o' && d[i + 3] == 'r' && d[i + 4] == 'b'
					&& d[i + 5] == 'i' && d[i + 6] == 's') {
				return d[i + 11] & 0xFF;
			}
		}
		return -1;
	}

	private static void checkSounds(Map<String, byte[]> assets, Map<String, SoundDef> sounds) {
		List<String> drop = new ArrayList<String>();
		for (SoundDef d : sounds.values()) {
			List<String> ok = new ArrayList<String>();
			for (String f : d.files) {
				if (!f.matches("[a-z0-9_/-]+") || f.contains("//") || f.startsWith("/")) {
					System.out.println("[Hylex] WARNING: sound '" + d.id + "' file '" + f
							+ "' skipped (lower case a-z, 0-9, _ - and / only, no extension)");
					continue;
				}
				byte[] data = assets.get("sounds/" + f + ".ogg");
				if (data == null) {
					System.out.println("[Hylex] WARNING: sound '" + d.id + "' needs sounds/" + f
							+ ".ogg but no jar has it (or it is not a valid .ogg)");
					continue;
				}
				if (oggChannels(data) > 1) {
					System.out.println("[Hylex] WARNING: sounds/" + f + ".ogg is stereo - Minecraft only plays mono "
							+ "sounds positionally (volume falls off with distance), stereo ones are heard at full volume everywhere");
				}
				ok.add(f);
			}
			d.files = ok;
			if (ok.isEmpty()) {
				System.out.println("[Hylex] SKIPPED sound '" + d.id + "' (no usable .ogg files)");
				drop.add(d.id);
			} else {
				System.out.println("[Hylex]   sound 'hylex." + d.id + "' (" + d.category + ", " + ok.size() + " file(s))");
			}
		}
		for (String id : drop) {
			sounds.remove(id);
		}
	}

	@SuppressWarnings("unchecked")
	private static void writeSounds(Path resRoot, Map<String, SoundDef> sounds) throws Exception {
		Path file = resRoot.resolve("sounds.json");
		if (!Files.isRegularFile(file)) {
			if (!sounds.isEmpty()) {
				System.out.println("[Hylex] WARNING: " + file + " not found - sound events NOT registered "
						+ "(the .ogg files were still copied). Pass the correct resources path as the 3rd argument.");
			}
			return;
		}
		String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
		Map<String, Object> root;
		try {
			Object parsed = new Json(text).parse();
			if (!(parsed instanceof Map)) {
				throw new IllegalStateException("top level is not an object");
			}
			root = (Map<String, Object>) parsed;
		} catch (RuntimeException ex) {
			System.out.println("[Hylex] ERROR: could not parse " + file + " (" + ex.getMessage() + ") - left untouched");
			return;
		}
		for (java.util.Iterator<String> it = root.keySet().iterator(); it.hasNext();) {
			if (it.next().startsWith(SOUND_PREFIX)) {
				it.remove();
			}
		}
		for (SoundDef d : sounds.values()) {
			Map<String, Object> event = new java.util.LinkedHashMap<String, Object>();
			event.put("category", d.category);
			List<Object> list = new ArrayList<Object>();
			for (String f : d.files) {
				if (d.volume == 1.0F && d.pitch == 1.0F) {
					list.add(f);
				} else {
					Map<String, Object> s = new java.util.LinkedHashMap<String, Object>();
					s.put("name", f);
					if (d.volume != 1.0F) {
						s.put("volume", new Json.Raw(Float.toString(d.volume)));
					}
					if (d.pitch != 1.0F) {
						s.put("pitch", new Json.Raw(Float.toString(d.pitch)));
					}
					list.add(s);
				}
			}
			event.put("sounds", list);
			root.put(SOUND_PREFIX + d.id, event);
		}
		StringBuilder sb = new StringBuilder();
		Json.write(sb, root, 0);
		String out = sb.toString();
		boolean crlf = text.contains("\r\n");
		if (text.endsWith("\n")) {
			out += "\n";
		}
		if (crlf) {
			out = out.replace("\n", "\r\n");
		}
		if (!out.equals(text)) {
			Files.write(file, out.getBytes(StandardCharsets.UTF_8));
			System.out.println("[Hylex] Updated " + file + " (" + sounds.size() + " mod sound event(s))");
		}
	}

	private static final class Json {
		static final class Raw {
			final String text;

			Raw(String text) {
				this.text = text;
			}
		}

		private final String s;
		private int i;

		Json(String s) {
			this.s = s;
		}

		Object parse() {
			Object v = value();
			ws();
			if (i != s.length()) {
				throw new IllegalStateException("unexpected data at " + i);
			}
			return v;
		}

		private void ws() {
			while (i < s.length() && Character.isWhitespace(s.charAt(i))) {
				++i;
			}
		}

		private char next() {
			if (i >= s.length()) {
				throw new IllegalStateException("unexpected end of file");
			}
			return s.charAt(i++);
		}

		private Object value() {
			ws();
			char c = next();
			if (c == '{') {
				Map<String, Object> m = new java.util.LinkedHashMap<String, Object>();
				ws();
				if (i < s.length() && s.charAt(i) == '}') {
					++i;
					return m;
				}
				while (true) {
					ws();
					if (next() != '"') {
						throw new IllegalStateException("expected a key at " + (i - 1));
					}
					String k = string();
					ws();
					if (next() != ':') {
						throw new IllegalStateException("expected ':' at " + (i - 1));
					}
					m.put(k, value());
					ws();
					char d = next();
					if (d == '}') {
						return m;
					}
					if (d != ',') {
						throw new IllegalStateException("expected ',' or '}' at " + (i - 1));
					}
				}
			}
			if (c == '[') {
				List<Object> l = new ArrayList<Object>();
				ws();
				if (i < s.length() && s.charAt(i) == ']') {
					++i;
					return l;
				}
				while (true) {
					l.add(value());
					ws();
					char d = next();
					if (d == ']') {
						return l;
					}
					if (d != ',') {
						throw new IllegalStateException("expected ',' or ']' at " + (i - 1));
					}
				}
			}
			if (c == '"') {
				return string();
			}
			int start = i - 1;
			while (i < s.length() && ",]} \t\r\n".indexOf(s.charAt(i)) < 0) {
				++i;
			}
			String lit = s.substring(start, i);
			if (lit.isEmpty()) {
				throw new IllegalStateException("bad value at " + start);
			}
			return new Raw(lit);
		}

		private String string() {
			StringBuilder sb = new StringBuilder();
			while (true) {
				char c = next();
				if (c == '"') {
					return sb.toString();
				}
				if (c != '\\') {
					sb.append(c);
					continue;
				}
				char e = next();
				switch (e) {
				case 'n':
					sb.append('\n');
					break;
				case 't':
					sb.append('\t');
					break;
				case 'r':
					sb.append('\r');
					break;
				case 'b':
					sb.append('\b');
					break;
				case 'f':
					sb.append('\f');
					break;
				case 'u':
					sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
					i += 4;
					break;
				default:
					sb.append(e);
				}
			}
		}

		@SuppressWarnings("unchecked")
		static void write(StringBuilder sb, Object v, int depth) {
			if (v instanceof Map) {
				Map<String, Object> m = (Map<String, Object>) v;
				if (m.isEmpty()) {
					sb.append("{}");
					return;
				}
				sb.append("{\n");
				int n = 0;
				for (Map.Entry<String, Object> e : m.entrySet()) {
					indent(sb, depth + 1);
					quote(sb, e.getKey());
					sb.append(": ");
					write(sb, e.getValue(), depth + 1);
					sb.append(++n < m.size() ? ",\n" : "\n");
				}
				indent(sb, depth);
				sb.append('}');
			} else if (v instanceof List) {
				List<Object> l = (List<Object>) v;
				if (l.isEmpty()) {
					sb.append("[]");
					return;
				}
				sb.append("[\n");
				for (int n = 0; n < l.size(); ++n) {
					indent(sb, depth + 1);
					write(sb, l.get(n), depth + 1);
					sb.append(n + 1 < l.size() ? ",\n" : "\n");
				}
				indent(sb, depth);
				sb.append(']');
			} else if (v instanceof Raw) {
				sb.append(((Raw) v).text);
			} else {
				quote(sb, String.valueOf(v));
			}
		}

		private static void indent(StringBuilder sb, int depth) {
			for (int n = 0; n < depth; ++n) {
				sb.append("  ");
			}
		}

		private static void quote(StringBuilder sb, String str) {
			sb.append('"');
			for (int n = 0; n < str.length(); ++n) {
				char c = str.charAt(n);
				switch (c) {
				case '"':
					sb.append("\\\"");
					break;
				case '\\':
					sb.append("\\\\");
					break;
				case '\n':
					sb.append("\\n");
					break;
				case '\r':
					sb.append("\\r");
					break;
				case '\t':
					sb.append("\\t");
					break;
				default:
					if (c < 32) {
						sb.append(String.format("\\u%04x", (int) c));
					} else {
						sb.append(c);
					}
				}
			}
			sb.append('"');
		}
	}

	private static void readPlants(Properties p, Path jar, Map<String, BlockDef> out) {
		for (String id : ids(p, "plants")) {
			if (!validId(id, "plant", jar)) {
				continue;
			}
			if (out.containsKey(id)) {
				System.out.println("[Hylex] WARNING: block '" + id + "' is declared by more than one jar, using "
						+ jar.getFileName());
			}
			String k = "plant." + id + ".";
			BlockDef d = new BlockDef();
			d.id = id;
			d.plant = true;
			d.displayName = p.getProperty(k + "name", id).trim();
			d.material = "plants";
			d.sound = p.getProperty(k + "sound", "grass").trim().toLowerCase();
			d.tab = p.getProperty(k + "tab", "decorations").trim().toLowerCase();
			d.layer = "cutout";
			d.itemCls = p.getProperty(k + "itemClass", "").trim();
			if (!d.itemCls.isEmpty() && !d.itemCls.matches("[A-Za-z0-9_.$]+")) {
				System.out.println("[Hylex] WARNING: plant '" + id + "' itemClass '" + d.itemCls + "' is not a class name, ignored");
				d.itemCls = "";
			}
			d.light = Math.max(-1, Math.min(15, Integer.parseInt(p.getProperty(k + "light", "-1").trim())));
			d.hardness = Float.parseFloat(p.getProperty(k + "hardness", "0").trim());
			d.opaque = false;
			d.bounds = new int[] { 2, 0, 2, 14, 14, 14 };
			String b = p.getProperty(k + "bounds", "").trim();
			if (!b.isEmpty()) {
				String[] parts = b.split(",");
				if (parts.length == 6) {
					for (int i = 0; i < 6; ++i) {
						d.bounds[i] = Integer.parseInt(parts[i].trim());
					}
				} else {
					System.out.println("[Hylex] WARNING: plant '" + id + "' bounds needs 6 numbers, using the default");
				}
			}
			if (soundOf(d.sound) == null || tabOf(d.tab) == null) {
				System.out.println("[Hylex] SKIPPED plant '" + id + "' (unknown sound/tab)");
				continue;
			}
			out.put(id, d);
			System.out.println("[Hylex]   plant '" + id + "' (" + d.displayName + ")");
		}
	}

	private static int rgb(String s, String what, String id) {
		if (s == null || s.trim().isEmpty()) {
			return -1;
		}
		try {
			String h = s.trim();
			if (h.startsWith("#")) {
				h = h.substring(1);
			} else if (h.startsWith("0x") || h.startsWith("0X")) {
				h = h.substring(2);
			}
			return Integer.parseInt(h, 16) & 0xFFFFFF;
		} catch (NumberFormatException e) {
			System.out.println("[Hylex] WARNING: biome '" + id + "' " + what + " '" + s + "' is not a hex colour, ignored");
			return -1;
		}
	}

	private static String oneOf(String value, String what, String id, String fallback, String... allowed) {
		for (String a : allowed) {
			if (a.equals(value)) {
				return value;
			}
		}
		System.out.println("[Hylex] WARNING: biome '" + id + "' " + what + " '" + value + "' must be one of "
				+ java.util.Arrays.toString(allowed) + ", using " + fallback);
		return fallback;
	}

	private static void readBiomes(Properties p, Path jar, Map<String, BiomeDef> out) {
		for (String id : ids(p, "biomes")) {
			if (!validId(id, "biome", jar)) {
				continue;
			}
			String k = "biome." + id + ".";
			BiomeDef d = new BiomeDef();
			d.id = id;
			d.jar = jar.getFileName().toString();
			d.displayName = p.getProperty(k + "name", id).trim();
			try {
				d.numId = Integer.parseInt(p.getProperty(k + "id", "-1").trim());
				d.temperature = Float.parseFloat(p.getProperty(k + "temperature", "0.8").trim());
				d.rainfall = Float.parseFloat(p.getProperty(k + "rainfall", "0.4").trim());
				d.rootHeight = Float.parseFloat(p.getProperty(k + "rootHeight", "0.1").trim());
				d.variation = Float.parseFloat(p.getProperty(k + "variation", "0.2").trim());
				d.trees = Integer.parseInt(p.getProperty(k + "trees", "0").trim());
				d.flowers = Integer.parseInt(p.getProperty(k + "flowers", "4").trim());
				d.tallGrass = Integer.parseInt(p.getProperty(k + "tallGrass", "10").trim());
				d.rarity = Math.max(0.0F, Math.min(1.0F, Float.parseFloat(p.getProperty(k + "rarity", "0").trim())));
				d.skyHeight = Integer.parseInt(p.getProperty(k + "skyHeight", "90").trim());
				d.skyRange = Integer.parseInt(p.getProperty(k + "skyRange", "20").trim());
				d.skyThickness = Integer.parseInt(p.getProperty(k + "skyThickness", "28").trim());
				d.skyDensity = Math.max(0.0F, Math.min(1.0F, Float.parseFloat(p.getProperty(k + "skyDensity", "0.35").trim())));
				d.skyScale = Float.parseFloat(p.getProperty(k + "skyScale", "0.012").trim());
			} catch (NumberFormatException e) {
				System.out.println("[Hylex] SKIPPED biome '" + id + "' (a number in biome." + id + ".* is not valid: "
						+ e.getMessage() + ")");
				continue;
			}
			if (d.temperature > 0.1F && d.temperature < 0.2F) {
				System.out.println("[Hylex] WARNING: biome '" + id + "' temperature " + d.temperature
						+ " is in the 0.1-0.2 range that vanilla avoids (odd snow), using 0.8");
				d.temperature = 0.8F;
			}
			d.replaces = oneOf(p.getProperty(k + "replaces", "land").trim().toLowerCase(), "replaces", id, "land",
					"land", "ocean", "deepocean", "anyocean");
			d.dimension = oneOf(p.getProperty(k + "dimension", "overworld").trim().toLowerCase(), "dimension", id,
					"overworld", "overworld", "nether", "end");
			d.terrain = oneOf(p.getProperty(k + "terrain", "normal").trim().toLowerCase(), "terrain", id, "normal",
					"normal", "sky");
			d.home = Boolean.parseBoolean(p.getProperty(k + "home", "true").trim());
			d.structures = p.getProperty(k + "structures", "").trim().toLowerCase();
			d.surface = p.getProperty(k + "surface", "").trim();
			d.filler = p.getProperty(k + "filler", "").trim();
			for (String key : p.stringPropertyNames()) {
				if (key.startsWith(k + "sky.") && key.length() > (k + "sky.").length()) {
					String opt = key.substring((k + "sky.").length()).trim();
					String val = p.getProperty(key).trim();
					if (!SKY_OPTIONS.contains(skyNorm(opt))) {
						System.out.println("[Hylex] WARNING: biome '" + id + "' has unknown option sky." + opt
								+ " (ignored). Valid: " + SKY_OPTIONS);
						continue;
					}
					d.skyOpts.put(opt, val);
				}
			}
			if (!d.skyOpts.isEmpty() && !d.terrain.equals("sky")) {
				System.out.println("[Hylex] NOTE: biome '" + id + "' has sky.* options but terrain is not sky, they do nothing");
			}
			if (d.terrain.equals("sky") && !d.dimension.equals("overworld")) {
				System.out.println("[Hylex] WARNING: biome '" + id + "' terrain=sky only works in the overworld, using normal");
				d.terrain = "normal";
			}
			if (!d.dimension.equals("overworld") && !d.replaces.equals("land")) {
				System.out.println("[Hylex] NOTE: biome '" + id + "' replaces=" + d.replaces + " is ignored outside the overworld");
			}
			if (d.replaces.endsWith("ocean") && d.rootHeight >= 0.0F && d.dimension.equals("overworld")) {
				System.out.println("[Hylex] WARNING: biome '" + id + "' replaces ocean but rootHeight is " + d.rootHeight
						+ " - it will be dry land. Use a negative rootHeight (vanilla ocean -1.0, deep ocean -1.8).");
			}
			d.grass = rgb(p.getProperty(k + "grassColor"), "grassColor", id);
			d.foliage = rgb(p.getProperty(k + "foliageColor"), "foliageColor", id);
			d.water = rgb(p.getProperty(k + "waterColor"), "waterColor", id);
			d.fog = rgb(p.getProperty(k + "fogColor"), "fogColor", id);
			d.skyTint = rgb(p.getProperty(k + "skyColor"), "skyColor", id);
			for (String raw : ids(p, k + "features")) {
				String[] f = raw.split(":");
				String kind = f[0].trim().toLowerCase();
				boolean four = kind.equals("pillar") || kind.equals("island") || kind.equals("kelp") || kind.equals("cloud");
				boolean three = kind.equals("scatter") || kind.equals("bush") || kind.equals("seabed");
				if (kind.equals("tree")) {
					boolean treeOk = f.length == 6;
					if (treeOk) {
						try {
							Float.parseFloat(f[3].trim());
							Integer.parseInt(f[4].trim());
							Integer.parseInt(f[5].trim());
						} catch (NumberFormatException e) {
							treeOk = false;
						}
					}
					if (treeOk) {
						d.features.add(new String[] { "tree", f[1].trim(), f[3].trim(), f[4].trim(), f[5].trim(), f[2].trim() });
					} else {
						System.out.println("[Hylex] WARNING: biome '" + id + "' feature '" + raw.trim()
								+ "' ignored (use tree:<log block>:<leaves block>:<n>:<min height>:<max height>)");
					}
					continue;
				}
				boolean ok = four ? f.length == 5 : (three && f.length == 3);
				if (ok) {
					try {
						Float.parseFloat(f[2].trim());
						if (f.length == 5) {
							Integer.parseInt(f[3].trim());
							Integer.parseInt(f[4].trim());
						}
					} catch (NumberFormatException e) {
						ok = false;
					}
				}
				if (!ok) {
					System.out.println("[Hylex] WARNING: biome '" + id + "' feature '" + raw.trim()
							+ "' ignored (use scatter|bush|seabed:<block>:<n>, pillar|island|kelp|cloud:<block>:<n>:<min>:<max> or tree:<log>:<leaves>:<n>:<min>:<max>)");
					continue;
				}
				d.features.add(new String[] { kind, f[1].trim(), f[2].trim(), f.length == 5 ? f[3].trim() : "1",
						f.length == 5 ? f[4].trim() : "1" });
			}
			for (String t : ids(p, k + "clearSpawns")) {
				t = t.trim().toLowerCase();
				if (t.equals("all") || java.util.Arrays.asList(SPAWN_TYPES).contains(t)) {
					d.clearSpawns.add(t);
				} else {
					System.out.println("[Hylex] WARNING: biome '" + id + "' clearSpawns '" + t
							+ "' ignored (monster, creature, water, ambient or all)");
				}
			}
			for (String raw : ids(p, k + "spawns")) {
				String[] f = raw.split(":");
				boolean ok = f.length == 5 && java.util.Arrays.asList(SPAWN_TYPES).contains(f[0].trim().toLowerCase());
				if (ok) {
					try {
						Integer.parseInt(f[2].trim());
						Integer.parseInt(f[3].trim());
						Integer.parseInt(f[4].trim());
					} catch (NumberFormatException e) {
						ok = false;
					}
				}
				if (!ok) {
					System.out.println("[Hylex] WARNING: biome '" + id + "' spawn '" + raw.trim()
							+ "' ignored (use <monster|creature|water|ambient>:<mob>:<weight>:<min>:<max>)");
					continue;
				}
				d.spawns.add(new String[] { f[0].trim().toLowerCase(), f[1].trim(), f[2].trim(), f[3].trim(), f[4].trim() });
			}
			if (out.containsKey(id)) {
				System.out.println("[Hylex] WARNING: biome '" + id + "' is declared by more than one jar, using " + d.jar);
			}
			out.put(id, d);
			CUSTOM_BIOMES.add(normBiome(d.displayName));
			CUSTOM_BIOMES.add(normBiome(id));
			System.out.println("[Hylex]   new biome '" + id + "' (" + d.displayName + ", " + d.dimension
					+ (d.terrain.equals("sky") ? ", sky islands" : "") + (d.rarity > 0 ? ", rarity " + d.rarity : "") + ", "
					+ d.features.size() + " feature(s), " + d.spawns.size() + " spawn(s))");
		}
	}

	private static void checkBiomes(Map<String, BiomeDef> biomes, Map<String, BlockDef> blocks,
			Map<String, MobDef> mobs) {
		for (BiomeDef d : biomes.values()) {
			for (String[] f : d.features) {
				if (f.length > 5 && !blocks.containsKey(f[5])) {
					System.out.println("[Hylex] NOTE: biome '" + d.id + "' tree leaves block '" + f[5]
							+ "' is not declared in blocks= (fine only if it is a vanilla block name)");
				}
				if (!blocks.containsKey(f[1])) {
					System.out.println("[Hylex] WARNING: biome '" + d.id + "' feature uses block '" + f[1]
							+ "' which is not declared in blocks= / plants= (fine only if it is a vanilla block name)");
				}
			}
			for (String name : new String[] { d.surface, d.filler }) {
				if (!name.isEmpty() && !blocks.containsKey(name)) {
					System.out.println("[Hylex] NOTE: biome '" + d.id + "' surface block '" + name
							+ "' is not a jar block, it will be looked up as a vanilla block name");
				}
			}
			for (String[] s : d.spawns) {
				if (!mobs.containsKey(s[1]) && !java.util.Arrays.asList(KNOWN_MOBS).contains(normBiome(s[1]))) {
					System.out.println("[Hylex] WARNING: biome '" + d.id + "' spawn mob '" + s[1]
							+ "' is neither a mobs= id nor a known vanilla mob (" + java.util.Arrays.toString(KNOWN_MOBS) + ")");
				}
			}
		}
	}

	private static boolean isNetherOrEnd(String n) {
		return n.equals("hell") || n.equals("theend") || n.equals("8") || n.equals("9");
	}

	private static boolean knownBiome(String n) {
		return n.matches("[0-9]+") || n.equals("all") || CUSTOM_BIOMES.contains(n)
				|| java.util.Arrays.asList(KNOWN_BIOMES).contains(n);
	}

	private static void readDisabledBiomes(Properties p, Path jar, Map<String, BiomeRule> out) {
		String defaultRepl = normBiome(p.getProperty("disableBiomes.replacement", "plains"));
		for (String raw : ids(p, "disableBiomes")) {
			String n = raw.trim().equals("*") ? "all" : normBiome(raw);
			if (n.isEmpty()) {
				continue;
			}
			if (isNetherOrEnd(n)) {
				System.out.println("[Hylex] WARNING: biome '" + raw + "' (" + jar.getFileName()
						+ ") is the Nether/End biome - those dimensions have no biome variety, ignored");
				continue;
			}
			if (!knownBiome(n)) {
				System.out.println("[Hylex] WARNING: disabled biome '" + raw + "' is not a vanilla biome name (typo?), keeping it anyway");
			}
			String repl = p.getProperty("biome." + raw + ".replacement");
			repl = repl == null ? defaultRepl : normBiome(repl);
			BiomeRule r = new BiomeRule();
			r.biome = n;
			r.replacement = repl;
			r.jar = jar.getFileName().toString();
			if (out.containsKey(n)) {
				System.out.println("[Hylex] WARNING: biome '" + raw + "' is disabled by more than one jar, using " + r.jar);
			}
			out.put(n, r);
			System.out.println("[Hylex]   disabled biome '" + raw + "' -> generates as '" + repl + "'");
		}
	}

	private static void checkBiomeRules(Map<String, BiomeRule> rules) {
		for (java.util.Iterator<BiomeRule> it = rules.values().iterator(); it.hasNext();) {
			BiomeRule r = it.next();
			if (r.replacement.equals(r.biome)) {
				System.out.println("[Hylex] SKIPPED disabled biome '" + r.biome + "' (its replacement is itself)");
				it.remove();
				continue;
			}
			if (isNetherOrEnd(r.replacement)) {
				System.out.println("[Hylex] WARNING: replacement '" + r.replacement + "' for '" + r.biome
						+ "' is a Nether/End biome, using plains");
				r.replacement = "plains";
			} else if (!knownBiome(r.replacement)) {
				System.out.println("[Hylex] WARNING: replacement biome '" + r.replacement + "' for '" + r.biome
						+ "' is not a vanilla biome name (typo?), keeping it anyway");
			}
		}
		for (BiomeRule r : rules.values()) {
			if (rules.containsKey(r.replacement)) {
				System.out.println("[Hylex] NOTE: '" + r.biome + "' is replaced by '" + r.replacement
						+ "' which is disabled too, so it ends up as that biome's replacement ('"
						+ rules.get(r.replacement).replacement + "')");
			}
		}
	}

	private static void writeBiomes(Path file, Map<String, BiomeRule> rules, Map<String, BiomeDef> biomes,
			Map<String, MobDef> mobs) throws Exception {
		StringBuilder sb = new StringBuilder();
		sb.append("package hylex;\n\n");
		sb.append("/**\n * AUTO-GENERATED by hylex-tools/GenerateMods.java - do not edit by hand.\n */\n");
		sb.append("public final class GeneratedBiomes {\n\n");
		sb.append("\tprivate GeneratedBiomes() {\n\t}\n\n");
		sb.append("\t/** Called in BiomeGenBase's bootstrap before the mob spawns are added: creates the jars' new biomes. */\n");
		sb.append("\tpublic static void register() {\n");
		for (BiomeDef d : biomes.values()) {
			int dim = d.dimension.equals("nether") ? 1 : (d.dimension.equals("end") ? 2 : 0);
			sb.append("\t\t{\n\t\t\tModBiome b = new ModBiome(").append(d.numId).append(", ").append(lit(d.displayName)).append(");\n");
			sb.append("\t\t\tb.climate(").append(f(d.temperature)).append(", ").append(f(d.rainfall)).append(");\n");
			sb.append("\t\t\tb.heights(").append(f(d.rootHeight)).append(", ").append(f(d.variation)).append(");\n");
			sb.append("\t\t\tb.tint(").append(d.grass).append(", ").append(d.foliage).append(", ").append(d.water).append(");\n");
			sb.append("\t\t\tb.decoration(").append(d.trees).append(", ").append(d.flowers).append(", ").append(d.tallGrass).append(");\n");
			if (dim != 0) {
				sb.append("\t\t\tb.dimension(").append(dim).append(");\n");
			}
			if (d.terrain.equals("sky")) {
				sb.append("\t\t\tb.sky(").append(d.skyHeight).append(", ").append(d.skyRange).append(", ").append(f(d.skyDensity))
						.append(", ").append(d.skyThickness).append(", ").append(f(d.skyScale)).append(", ").append(d.home).append(");\n");
				for (Map.Entry<String, String> e : d.skyOpts.entrySet()) {
					sb.append("\t\t\tb.skyOpt(").append(lit(e.getKey())).append(", ").append(lit(e.getValue())).append(");\n");
				}
			}
			if (d.structures.equals("true") || d.structures.equals("false")) {
				sb.append("\t\t\tb.structures(").append(d.structures).append(");\n");
			}
			if (!d.surface.isEmpty() || !d.filler.isEmpty()) {
				sb.append("\t\t\tb.surface(").append(lit(d.surface)).append(", ").append(lit(d.filler)).append(");\n");
			}
			if (d.fog >= 0 || d.skyTint >= 0) {
				sb.append("\t\t\tb.colors(").append(d.fog).append(", ").append(d.skyTint).append(");\n");
			}
			for (String[] ft : d.features) {
				if (ft[0].equals("tree")) {
					sb.append("\t\t\tb.tree(").append(lit(ft[1])).append(", ").append(lit(ft[5])).append(", ")
							.append(f(Float.parseFloat(ft[2]))).append(", ").append(Integer.parseInt(ft[3])).append(", ")
							.append(Integer.parseInt(ft[4])).append(");\n");
					continue;
				}
				sb.append("\t\t\tb.").append(ft[0]).append("(").append(lit(ft[1])).append(", ").append(f(Float.parseFloat(ft[2])));
				if (ft[0].equals("pillar") || ft[0].equals("island") || ft[0].equals("kelp") || ft[0].equals("cloud")) {
					sb.append(", ").append(Integer.parseInt(ft[3])).append(", ").append(Integer.parseInt(ft[4]));
				}
				sb.append(");\n");
			}
			for (String t : d.clearSpawns) {
				sb.append("\t\t\tModMobs.clearSpawns(b, ").append(lit(t)).append(");\n");
			}
			for (String[] s : d.spawns) {
				MobDef m = mobs.get(s[1]);
				sb.append("\t\t\tModMobs.addSpawnTo(b, ");
				if (m != null) {
					sb.append(m.entityClass).append(".class");
				} else {
					sb.append("ModMobs.vanilla(").append(lit(s[1])).append(")");
				}
				sb.append(", ModMobs.typeOf(").append(lit(s[0])).append("), ").append(Integer.parseInt(s[2])).append(", ")
						.append(Integer.parseInt(s[3])).append(", ").append(Integer.parseInt(s[4])).append(");\n");
			}
			if (d.rarity > 0.0F) {
				sb.append("\t\t\tModBiomes.rare(").append(dim).append(", b.biomeID, ").append(f(d.rarity)).append(", ")
						.append(lit(d.replaces)).append(");\n");
			}
			sb.append("\t\t}\n");
		}
		sb.append("\t}\n\n");
		sb.append("\t/** Called at the end of BiomeGenBase's bootstrap, after every biome (and mutation) exists. */\n");
		sb.append("\tpublic static void apply() {\n");
		for (BiomeRule r : rules.values()) {
			if (r.biome.equals("all")) {
				sb.append("\t\tModBiomes.disableAll(").append(lit(r.replacement)).append(");\n");
			} else {
				sb.append("\t\tModBiomes.disable(").append(lit(r.biome)).append(", ").append(lit(r.replacement)).append(");\n");
			}
		}
		sb.append("\t}\n}\n");
		Files.write(file, sb.toString().getBytes(StandardCharsets.UTF_8));
		System.out.println("[Hylex] Wrote " + biomes.size() + " new and " + rules.size() + " disabled biome(s) to " + file);
	}

	private static final String B64 = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
	private static final int SEGMENT = 16000;
	private static final int MAX_CELLS = 2000000;

	private static String normState(String s) {
		if (s.startsWith("loot:") || s.startsWith("fixed:")) {
			String[] t = s.split(":");
			String facing = t.length > 2 ? t[2].toLowerCase() : "north";
			if (t.length < 2 || t.length > 3 || t[1].isEmpty()
					|| !java.util.Arrays.asList("north", "south", "east", "west").contains(facing)) {
				throw new IllegalArgumentException("chest entry '" + s + "' must look like loot:<table>[:north|south|east|west]");
			}
			return "@" + t[0] + ":" + t[1] + ":" + facing;
		}
		return s.matches(".*:[0-9]+") ? s : s + ":0";
	}

	private static void readStructures(Properties p, Path jar, Map<String, StructDef> out) throws Exception {
		for (String id : ids(p, "structures")) {
			if (!validId(id, "structure", jar)) {
				continue;
			}
			String k = "structure." + id + ".";
			StructDef d = new StructDef();
			d.id = id;
			d.jar = jar.getFileName().toString();
			String entry = null;
			byte[] data = null;
			String file = p.getProperty(k + "file", "").trim();
			if (!file.isEmpty()) {
				entry = file.startsWith("structures/") ? file : "structures/" + file;
				data = readJarBytes(jar, entry);
			} else {
				for (String ext : new String[] { ".hschem", ".schematic" }) {
					entry = "structures/" + id + ext;
					data = readJarBytes(jar, entry);
					if (data != null) {
						break;
					}
				}
			}
			if (data == null) {
				System.out.println("[Hylex] SKIPPED structure '" + id + "' (no structures/" + (file.isEmpty() ? id + ".hschem or "
						+ id + ".schematic" : file) + " inside " + jar.getFileName() + ")");
				continue;
			}
			d.file = entry;
			Map<String, String> remap = new LinkedHashMap<String, String>();
			for (String pair : ids(p, k + "map")) {
				int gt = pair.indexOf('>');
				if (gt <= 0 || gt == pair.length() - 1) {
					System.out.println("[Hylex] WARNING: structure '" + id + "' map entry '" + pair + "' ignored (use 35:3>dead_log)");
					continue;
				}
				try {
					remap.put(pair.substring(0, gt).trim(), normState(pair.substring(gt + 1).trim()));
				} catch (IllegalArgumentException e) {
					System.out.println("[Hylex] WARNING: structure '" + id + "' map entry ignored: " + e.getMessage());
				}
			}
			d.chestLoot = p.getProperty(k + "chestLoot", "").trim();
			try {
				if (entry.endsWith(".schematic")) {
					parseSchematic(data, d, remap);
				} else if (entry.endsWith(".hschem")) {
					parseHschem(new String(data, StandardCharsets.UTF_8), d);
				} else {
					throw new IllegalArgumentException("file must end in .hschem or .schematic");
				}
			} catch (Exception e) {
				System.out.println("[Hylex] SKIPPED structure '" + id + "' (" + entry + ": " + e.getMessage() + ")");
				continue;
			}
			if ((long) d.w * d.h * d.l > MAX_CELLS) {
				System.out.println("[Hylex] SKIPPED structure '" + id + "' (" + d.w + "x" + d.h + "x" + d.l + " is over " + MAX_CELLS + " blocks)");
				continue;
			}
			try {
				d.chance = Math.max(0.0F, Math.min(1.0F, Float.parseFloat(p.getProperty(k + "chance", "0.02").trim())));
				d.offsetY = Integer.parseInt(p.getProperty(k + "offsetY", "0").trim());
				d.minY = Integer.parseInt(p.getProperty(k + "minY", "100").trim());
				d.maxY = Integer.parseInt(p.getProperty(k + "maxY", "160").trim());
			} catch (NumberFormatException e) {
				System.out.println("[Hylex] SKIPPED structure '" + id + "' (a number in structure." + id + ".* is not valid: " + e.getMessage() + ")");
				continue;
			}
			String dim = p.getProperty(k + "dimension", "overworld").trim().toLowerCase();
			d.dim = dim.equals("nether") ? 1 : (dim.equals("end") ? 2 : (DIM_IDS.containsKey(dim) ? DIM_IDS.get(dim).intValue() : 0));
			if (!dim.equals("overworld") && !dim.equals("nether") && !dim.equals("end") && !DIM_IDS.containsKey(dim)) {
				System.out.println("[Hylex] WARNING: structure '" + id + "' dimension must be overworld, nether, end or a dimension from dimensions=, using overworld");
			}
			d.placement = p.getProperty(k + "placement", "ground").trim().toLowerCase();
			if (!java.util.Arrays.asList("ground", "sky", "water", "seafloor").contains(d.placement)) {
				System.out.println("[Hylex] WARNING: structure '" + id + "' placement '" + d.placement
						+ "' must be ground, sky, water or seafloor, using ground");
				d.placement = "ground";
			}
			if (d.dim != 0 && !d.placement.equals("ground") && !d.placement.equals("sky")) {
				System.out.println("[Hylex] WARNING: structure '" + id + "' placement " + d.placement + " only makes sense in the overworld, using ground");
				d.placement = "ground";
			}
			d.rotate = Boolean.parseBoolean(p.getProperty(k + "rotate", "true").trim());
			d.carveAir = Boolean.parseBoolean(p.getProperty(k + "air", "false").trim());
			d.foundation = p.getProperty(k + "foundation", "").trim();
			List<String> biomes = new ArrayList<String>();
			for (String b : ids(p, k + "biomes")) {
				biomes.add(b.trim().equals("*") ? "all" : normBiome(b));
			}
			if (!biomes.isEmpty()) {
				d.biomes = biomes.toArray(new String[0]);
			}
			if (out.containsKey(id)) {
				System.out.println("[Hylex] WARNING: structure '" + id + "' is declared by more than one jar, using " + d.jar);
			}
			out.put(id, d);
			System.out.println("[Hylex]   structure '" + id + "' (" + d.w + "x" + d.h + "x" + d.l + ", " + d.palette.size()
					+ " block types, " + dim + ", chance " + d.chance + ", " + d.placement + ")");
		}
	}

	private static void checkStructures(Map<String, StructDef> structs, Map<String, BlockDef> blocks,
			Map<String, LootDef> loots, Map<String, ChestDef> chests) {
		for (StructDef d : structs.values()) {
			for (String entry : d.palette) {
				if (entry.startsWith("@")) {
					String[] t = entry.substring(1).split(":");
					boolean ok = t[0].equals("loot") ? loots.containsKey(t[1]) : chests.containsKey(t[1]);
					if (!ok) {
						System.out.println("[Hylex] WARNING: structure '" + d.id + "' has a " + t[0] + " chest '" + t[1]
								+ "' that is not declared in " + (t[0].equals("loot") ? "loot=" : "chests=") + " (it will be empty)");
					}
				}
			}
			for (String b : d.biomes) {
				if (!knownBiome(b) && !CUSTOM_BIOMES.contains(b)) {
					System.out.println("[Hylex] WARNING: structure '" + d.id + "' biome '" + b + "' is not a vanilla biome name (typo?), keeping it anyway");
				}
			}
			if (!d.foundation.isEmpty() && !blocks.containsKey(d.foundation)) {
				System.out.println("[Hylex] NOTE: structure '" + d.id + "' foundation '" + d.foundation + "' is not a jar block, it will be looked up as a vanilla block name");
			}
			if (d.chance <= 0.0F) {
				System.out.println("[Hylex] NOTE: structure '" + d.id + "' has chance 0, it will never generate");
			}
		}
	}

	private static int paletteIndex(StructDef d, Map<String, Integer> lookup, String state) {
		Integer i = lookup.get(state);
		if (i == null) {
			i = Integer.valueOf(d.palette.size());
			d.palette.add(state);
			lookup.put(state, i);
		}
		return i.intValue();
	}

	private static void parseHschem(String text, StructDef d) {
		Map<Character, String> legend = new java.util.HashMap<Character, String>();
		legend.put(Character.valueOf('.'), "air:0");
		legend.put(Character.valueOf('?'), "?");
		String[] lines = text.replace("\r", "").split("\n");
		Map<String, Integer> lookup = new java.util.HashMap<String, Integer>();
		paletteIndex(d, lookup, "air:0");
		int row = -1, layer = -1;
		for (int n = 0; n < lines.length; ++n) {
			String line = lines[n];
			String t = line.trim();
			String where = " (line " + (n + 1) + ")";
			if (row >= 0 && row < d.l) {
				if (t.length() != d.w) {
					throw new IllegalArgumentException("row has " + t.length() + " characters, expected " + d.w + where);
				}
				for (int x = 0; x < d.w; ++x) {
					String state = legend.get(Character.valueOf(t.charAt(x)));
					if (state == null) {
						throw new IllegalArgumentException("character '" + t.charAt(x) + "' is not in the legend" + where);
					}
					d.cells[(layer * d.l + row) * d.w + x] = paletteIndex(d, lookup, state);
				}
				++row;
				continue;
			}
			if (t.isEmpty() || t.startsWith("#")) {
				continue;
			}
			String[] parts = t.split("\\s+");
			if (parts[0].equals("size")) {
				if (parts.length != 4) {
					throw new IllegalArgumentException("size needs 3 numbers" + where);
				}
				d.w = Integer.parseInt(parts[1]);
				d.h = Integer.parseInt(parts[2]);
				d.l = Integer.parseInt(parts[3]);
				if (d.w < 1 || d.h < 1 || d.l < 1 || (long) d.w * d.h * d.l > MAX_CELLS) {
					throw new IllegalArgumentException("bad size" + where);
				}
				d.cells = new int[d.w * d.h * d.l];
			} else if (parts[0].equals("legend")) {
				continue;
			} else if (parts[0].equals("layer")) {
				if (d.cells == null || parts.length != 2) {
					throw new IllegalArgumentException("'size' must come first and layer needs a number" + where);
				}
				layer = Integer.parseInt(parts[1]);
				if (layer < 0 || layer >= d.h) {
					throw new IllegalArgumentException("layer " + layer + " is outside 0.." + (d.h - 1) + where);
				}
				row = 0;
			} else if (t.matches("\\S\\s*=\\s*\\S+")) {
				int eq = t.indexOf('=');
				String name = t.substring(eq + 1).trim();
				legend.put(Character.valueOf(t.charAt(0)), name.equals("?") ? "?" : normState(name));
			} else {
				throw new IllegalArgumentException("cannot understand '" + t + "'" + where);
			}
		}
		if (d.cells == null) {
			throw new IllegalArgumentException("no 'size' line");
		}
		if (row >= 0 && row < d.l) {
			throw new IllegalArgumentException("the last layer has only " + row + " of " + d.l + " rows");
		}
	}

	private static Object readNbt(DataInputStream in, int type) throws Exception {
		switch (type) {
		case 1:
			return Byte.valueOf(in.readByte());
		case 2:
			return Short.valueOf(in.readShort());
		case 3:
			return Integer.valueOf(in.readInt());
		case 4:
			return Long.valueOf(in.readLong());
		case 5:
			return Float.valueOf(in.readFloat());
		case 6:
			return Double.valueOf(in.readDouble());
		case 7: {
			byte[] b = new byte[in.readInt()];
			in.readFully(b);
			return b;
		}
		case 8:
			return in.readUTF();
		case 9: {
			int t = in.readUnsignedByte(), n = in.readInt();
			List<Object> l = new ArrayList<Object>();
			for (int i = 0; i < n; ++i) {
				l.add(readNbt(in, t));
			}
			return l;
		}
		case 10: {
			Map<String, Object> m = new LinkedHashMap<String, Object>();
			while (true) {
				int t = in.readUnsignedByte();
				if (t == 0) {
					return m;
				}
				String name = in.readUTF();
				m.put(name, readNbt(in, t));
			}
		}
		case 11: {
			int[] a = new int[in.readInt()];
			for (int i = 0; i < a.length; ++i) {
				a[i] = in.readInt();
			}
			return a;
		}
		default:
			throw new IllegalArgumentException("unknown NBT tag " + type);
		}
	}

	@SuppressWarnings("unchecked")
	private static void parseSchematic(byte[] gz, StructDef d, Map<String, String> remap) throws Exception {
		Map<String, Object> root;
		try (DataInputStream in = new DataInputStream(new GZIPInputStream(new ByteArrayInputStream(gz)))) {
			if (in.readUnsignedByte() != 10) {
				throw new IllegalArgumentException("not an NBT compound");
			}
			in.readUTF();
			root = (Map<String, Object>) readNbt(in, 10);
		} catch (java.io.IOException e) {
			throw new IllegalArgumentException("not a gzip .schematic file (Sponge .schem from 1.13+ is not supported)");
		}
		if (!root.containsKey("Width") || !root.containsKey("Blocks") || !root.containsKey("Data")) {
			throw new IllegalArgumentException("missing Width/Blocks/Data (is it a Sponge .schem? only the legacy MCEdit format works)");
		}
		d.w = ((Number) root.get("Width")).intValue() & 0xFFFF;
		d.h = ((Number) root.get("Height")).intValue() & 0xFFFF;
		d.l = ((Number) root.get("Length")).intValue() & 0xFFFF;
		byte[] blocks = (byte[]) root.get("Blocks"), meta = (byte[]) root.get("Data"), add = (byte[]) root.get("AddBlocks");
		int total = d.w * d.h * d.l;
		if (total <= 0 || blocks.length != total || meta.length != total) {
			throw new IllegalArgumentException("block data does not match " + d.w + "x" + d.h + "x" + d.l);
		}
		d.cells = new int[total];
		Map<String, Integer> lookup = new java.util.HashMap<String, Integer>();
		paletteIndex(d, lookup, "air:0");
		Set<String> unmapped = new java.util.TreeSet<String>();
		for (int i = 0; i < total; ++i) {
			int id = blocks[i] & 0xFF;
			if (add != null) {
				id |= ((i & 1) == 0 ? add[i >> 1] & 0x0F : (add[i >> 1] & 0xF0) >> 4) << 8;
			}
			int m = meta[i] & 15;
			String state = id == 0 ? "air:0" : id + ":" + m;
			String mapped = remap.get(id + ":" + m);
			if (mapped == null) {
				mapped = remap.get(String.valueOf(id));
			}
			if (mapped != null) {
				state = mapped;
			} else if (!d.chestLoot.isEmpty() && (id == 54 || id == 146)) {
				state = "@loot:" + d.chestLoot + ":" + (m == 3 ? "south" : (m == 4 ? "west" : (m == 5 ? "east" : "north")));
			} else if (id >= 2300 && id < 4096) {
				unmapped.add(state);
			}
			d.cells[i] = paletteIndex(d, lookup, state);
		}
		if (!unmapped.isEmpty()) {
			System.out.println("[Hylex] NOTE: structure '" + d.id + "' uses block ids in the range jar blocks are generated in " + unmapped
					+ " - jar block ids are hash-derived, use structure." + d.id + ".map=<placeholder id>:<meta>><jar block id> instead");
		}
	}

	private static void varint(ByteArrayOutputStream out, int v) {
		while ((v & ~0x7F) != 0) {
			out.write((v & 0x7F) | 0x80);
			v >>>= 7;
		}
		out.write(v);
	}

	private static List<String> encodeCells(int[] cells) {
		ByteArrayOutputStream bos = new ByteArrayOutputStream();
		int i = 0;
		while (i < cells.length) {
			int v = cells[i], run = 1;
			while (i + run < cells.length && cells[i + run] == v) {
				++run;
			}
			varint(bos, run);
			varint(bos, v);
			i += run;
		}
		byte[] b = bos.toByteArray();
		StringBuilder sb = new StringBuilder();
		for (int p = 0; p < b.length; p += 3) {
			int n = Math.min(3, b.length - p);
			int v = (b[p] & 0xFF) << 16 | (n > 1 ? (b[p + 1] & 0xFF) << 8 : 0) | (n > 2 ? b[p + 2] & 0xFF : 0);
			sb.append(B64.charAt(v >> 18 & 63)).append(B64.charAt(v >> 12 & 63));
			if (n > 1) {
				sb.append(B64.charAt(v >> 6 & 63));
			}
			if (n > 2) {
				sb.append(B64.charAt(v & 63));
			}
		}
		List<String> segs = new ArrayList<String>();
		for (int p = 0; p < sb.length(); p += SEGMENT) {
			segs.add(sb.substring(p, Math.min(sb.length(), p + SEGMENT)));
		}
		if (segs.isEmpty()) {
			segs.add("");
		}
		return segs;
	}

	private static int stableDimId(String name, java.util.Set<Integer> used) {
		int id = 3 + (name.hashCode() & 0x7FFFFFFF) % 125;
		while (used.contains(Integer.valueOf(id))) {
			id = id >= 127 ? 3 : id + 1;
		}
		return id;
	}

	private static void prescanDimensions(List<Path> jars) throws Exception {
		Map<String, Integer> explicit = new TreeMap<String, Integer>();
		List<String> auto = new ArrayList<String>();
		for (Path jar : jars) {
			Properties p = readMeta(jar);
			if (p == null) {
				continue;
			}
			for (String id : ids(p, "dimensions")) {
				if (!id.matches("[a-z0-9_]+") || DIM_IDS.containsKey(id) || explicit.containsKey(id) || auto.contains(id)) {
					continue;
				}
				String v = p.getProperty("dimension." + id + ".id", "").trim();
				if (v.matches("[0-9]+") && Integer.parseInt(v) >= 3 && Integer.parseInt(v) <= 127) {
					explicit.put(id, Integer.valueOf(Integer.parseInt(v)));
				} else {
					if (!v.isEmpty()) {
						System.out.println("[Hylex] WARNING: dimension '" + id + "' id '" + v + "' must be 3 to 127, choosing one");
					}
					auto.add(id);
				}
			}
		}
		java.util.Set<Integer> used = new java.util.HashSet<Integer>(explicit.values());
		DIM_IDS.putAll(explicit);
		java.util.Collections.sort(auto);
		for (String id : auto) {
			int n = stableDimId(id, used);
			used.add(Integer.valueOf(n));
			DIM_IDS.put(id, Integer.valueOf(n));
		}
	}

	private static void readDimensions(Properties p, Path jar, Map<String, DimDef> out) {
		for (String id : ids(p, "dimensions")) {
			if (!validId(id, "dimension", jar) || !DIM_IDS.containsKey(id) || out.containsKey(id)) {
				continue;
			}
			String k = "dimension." + id + ".";
			DimDef d = new DimDef();
			d.id = id;
			d.numId = DIM_IDS.get(id).intValue();
			d.displayName = p.getProperty(k + "name", id).trim();
			d.generator = oneOf(p.getProperty(k + "generator", "overworld").trim().toLowerCase(), "generator", id,
					"overworld", "overworld", "void");
			try {
				for (String raw : ids(p, k + "biomes")) {
					String[] f = raw.split(":");
					d.biomes.add(f[0].trim());
					d.weights.add(Float.valueOf(f.length > 1 ? Float.parseFloat(f[1].trim()) : 1.0F));
				}
				d.biomeScale = Integer.parseInt(p.getProperty(k + "biomeScale", "6").trim());
				d.cloudHeight = Float.parseFloat(p.getProperty(k + "cloudHeight", "128").trim());
				d.ambientLight = Math.max(0.0F, Math.min(1.0F, Float.parseFloat(p.getProperty(k + "ambientLight", "0").trim())));
				d.voidFog = Double.parseDouble(p.getProperty(k + "voidFog", "0.03125").trim());
				d.coordScale = Double.parseDouble(p.getProperty(k + "coordScale", "1").trim());
				d.platformY = Integer.parseInt(p.getProperty(k + "platformY", "72").trim());
				d.portalMinWidth = Integer.parseInt(p.getProperty(k + "portal.minWidth", "2").trim());
				d.portalMinHeight = Integer.parseInt(p.getProperty(k + "portal.minHeight", "3").trim());
			} catch (NumberFormatException e) {
				System.out.println("[Hylex] SKIPPED dimension '" + id + "' (a number in dimension." + id + ".* is not valid: " + e.getMessage() + ")");
				continue;
			}
			if (d.coordScale <= 0.0D || d.portalMinWidth < 2 || d.portalMinHeight < 3) {
				System.out.println("[Hylex] SKIPPED dimension '" + id + "' (coordScale must be above 0, portal.minWidth 2+ and portal.minHeight 3+)");
				continue;
			}
			d.mapFeatures = Boolean.parseBoolean(p.getProperty(k + "mapFeatures", "false").trim());
			d.noSky = Boolean.parseBoolean(p.getProperty(k + "noSky", "false").trim());
			d.surface = Boolean.parseBoolean(p.getProperty(k + "surface", "true").trim());
			d.skyColored = Boolean.parseBoolean(p.getProperty(k + "skyColored", "true").trim());
			d.sunriseColors = Boolean.parseBoolean(p.getProperty(k + "sunriseColors", "true").trim());
			d.waterVaporizes = Boolean.parseBoolean(p.getProperty(k + "waterVaporizes", "false").trim());
			d.showFog = Boolean.parseBoolean(p.getProperty(k + "fog", "false").trim());
			d.canRespawn = Boolean.parseBoolean(p.getProperty(k + "respawn", "false").trim());
			d.fogColor = rgb(p.getProperty(k + "fogColor"), "fogColor", id);
			d.skyColor = rgb(p.getProperty(k + "skyColor"), "skyColor", id);
			String time = p.getProperty(k + "time", "normal").trim().toLowerCase();
			d.timeText = time;
			if (time.equals("noon") || time.equals("day")) {
				d.timeAngle = 0.0F;
			} else if (time.equals("sunset") || time.equals("dusk")) {
				d.timeAngle = 0.25F;
			} else if (time.equals("midnight") || time.equals("night")) {
				d.timeAngle = 0.5F;
			} else if (time.equals("sunrise") || time.equals("dawn")) {
				d.timeAngle = 0.75F;
			} else if (!time.equals("normal")) {
				try {
					d.timeAngle = Math.max(0.0F, Math.min(1.0F, Float.parseFloat(time)));
				} catch (NumberFormatException e) {
					System.out.println("[Hylex] WARNING: dimension '" + id + "' time '" + time + "' must be normal, day, sunset, night, sunrise or 0..1, using normal");
				}
			}
			d.portalFrame = p.getProperty(k + "portal.frame", "glowstone").trim();
			d.portalBlock = p.getProperty(k + "portal.block", "").trim();
			for (String ig : ids(p, k + "portal.igniters")) {
				d.igniters.add(ig.trim());
			}
			d.returnName = p.getProperty(k + "portal.returnDimension", "overworld").trim().toLowerCase();
			d.hooks = p.getProperty(k + "hooks", "").trim();
			if (!d.hooks.isEmpty() && !d.hooks.matches("[A-Za-z0-9_.]+")) {
				System.out.println("[Hylex] WARNING: dimension '" + id + "' hooks '" + d.hooks + "' is not a class name, ignored");
				d.hooks = "";
			}
			out.put(id, d);
			System.out.println("[Hylex]   dimension '" + id + "' (id " + d.numId + ", " + d.displayName + ", " + d.generator + ", "
					+ d.biomes.size() + " biome(s)" + (d.portalBlock.isEmpty() ? "" : ", portal " + d.portalBlock) + ")");
		}
	}

	private static int returnDimId(DimDef d) {
		if (d.returnName.equals("overworld")) {
			return 0;
		}
		if (d.returnName.equals("nether")) {
			return -1;
		}
		if (d.returnName.equals("end")) {
			return 1;
		}
		if (DIM_IDS.containsKey(d.returnName)) {
			return DIM_IDS.get(d.returnName).intValue();
		}
		try {
			return Integer.parseInt(d.returnName);
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	private static void checkDimensions(Map<String, DimDef> dims, Map<String, BiomeDef> biomes,
			Map<String, BlockDef> blocks, Map<String, ItemDef> items, Map<String, byte[]> sources) {
		for (DimDef d : dims.values()) {
			if (d.biomes.isEmpty()) {
				System.out.println("[Hylex] NOTE: dimension '" + d.id + "' has no biomes=, it will be all plains");
			}
			for (String b : d.biomes) {
				if (!biomes.containsKey(b) && !VANILLA_BIOME_NAMES_HINT) {
					System.out.println("[Hylex] NOTE: dimension '" + d.id + "' biome '" + b + "' is not a biome from a jar; it is looked up by name at runtime");
				}
			}
			if (!d.portalBlock.isEmpty()) {
				BlockDef pb = blocks.get(d.portalBlock);
				if (pb == null) {
					System.out.println("[Hylex] WARNING: dimension '" + d.id + "' portal.block '" + d.portalBlock + "' is not declared in blocks=");
				} else if (!"hylex.ModPortalBlock".equals(pb.cls) && pb.cls.isEmpty()) {
					System.out.println("[Hylex] WARNING: portal block '" + d.portalBlock + "' needs block." + d.portalBlock
							+ ".class=hylex.ModPortalBlock (or a subclass) or it is just a decoration");
				}
				if (d.igniters.isEmpty()) {
					System.out.println("[Hylex] NOTE: dimension '" + d.id + "' has no portal.igniters, its portal can only be lit from Java (ModPortals.tryLight)");
				}
			}
			if (!d.hooks.isEmpty() && !sources.containsKey(d.hooks.replace('.', '/') + ".java")) {
				System.out.println("[Hylex] WARNING: dimension '" + d.id + "' hooks class " + d.hooks + " has no java/"
						+ d.hooks.replace('.', '/') + ".java inside a jar (fine only if it already exists in the game)");
			}
		}
	}

	private static final boolean VANILLA_BIOME_NAMES_HINT = true;

	private static void checkBiomeNames(Map<String, BiomeDef> biomes) {
		for (BiomeDef b : biomes.values()) {
			String a = b.id.replaceAll("[^a-z0-9+]", "");
			String n = b.displayName == null ? "" : b.displayName.toLowerCase().replaceAll("[^a-z0-9+]", "");
			if (!a.equals(n)) {
				System.out.println("[Hylex] WARNING: biome '" + b.id + "' is named '" + b.displayName + "'; mob.*.biomes and structure.*.biomes written as '"
						+ b.id + "' will not match it (give it the name '" + b.id.replace('_', ' ') + "' or list '" + n + "')");
			}
		}
	}

	private static void writeDimensions(Path file, Map<String, DimDef> dims, Map<String, BiomeDef> biomes) throws Exception {
		StringBuilder sb = new StringBuilder();
		sb.append("package hylex;\n\n");
		sb.append("/**\n * AUTO-GENERATED by hylex-tools/GenerateMods.java - do not edit by hand.\n");
		sb.append(" * Custom dimensions from the dimensions= entries of the jars.\n */\n");
		sb.append("final class GeneratedDimensions {\n\n");
		sb.append("\tprivate GeneratedDimensions() {\n\t}\n\n");
		sb.append("\t/** Called by ModDimensions the first time a dimension is looked up (client and server). */\n");
		sb.append("\tstatic void registerAll() {\n");
		for (DimDef d : dims.values()) {
			sb.append("\t\t{\n\t\t\tModDimension d = new ModDimension(").append(lit(d.id)).append(", ").append(d.numId).append(", ")
					.append(lit(d.displayName)).append(");\n");
			sb.append("\t\t\td.generator = ").append(lit(d.generator)).append(";\n");
			sb.append("\t\t\td.biomes = new String[] { ");
			for (int i = 0; i < d.biomes.size(); ++i) {
				BiomeDef jarBiome = biomes.get(d.biomes.get(i));
				sb.append(i > 0 ? ", " : "").append(lit(jarBiome != null ? jarBiome.displayName : d.biomes.get(i)));
			}
			sb.append(" };\n\t\t\td.weights = new float[] { ");
			for (int i = 0; i < d.weights.size(); ++i) {
				sb.append(i > 0 ? ", " : "").append(f(d.weights.get(i).floatValue()));
			}
			sb.append(" };\n");
			sb.append("\t\t\td.biomeScale = ").append(d.biomeScale).append(";\n");
			sb.append("\t\t\td.mapFeatures = ").append(d.mapFeatures).append(";\n");
			sb.append("\t\t\td.noSky = ").append(d.noSky).append(";\n");
			sb.append("\t\t\td.surface = ").append(d.surface).append(";\n");
			sb.append("\t\t\td.skyColored = ").append(d.skyColored).append(";\n");
			sb.append("\t\t\td.sunriseColors = ").append(d.sunriseColors).append(";\n");
			sb.append("\t\t\td.waterVaporizes = ").append(d.waterVaporizes).append(";\n");
			sb.append("\t\t\td.showFog = ").append(d.showFog).append(";\n");
			sb.append("\t\t\td.canRespawn = ").append(d.canRespawn).append(";\n");
			sb.append("\t\t\td.cloudHeight = ").append(f(d.cloudHeight)).append(";\n");
			sb.append("\t\t\td.ambientLight = ").append(f(d.ambientLight)).append(";\n");
			sb.append("\t\t\td.timeAngle = ").append(f(d.timeAngle)).append(";\n");
			sb.append("\t\t\td.fogColor = ").append(d.fogColor).append(";\n");
			sb.append("\t\t\td.skyColor = ").append(d.skyColor).append(";\n");
			sb.append("\t\t\td.voidFog = ").append(d.voidFog).append("D;\n");
			sb.append("\t\t\td.coordScale = ").append(d.coordScale).append("D;\n");
			sb.append("\t\t\td.platformY = ").append(d.platformY).append(";\n");
			sb.append("\t\t\td.portalFrame = ").append(lit(d.portalFrame)).append(";\n");
			sb.append("\t\t\td.portalBlock = ").append(lit(d.portalBlock)).append(";\n");
			sb.append("\t\t\td.igniters = new String[] { ");
			for (int i = 0; i < d.igniters.size(); ++i) {
				sb.append(i > 0 ? ", " : "").append(lit(d.igniters.get(i)));
			}
			sb.append(" };\n");
			sb.append("\t\t\td.returnDim = ").append(returnDimId(d)).append(";\n");
			sb.append("\t\t\td.portalMinWidth = ").append(d.portalMinWidth).append(";\n");
			sb.append("\t\t\td.portalMinHeight = ").append(d.portalMinHeight).append(";\n");
			if (!d.hooks.isEmpty()) {
				sb.append("\t\t\td.hooks = new ").append(d.hooks).append("();\n");
			}
			sb.append("\t\t\tModDimensions.register(d);\n\t\t}\n");
		}
		sb.append("\t}\n}\n");
		Files.write(file, sb.toString().getBytes(StandardCharsets.UTF_8));
		System.out.println("[Hylex] Wrote " + dims.size() + " dimension(s) to " + file);
	}

	private static void readOres(Properties p, Path jar, Map<String, OreDef> out) {
		for (String id : ids(p, "ores")) {
			if (!validId(id, "ore", jar)) {
				continue;
			}
			String k = "ore." + id + ".";
			OreDef d = new OreDef();
			d.id = id;
			d.block = p.getProperty(k + "block", "").trim();
			if (!d.block.matches("[a-z0-9_:]+")) {
				System.out.println("[Hylex] SKIPPED ore '" + id + "' (ore." + id + ".block must be a block name, jar block id or vanilla name)");
				continue;
			}
			d.dimension = p.getProperty(k + "dimension", "overworld").trim().toLowerCase();
			if (!d.dimension.matches("[a-z0-9_]+")) {
				System.out.println("[Hylex] SKIPPED ore '" + id + "' (dimension may only contain a-z, 0-9 and _)");
				continue;
			}
			try {
				d.veinSize = Integer.parseInt(p.getProperty(k + "veinSize", "8").trim());
				d.count = Integer.parseInt(p.getProperty(k + "count", "8").trim());
				d.minY = Integer.parseInt(p.getProperty(k + "minY", "0").trim());
				d.maxY = Integer.parseInt(p.getProperty(k + "maxY", "64").trim());
				d.chance = Float.parseFloat(p.getProperty(k + "chance", "1.0").trim());
			} catch (NumberFormatException e) {
				System.out.println("[Hylex] SKIPPED ore '" + id + "' (veinSize, count, minY, maxY or chance is not a number)");
				continue;
			}
			if (d.veinSize < 1 || d.veinSize > 64 || d.count < 1 || d.count > 64) {
				System.out.println("[Hylex] SKIPPED ore '" + id + "' (veinSize and count must be 1 to 64)");
				continue;
			}
			if (d.minY < 0 || d.maxY > 255 || d.maxY <= d.minY) {
				System.out.println("[Hylex] SKIPPED ore '" + id + "' (need 0 <= minY < maxY <= 255)");
				continue;
			}
			if (d.chance <= 0.0F || d.chance > 1.0F) {
				System.out.println("[Hylex] SKIPPED ore '" + id + "' (chance must be above 0 and at most 1)");
				continue;
			}
			String dist = p.getProperty(k + "distribution", "uniform").trim().toLowerCase();
			if (!dist.equals("uniform") && !dist.equals("triangle")) {
				System.out.println("[Hylex] SKIPPED ore '" + id + "' (distribution must be uniform or triangle)");
				continue;
			}
			d.triangle = dist.equals("triangle");
			String def = d.dimension.equals("nether") ? "netherrack" : d.dimension.equals("end") ? "end_stone" : "stone";
			List<String> rep = new ArrayList<String>();
			for (String r : p.getProperty(k + "replace", def).split(",")) {
				r = r.trim();
				if (r.isEmpty()) {
					continue;
				}
				if (!r.matches("[a-z0-9_:]+")) {
					System.out.println("[Hylex] WARNING: ore '" + id + "' replace entry '" + r + "' ignored (not a block name)");
					continue;
				}
				rep.add(r);
			}
			if (rep.isEmpty()) {
				System.out.println("[Hylex] SKIPPED ore '" + id + "' (replace has no block names)");
				continue;
			}
			d.replace = rep.toArray(new String[0]);
			out.put(id, d);
			System.out.println("[Hylex]   ore '" + id + "' (" + d.block + " in " + d.dimension + ", " + d.count
					+ " veins of " + d.veinSize + ", y " + d.minY + "-" + d.maxY + ")");
		}
	}

	private static void checkOres(Map<String, OreDef> ores, Map<String, BlockDef> blocks) {
		for (OreDef d : ores.values()) {
			if (!d.dimension.equals("overworld") && !d.dimension.equals("nether") && !d.dimension.equals("end")
					&& !d.dimension.matches("[0-9]+") && !DIM_IDS.containsKey(d.dimension)) {
				System.out.println("[Hylex] NOTE: ore '" + d.id + "' targets dimension '" + d.dimension
						+ "', which only generates once a custom dimension calls ModOres.registerDimension(\"" + d.dimension + "\", number)");
			}
		}
	}

	private static void writeOres(Path file, Map<String, OreDef> ores) throws Exception {
		StringBuilder sb = new StringBuilder();
		sb.append("package hylex;\n\n");
		sb.append("/**\n * AUTO-GENERATED by hylex-tools/GenerateMods.java - do not edit by hand.\n");
		sb.append(" * Ore veins from the ores= entries of the jars.\n */\n");
		sb.append("final class GeneratedOres {\n\n");
		sb.append("\tprivate GeneratedOres() {\n\t}\n\n");
		sb.append("\t/** Called by ModOres the first time a chunk is populated. */\n");
		sb.append("\tstatic void registerAll() {\n");
		for (OreDef d : ores.values()) {
			sb.append("\t\tModOres.add(new ModOres.Ore(").append(lit(d.id)).append(", ").append(lit(d.block)).append(", ")
					.append(d.veinSize).append(", ").append(d.count).append(", ").append(d.minY).append(", ")
					.append(d.maxY).append(", ").append(d.triangle).append(", ").append(f(d.chance))
					.append(", new String[] { ");
			for (int i = 0; i < d.replace.length; ++i) {
				sb.append(i > 0 ? ", " : "").append(lit(d.replace[i]));
			}
			sb.append(" }, ").append(lit(d.dimension)).append("));\n");
		}
		sb.append("\t}\n}\n");
		Files.write(file, sb.toString().getBytes(StandardCharsets.UTF_8));
		System.out.println("[Hylex] Wrote " + ores.size() + " ore(s) to " + file);
	}

	private static void readFuel(Properties p, Path jar, Map<String, Integer> out) {
		for (String key : p.stringPropertyNames()) {
			if (!key.startsWith("fuel.")) {
				continue;
			}
			String name = key.substring(5).trim();
			if (!name.matches("[a-z0-9_:]+")) {
				System.out.println("[Hylex] SKIPPED fuel '" + name + "' in " + jar.getFileName() + " (not an item name)");
				continue;
			}
			int ticks;
			try {
				ticks = Integer.parseInt(p.getProperty(key).trim());
			} catch (NumberFormatException e) {
				System.out.println("[Hylex] SKIPPED fuel '" + name + "' (burn time '" + p.getProperty(key).trim()
						+ "' is not a number" + (p.getProperty(key).trim().startsWith(":")
								? "; a ':' ends a properties key, so write the name without 'minecraft:'" : "") + ")");
				continue;
			}
			if (ticks < 0) {
				System.out.println("[Hylex] SKIPPED fuel '" + name + "' (burn time cannot be negative)");
				continue;
			}
			if (ticks > 32767) {
				System.out.println("[Hylex] WARNING: fuel '" + name + "' burn time " + ticks
						+ " is above 32767, the most a furnace can save; using 32767");
				ticks = 32767;
			}
			out.put(name, Integer.valueOf(ticks));
			System.out.println("[Hylex]   fuel '" + name + "' burns " + ticks + " ticks" + (ticks == 0 ? " (never fuel)" : ""));
		}
	}

	private static void writeFuel(Path file, Map<String, Integer> fuels) throws Exception {
		StringBuilder sb = new StringBuilder();
		sb.append("package hylex;\n\n");
		sb.append("/**\n * AUTO-GENERATED by hylex-tools/GenerateMods.java - do not edit by hand.\n");
		sb.append(" * Furnace fuel from the fuel.<item>=<ticks> entries of the jars.\n */\n");
		sb.append("final class GeneratedFuel {\n\n");
		sb.append("\tprivate GeneratedFuel() {\n\t}\n\n");
		sb.append("\t/** Called by ModFuel the first time a burn time is asked for. */\n");
		sb.append("\tstatic void registerAll() {\n");
		for (Map.Entry<String, Integer> e : fuels.entrySet()) {
			sb.append("\t\tModFuel.add(").append(lit(e.getKey())).append(", ").append(e.getValue()).append(");\n");
		}
		sb.append("\t}\n}\n");
		Files.write(file, sb.toString().getBytes(StandardCharsets.UTF_8));
		System.out.println("[Hylex] Wrote " + fuels.size() + " fuel entr" + (fuels.size() == 1 ? "y" : "ies") + " to " + file);
	}

	private static void checkAnimations(Map<String, byte[]> assets) {
		for (String k : new ArrayList<String>(assets.keySet())) {
			if (!k.endsWith(".png.mcmeta")) {
				continue;
			}
			String png = k.substring(0, k.length() - ".mcmeta".length());
			String text = new String(assets.get(k), StandardCharsets.UTF_8).trim();
			if (!text.startsWith("{") || !text.endsWith("}")) {
				System.out.println("[Hylex] WARNING: " + k + " does not look like JSON (it should start with { and end with })");
			}
			byte[] data = assets.get(png);
			if (data == null) {
				System.out.println("[Hylex] WARNING: " + k + " has no matching " + png + " (it is ignored)");
				continue;
			}
			if (!text.contains("\"animation\"")) {
				System.out.println("[Hylex] NOTE: " + k + " has no \"animation\" section");
				continue;
			}
			int w = data.length >= 24 ? ((data[16] & 255) << 24) | ((data[17] & 255) << 16) | ((data[18] & 255) << 8) | (data[19] & 255) : 0;
			int h = data.length >= 24 ? ((data[20] & 255) << 24) | ((data[21] & 255) << 16) | ((data[22] & 255) << 8) | (data[23] & 255) : 0;
			if (w <= 0 || h <= 0 || h % w != 0) {
				System.out.println("[Hylex] WARNING: animated texture " + png + " is " + w + "x" + h
						+ "; the frames must be stacked vertically, so the height must be a multiple of the width");
			} else {
				System.out.println("[Hylex]   animated texture " + png + " (" + (h / w) + " frame" + (h / w == 1 ? "" : "s") + " of " + w + "x" + w + ")");
			}
		}
	}

	private static void writeStructures(Path file, Map<String, StructDef> structs) throws Exception {
		StringBuilder sb = new StringBuilder();
		sb.append("package hylex;\n\n");
		sb.append("/**\n * AUTO-GENERATED by hylex-tools/GenerateMods.java - do not edit by hand.\n");
		sb.append(" * Structure data (palette + run-length encoded blocks) from the structures/ folders of the jars.\n */\n");
		sb.append("final class GeneratedStructures {\n\n");
		sb.append("\tprivate GeneratedStructures() {\n\t}\n\n");
		sb.append("\t/** Called by ModStructures the first time a chunk is populated. */\n");
		sb.append("\tstatic void registerAll() {\n");
		for (StructDef d : structs.values()) {
			List<String> segs = encodeCells(d.cells);
			sb.append("\t\tModStructures.add(new ModStructure(").append(lit(d.id)).append(", ").append(d.w).append(", ").append(d.h)
					.append(", ").append(d.l).append(",\n\t\t\t\tnew String[] { ");
			for (int i = 0; i < d.palette.size(); ++i) {
				sb.append(i > 0 ? ", " : "").append(lit(d.palette.get(i)));
			}
			sb.append(" },\n\t\t\t\tnew String[] {\n");
			for (int i = 0; i < segs.size(); ++i) {
				sb.append("\t\t\t\t\t").append(lit(segs.get(i))).append(i + 1 < segs.size() ? ",\n" : "\n");
			}
			sb.append("\t\t\t\t}).config(").append(d.dim).append(", new String[] { ");
			for (int i = 0; i < d.biomes.length; ++i) {
				sb.append(i > 0 ? ", " : "").append(lit(d.biomes[i]));
			}
			sb.append(" }, ").append(f(d.chance)).append(", ").append(lit(d.placement)).append(", ").append(d.offsetY).append(", ")
					.append(d.rotate).append(", ").append(d.carveAir).append(", ").append(lit(d.foundation)).append(", ")
					.append(d.minY).append(", ").append(d.maxY).append("));\n");
		}
		sb.append("\t}\n}\n");
		Files.write(file, sb.toString().getBytes(StandardCharsets.UTF_8));
		System.out.println("[Hylex] Wrote " + structs.size() + " structure(s) to " + file);
	}

	private static int[] range(String s) {
		int dash = s.indexOf('-');
		int a = Integer.parseInt((dash < 0 ? s : s.substring(0, dash)).trim());
		int b = dash < 0 ? a : Integer.parseInt(s.substring(dash + 1).trim());
		return new int[] { a, Math.max(a, b) };
	}

	private static boolean lootEntryOk(String raw) {
		String[] tok = raw.trim().split(":");
		int end = tok.length, nums = 0;
		while (end > 1 && nums < 2 && tok[end - 1].matches("[0-9]+(-[0-9]+)?")) {
			--end;
			++nums;
		}
		if (end < 1 || tok[0].isEmpty()) {
			return false;
		}
		return nums < 2 || tok[end + 1].matches("[0-9]+");
	}

	private static void readLoot(Properties p, Path jar, Map<String, LootDef> loots, Map<String, ChestDef> chests) {
		for (String id : ids(p, "loot")) {
			if (!validId(id, "loot table", jar)) {
				continue;
			}
			String k = "loot." + id + ".";
			LootDef d = new LootDef();
			d.id = id;
			try {
				int[] r = range(p.getProperty(k + "picks", "1"));
				d.minPicks = r[0];
				d.maxPicks = r[1];
			} catch (NumberFormatException e) {
				System.out.println("[Hylex] WARNING: loot '" + id + "' picks must be a number or a range like 1-3, using 1");
			}
			d.unique = Boolean.parseBoolean(p.getProperty(k + "unique", "true").trim());
			for (String e : ids(p, k + "items")) {
				if (lootEntryOk(e)) {
					d.entries.add(e.trim());
				} else {
					System.out.println("[Hylex] WARNING: loot '" + id + "' entry '" + e + "' ignored (use item[@meta]:count[-max][:weight])");
				}
			}
			if (d.entries.isEmpty()) {
				System.out.println("[Hylex] SKIPPED loot '" + id + "' (no usable loot." + id + ".items)");
				continue;
			}
			if (d.maxPicks > d.entries.size() && d.unique) {
				System.out.println("[Hylex] NOTE: loot '" + id + "' picks up to " + d.maxPicks + " but has only " + d.entries.size()
						+ " entries and unique=true, so at most " + d.entries.size() + " are rolled");
			}
			loots.put(id, d);
			System.out.println("[Hylex]   loot '" + id + "' (" + d.entries.size() + " entries, " + d.minPicks + "-" + d.maxPicks + " picks)");
		}
		for (String id : ids(p, "chests")) {
			if (!validId(id, "chest", jar)) {
				continue;
			}
			ChestDef d = new ChestDef();
			d.id = id;
			Set<Integer> used = new HashSet<Integer>();
			for (String e : ids(p, "chest." + id + ".slots")) {
				int c = e.indexOf(':');
				boolean ok = c > 0 && e.substring(0, c).trim().matches("[0-9]+") && e.length() > c + 1;
				if (ok) {
					int slot = Integer.parseInt(e.substring(0, c).trim());
					if (slot > 53) {
						ok = false;
					} else if (!used.add(Integer.valueOf(slot))) {
						System.out.println("[Hylex] WARNING: chest '" + id + "' fills slot " + slot + " twice, the later entry wins");
					}
				}
				if (ok) {
					d.slots.add(e.trim());
				} else {
					System.out.println("[Hylex] WARNING: chest '" + id + "' slot entry '" + e + "' ignored (use slot:item[@meta]:count, slot 0-26 for a single chest)");
				}
			}
			chests.put(id, d);
			System.out.println("[Hylex]   fixed chest '" + id + "' (" + d.slots.size() + " slot(s))");
		}
	}

	private static void readRules(Properties p, Path jar, Map<String, RuleDef> out) {
		for (String id : ids(p, "rules")) {
			if (!validId(id, "rule", jar)) {
				continue;
			}
			String k = "rule." + id + ".";
			List<String[]> targets = new ArrayList<String[]>();
			for (String t : ids(p, k + "target")) {
				int c = t.indexOf(':');
				String kind = c < 0 ? "" : t.substring(0, c).trim().toLowerCase();
				String name = c < 0 ? "" : t.substring(c + 1).trim();
				if ((kind.equals("structure") || kind.equals("biome")) && !name.isEmpty()) {
					targets.add(new String[] { kind, name });
				} else {
					System.out.println("[Hylex] WARNING: rule '" + id + "' target '" + t + "' ignored (use structure:<id> or biome:<name>)");
				}
			}
			if (targets.isEmpty()) {
				System.out.println("[Hylex] SKIPPED rule '" + id + "' (needs rule." + id + ".target=structure:<id> or biome:<name>)");
				continue;
			}
			String where = p.getProperty(k + "requiresWhere", "inventory").trim().toLowerCase();
			if (!java.util.Arrays.asList("inventory", "hand", "armor").contains(where)) {
				System.out.println("[Hylex] WARNING: rule '" + id + "' requiresWhere must be inventory, hand or armor, using inventory");
				where = "inventory";
			}
			String scope = p.getProperty(k + "removeScope", "inside").trim().toLowerCase();
			if (!scope.equals("inside") && !scope.equals("near")) {
				System.out.println("[Hylex] WARNING: rule '" + id + "' removeScope must be inside or near, using inside");
				scope = "inside";
			}
			int radius = 64;
			try {
				radius = Integer.parseInt(p.getProperty(k + "removeRadius", "64").trim());
			} catch (NumberFormatException e) {
				System.out.println("[Hylex] WARNING: rule '" + id + "' removeRadius is not a number, using 64");
			}
			List<String> removeOn = new ArrayList<String>();
			for (String t : ids(p, k + "removeOn")) {
				String kind = t.contains(":") ? t.substring(0, t.indexOf(':')) : t;
				boolean ok = kind.equals("death") ? !t.contains(":")
						: ((kind.equals("equip") || kind.equals("use") || kind.equals("kill")) && t.length() > kind.length() + 1);
				if (ok) {
					removeOn.add(t.trim());
				} else {
					System.out.println("[Hylex] WARNING: rule '" + id + "' removeOn '" + t + "' ignored (death, equip:<item>, use:<item>, kill:<entity>)");
				}
			}
			List<String> enter = actions(p.getProperty(k + "onEnter", ""), id, "onEnter");
			List<String> leave = actions(p.getProperty(k + "onLeave", ""), id, "onLeave");
			for (String[] t : targets) {
				RuleDef r = new RuleDef();
				r.id = id;
				r.kind = t[0];
				r.target = t[1];
				r.requires = ids(p, k + "requires");
				r.any = Boolean.parseBoolean(p.getProperty(k + "requiresAny", "false").trim());
				r.where = where;
				r.deny = p.getProperty(k + "denyMessage", "").trim();
				r.onEnter = enter;
				r.onLeave = leave;
				r.once = Boolean.parseBoolean(p.getProperty(k + "oncePerPlayer", "false").trim());
				r.scope = scope;
				r.radius = radius;
				r.removeMessage = p.getProperty(k + "removeMessage", "").trim();
				if (t[0].equals("structure")) {
					r.removeOn = removeOn.toArray(new String[0]);
				} else if (!removeOn.isEmpty()) {
					System.out.println("[Hylex] WARNING: rule '" + id + "' removeOn only works for structure targets, ignored for biome '" + t[1] + "'");
				}
				String key = id + "/" + t[0] + ":" + t[1];
				if (out.containsKey(key)) {
					System.out.println("[Hylex] WARNING: rule '" + id + "' target " + t[0] + ":" + t[1] + " is declared twice, using " + jar.getFileName());
				}
				out.put(key, r);
			}
			System.out.println("[Hylex]   rule '" + id + "' -> " + targets.size() + " target(s)");
		}
	}

	private static List<String> actions(String raw, String rule, String what) {
		List<String> out = new ArrayList<String>();
		for (String a : raw.split(";")) {
			a = a.trim();
			if (a.isEmpty()) {
				continue;
			}
			int c = a.indexOf(':');
			String verb = c < 0 ? a : a.substring(0, c).trim().toLowerCase();
			if ((verb.equals("give") || verb.equals("take") || verb.equals("message")) && c > 0 && a.length() > c + 1) {
				out.add(verb + a.substring(c));
			} else {
				System.out.println("[Hylex] WARNING: rule '" + rule + "' " + what + " action '" + a + "' ignored (give:<item>[:n], take:<item>[:n], message:<text>)");
			}
		}
		return out;
	}

	private static void readListeners(Properties p, List<String> out) {
		for (String c : ids(p, "listeners")) {
			if (c.matches("[A-Za-z0-9_.$]+")) {
				if (!out.contains(c)) {
					out.add(c);
				}
			} else {
				System.out.println("[Hylex] WARNING: listener '" + c + "' ignored (needs a full class name like my.pkg.MyListener)");
			}
		}
	}

	private static void checkRules(Map<String, RuleDef> rules, Map<String, StructDef> structs, Map<String, byte[]> sources,
			List<String> listeners) {
		for (RuleDef r : rules.values()) {
			if (r.kind.equals("structure") && !structs.containsKey(r.target)) {
				System.out.println("[Hylex] WARNING: rule '" + r.id + "' targets structure '" + r.target + "' which is not declared in structures=");
			}
			if (r.kind.equals("biome") && !knownBiome(normBiome(r.target))) {
				System.out.println("[Hylex] WARNING: rule '" + r.id + "' biome '" + r.target + "' is not a vanilla or jar biome name (typo?), keeping it anyway");
			}
			if (r.requires.length == 0 && !r.deny.isEmpty()) {
				System.out.println("[Hylex] NOTE: rule '" + r.id + "' has a denyMessage but no requires, it will never be shown");
			}
		}
		for (String c : listeners) {
			if (!sources.containsKey(c.replace('.', '/') + ".java")) {
				System.out.println("[Hylex] WARNING: listener " + c + " has no java/" + c.replace('.', '/')
						+ ".java inside a jar (fine only if it already exists in the game)");
			}
		}
	}

	private static String strArray(List<String> l) {
		StringBuilder sb = new StringBuilder("new String[] { ");
		for (int i = 0; i < l.size(); ++i) {
			sb.append(i > 0 ? ", " : "").append(lit(l.get(i)));
		}
		return sb.append(" }").toString();
	}

	private static void writeRules(Path file, Map<String, LootDef> loots, Map<String, ChestDef> chests,
			Map<String, RuleDef> rules, List<String> listeners) throws Exception {
		StringBuilder sb = new StringBuilder();
		sb.append("package hylex;\n\n");
		sb.append("/**\n * AUTO-GENERATED by hylex-tools/GenerateMods.java - do not edit by hand.\n");
		sb.append(" * Loot tables, fixed chests, rules and listeners from the jars. Called once by ModRules.ensure().\n */\n");
		sb.append("final class GeneratedRules {\n\n");
		sb.append("\tprivate GeneratedRules() {\n\t}\n\n");
		sb.append("\tstatic void registerAll() {\n");
		for (LootDef d : loots.values()) {
			sb.append("\t\tModLoot.table(").append(lit(d.id)).append(", ").append(d.minPicks).append(", ").append(d.maxPicks)
					.append(", ").append(d.unique).append(", ").append(strArray(d.entries)).append(");\n");
		}
		for (ChestDef d : chests.values()) {
			sb.append("\t\tModLoot.fixed(").append(lit(d.id)).append(", ").append(strArray(d.slots)).append(");\n");
		}
		for (RuleDef r : rules.values()) {
			sb.append("\t\tModRules.").append(r.kind).append("(").append(lit(r.id)).append(", ").append(lit(r.target)).append(")");
			if (r.requires.length > 0) {
				sb.append("\n\t\t\t\t.requires(").append(strArray(java.util.Arrays.asList(r.requires))).append(", ").append(r.any)
						.append(", ").append(lit(r.where)).append(", ").append(lit(r.deny)).append(")");
			}
			if (!r.onEnter.isEmpty()) {
				sb.append("\n\t\t\t\t.onEnter(").append(strArray(r.onEnter)).append(")");
			}
			if (!r.onLeave.isEmpty()) {
				sb.append("\n\t\t\t\t.onLeave(").append(strArray(r.onLeave)).append(")");
			}
			if (r.once) {
				sb.append("\n\t\t\t\t.oncePerPlayer(true)");
			}
			if (r.removeOn.length > 0) {
				sb.append("\n\t\t\t\t.removeOn(").append(strArray(java.util.Arrays.asList(r.removeOn))).append(", ").append(lit(r.scope))
						.append(", ").append(r.radius).append(", ").append(lit(r.removeMessage)).append(")");
			}
			sb.append(";\n");
		}
		for (String c : listeners) {
			sb.append("\t\tModEvents.register(new ").append(c).append("());\n");
		}
		sb.append("\t}\n}\n");
		Files.write(file, sb.toString().getBytes(StandardCharsets.UTF_8));
		System.out.println("[Hylex] Wrote " + loots.size() + " loot table(s), " + chests.size() + " fixed chest(s), " + rules.size()
				+ " rule(s) and " + listeners.size() + " listener(s) to " + file);
	}

	private static final String SPEC_RE = "[a-z0-9_]+(@([0-9]+|\\*))?(:[0-9]+)?";
	private static final String KEY_RE = "[a-z0-9_]+(@([0-9]+|\\*))?";

	private static int specCount(String spec) {
		int c = spec.indexOf(':');
		if (c < 0) {
			return 1;
		}
		try {
			return Integer.parseInt(spec.substring(c + 1));
		} catch (NumberFormatException e) {
			return -1;
		}
	}

	private static void readRecipes(Properties p, Path jar, Map<String, RecipeDef> out) {
		Set<String> declared = new HashSet<String>();
		for (String id : ids(p, "recipes")) {
			declared.add(id);
		}
		for (String k : p.stringPropertyNames()) {
			if (!k.startsWith("recipe.")) {
				continue;
			}
			String rest = k.substring(7);
			int dot = rest.indexOf('.');
			if (dot < 0 || !declared.contains(rest.substring(0, dot))) {
				System.out.println("[Hylex] WARNING: '" + k + "' in " + jar.getFileName() + " does not belong to any id in recipes= (typo?)");
			}
		}
		for (String id : ids(p, "recipes")) {
			if (!validId(id, "recipe", jar)) {
				continue;
			}
			String k = "recipe." + id + ".";
			String type = p.getProperty(k + "type", "shaped").trim().toLowerCase();
			Set<String> allowed = new HashSet<String>(java.util.Arrays.asList("type", "result"));
			if (type.equals("shaped")) {
				allowed.addAll(java.util.Arrays.asList("pattern", "key"));
			} else if (type.equals("shapeless")) {
				allowed.add("ingredients");
			} else if (type.equals("smelting")) {
				allowed.addAll(java.util.Arrays.asList("input", "xp"));
			} else {
				System.out.println("[Hylex] SKIPPED recipe '" + id + "' (type must be shaped, shapeless or smelting, got '" + type + "')");
				continue;
			}
			for (String key : p.stringPropertyNames()) {
				if (key.startsWith(k) && !allowed.contains(key.substring(k.length()))) {
					System.out.println("[Hylex] WARNING: recipe '" + id + "': key '" + key.substring(k.length()) + "' does nothing for type " + type + " (ignored)");
				}
			}
			RecipeDef d = new RecipeDef();
			d.id = id;
			d.type = type;
			d.result = p.getProperty(k + "result", "").trim();
			if (!d.result.matches(SPEC_RE) || d.result.contains("@*")) {
				System.out.println("[Hylex] SKIPPED recipe '" + id + "' (result must be item[@meta][:count], no @*; got '" + d.result + "')");
				continue;
			}
			int rc = specCount(d.result);
			if (rc < 1 || rc > 64) {
				System.out.println("[Hylex] SKIPPED recipe '" + id + "' (result count must be 1-64)");
				continue;
			}
			String summary;
			if (type.equals("shaped")) {
				String pattern = p.getProperty(k + "pattern", "").replace(" ", "").trim();
				String keys = p.getProperty(k + "key", "").trim();
				if (pattern.isEmpty() || keys.isEmpty()) {
					System.out.println("[Hylex] SKIPPED recipe '" + id + "' (shaped needs pattern= and key=)");
					continue;
				}
				String[] rows = pattern.split("/", -1);
				int w = rows[0].length();
				if (rows.length > 3 || w < 1 || w > 3) {
					System.out.println("[Hylex] SKIPPED recipe '" + id + "' (pattern must be 1-3 rows of 1-3 characters)");
					continue;
				}
				boolean bad = false;
				int minX = 3, minY = 3, maxX = -1, maxY = -1;
				Set<Character> used = new HashSet<Character>();
				for (int y = 0; y < rows.length && !bad; ++y) {
					if (rows[y].length() != w) {
						System.out.println("[Hylex] SKIPPED recipe '" + id + "' (all pattern rows must have the same length)");
						bad = true;
						break;
					}
					for (int x = 0; x < w; ++x) {
						char c = rows[y].charAt(x);
						if (c == '.') {
							continue;
						}
						if (!((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9'))) {
							System.out.println("[Hylex] SKIPPED recipe '" + id + "' (pattern character '" + c + "' not allowed: letters, digits and . only)");
							bad = true;
							break;
						}
						used.add(c);
						minX = Math.min(minX, x);
						maxX = Math.max(maxX, x);
						minY = Math.min(minY, y);
						maxY = Math.max(maxY, y);
					}
				}
				if (bad) {
					continue;
				}
				if (maxX < 0) {
					System.out.println("[Hylex] SKIPPED recipe '" + id + "' (pattern is empty)");
					continue;
				}
				Map<Character, String> map = new LinkedHashMap<Character, String>();
				for (String raw : keys.split(",")) {
					String pair = raw.trim();
					if (pair.isEmpty()) {
						continue;
					}
					char c = pair.length() > 0 ? pair.charAt(0) : ' ';
					boolean okChar = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9');
					if (pair.length() < 3 || pair.charAt(1) != '=' || !okChar || !pair.substring(2).trim().matches(KEY_RE)) {
						System.out.println("[Hylex] SKIPPED recipe '" + id + "' (bad key '" + pair + "', want X=item or X=item@meta, no :count)");
						bad = true;
						break;
					}
					map.put(c, pair.substring(2).trim());
				}
				if (bad) {
					continue;
				}
				for (char c : used) {
					if (!map.containsKey(c)) {
						System.out.println("[Hylex] SKIPPED recipe '" + id + "' (pattern uses '" + c + "' but key= does not define it)");
						bad = true;
						break;
					}
				}
				if (bad) {
					continue;
				}
				StringBuilder kb = new StringBuilder();
				for (Map.Entry<Character, String> e : map.entrySet()) {
					if (!used.contains(e.getKey())) {
						System.out.println("[Hylex] WARNING: recipe '" + id + "': key '" + e.getKey() + "' is not used in the pattern");
					}
					kb.append(kb.length() > 0 ? "," : "").append(e.getKey()).append('=').append(e.getValue());
				}
				d.pattern = pattern;
				d.keys = kb.toString();
				summary = "shaped " + (maxX - minX + 1) + "x" + (maxY - minY + 1);
			} else if (type.equals("shapeless")) {
				String ing = p.getProperty(k + "ingredients", "").trim();
				int total = 0;
				boolean bad = false;
				StringBuilder norm = new StringBuilder();
				for (String raw : ing.split(",")) {
					String spec = raw.trim();
					if (spec.isEmpty()) {
						continue;
					}
					int n = spec.matches(SPEC_RE) ? specCount(spec) : -1;
					if (n < 1 || n > 9) {
						System.out.println("[Hylex] SKIPPED recipe '" + id + "' (bad ingredient '" + spec + "', want item[@meta][:count] with count 1-9)");
						bad = true;
						break;
					}
					total += n;
					norm.append(norm.length() > 0 ? "," : "").append(spec);
				}
				if (bad) {
					continue;
				}
				if (total < 1 || total > 9) {
					System.out.println("[Hylex] SKIPPED recipe '" + id + "' (a shapeless recipe needs 1-9 ingredient slots, got " + total + ")");
					continue;
				}
				d.ingredients = norm.toString();
				summary = "shapeless, " + total + " slot(s)";
			} else {
				d.input = p.getProperty(k + "input", "").trim();
				if (!d.input.matches(KEY_RE)) {
					System.out.println("[Hylex] SKIPPED recipe '" + id + "' (smelting needs input=item[@meta], got '" + d.input + "')");
					continue;
				}
				String xs = p.getProperty(k + "xp", "0").trim();
				try {
					d.xp = Float.parseFloat(xs);
				} catch (NumberFormatException e) {
					System.out.println("[Hylex] WARNING: recipe '" + id + "': xp '" + xs + "' is not a number, using 0");
				}
				if (d.xp < 0F) {
					System.out.println("[Hylex] WARNING: recipe '" + id + "': xp must not be negative, using 0");
					d.xp = 0F;
				}
				summary = "smelting " + d.input;
			}
			if (out.containsKey(id)) {
				System.out.println("[Hylex] WARNING: recipe '" + id + "' is declared by more than one jar, using " + jar.getFileName());
			}
			out.put(id, d);
			System.out.println("[Hylex]   recipe '" + id + "' (" + summary + " -> " + d.result + ")");
		}
	}

	private static void writeRecipes(Path file, Map<String, RecipeDef> recipes) throws Exception {
		StringBuilder sb = new StringBuilder();
		sb.append("package hylex;\n\n");
		sb.append("import net.minecraft.item.crafting.CraftingManager;\n");
		sb.append("import net.minecraft.item.crafting.FurnaceRecipes;\n\n");
		sb.append("/**\n * AUTO-GENERATED by hylex-tools/GenerateMods.java - do not edit by hand.\n");
		sb.append(" * Called from the constructors of CraftingManager and FurnaceRecipes.\n */\n");
		sb.append("public final class GeneratedRecipes {\n\n");
		sb.append("\tprivate GeneratedRecipes() {\n\t}\n\n");
		sb.append("\tpublic static void registerCrafting(CraftingManager m) {\n");
		int crafting = 0, smelting = 0;
		for (RecipeDef d : recipes.values()) {
			if (d.type.equals("shaped")) {
				sb.append("\t\tModRecipes.shaped(m, ").append(lit(d.id)).append(", ").append(lit(d.pattern)).append(", ")
						.append(lit(d.keys)).append(", ").append(lit(d.result)).append(");\n");
				++crafting;
			} else if (d.type.equals("shapeless")) {
				sb.append("\t\tModRecipes.shapeless(m, ").append(lit(d.id)).append(", ").append(lit(d.ingredients)).append(", ")
						.append(lit(d.result)).append(");\n");
				++crafting;
			}
		}
		sb.append("\t}\n\n");
		sb.append("\tpublic static void registerSmelting(FurnaceRecipes f) {\n");
		for (RecipeDef d : recipes.values()) {
			if (d.type.equals("smelting")) {
				sb.append("\t\tModRecipes.smelting(f, ").append(lit(d.id)).append(", ").append(lit(d.input)).append(", ")
						.append(lit(d.result)).append(", ").append(f(d.xp)).append(");\n");
				++smelting;
			}
		}
		sb.append("\t}\n}\n");
		Files.write(file, sb.toString().getBytes(StandardCharsets.UTF_8));
		System.out.println("[Hylex] Wrote " + crafting + " crafting and " + smelting + " smelting recipe(s) to " + file);
	}

	private static final String ID_LOCK = "hylex-tools/ids.properties";
	private static final String ORIGINALS = "hylex-tools/originals";

	private static Properties readLock() throws Exception {
		Properties p = new Properties();
		Path f = Paths.get(ID_LOCK);
		if (Files.isRegularFile(f)) {
			try (InputStream in = Files.newInputStream(f)) {
				p.load(in);
			}
		}
		return p;
	}

	private static void writeLock(Properties p) throws Exception {
		List<String> lines = new ArrayList<String>();
		for (String key : p.stringPropertyNames()) {
			lines.add(key + "=" + p.getProperty(key));
		}
		Collections.sort(lines);
		Path f = Paths.get(ID_LOCK);
		Files.createDirectories(f.getParent());
		Files.write(f, lines, StandardCharsets.UTF_8);
	}

	private static Set<Integer> lockedValues(Properties lock, String kind) {
		Set<Integer> used = new HashSet<Integer>();
		for (String key : lock.stringPropertyNames()) {
			if (key.startsWith(kind + ".")) {
				used.add(Integer.valueOf(lock.getProperty(key).trim()));
			}
		}
		return used;
	}

	private static int lockedId(Properties lock, Set<Integer> used, String kind, String id, int wanted, int min,
			int max) {
		String key = kind + "." + id;
		String saved = lock.getProperty(key);
		if (saved != null) {
			return Integer.parseInt(saved.trim());
		}
		int n = wanted;
		while (!used.add(Integer.valueOf(n))) {
			n = n + 1 > max ? min : n + 1;
		}
		lock.setProperty(key, String.valueOf(n));
		return n;
	}

	private static void lockIds(Map<String, ItemDef> items, Map<String, BlockDef> blocks, Map<String, MobDef> mobs)
			throws Exception {
		Properties lock = readLock();
		Set<Integer> used = lockedValues(lock, "item");
		for (ItemDef d : items.values()) {
			d.numId = lockedId(lock, used, "item", d.id, d.numId, ITEM_ID_MIN, ITEM_ID_MAX);
		}
		used = lockedValues(lock, "block");
		for (BlockDef d : blocks.values()) {
			d.numId = lockedId(lock, used, "block", d.id, d.numId, BLOCK_ID_MIN, BLOCK_ID_MAX);
		}
		used = lockedValues(lock, "mob");
		for (MobDef d : mobs.values()) {
			d.numId = lockedId(lock, used, "mob", d.id, d.numId, MOB_ID_MIN, MOB_ID_MAX);
		}
		writeLock(lock);
	}

	private static void lockDimensionIds() throws Exception {
		Properties lock = readLock();
		Set<Integer> used = lockedValues(lock, "dimension");
		for (Map.Entry<String, Integer> e : DIM_IDS.entrySet()) {
			e.setValue(Integer.valueOf(lockedId(lock, used, "dimension", e.getKey(), e.getValue().intValue(), 3, 127)));
		}
		writeLock(lock);
	}

	private static Path originalOf(String file) {
		String name = file.replace('\\', '/').replace(":", "");
		while (name.startsWith("/")) {
			name = name.substring(1);
		}
		return Paths.get(ORIGINALS).resolve(name);
	}

	private static void keepOriginal(Path out) throws Exception {
		Path backup = originalOf(out.toString());
		if (Files.isRegularFile(out) && !Files.exists(backup)) {
			Files.createDirectories(backup.getParent());
			Files.copy(out, backup);
		}
	}

	private static boolean restoreOrDelete(String line) throws Exception {
		Path target = Paths.get(line);
		Path backup = originalOf(line);
		if (Files.isRegularFile(backup)) {
			Files.move(backup, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
			return true;
		}
		return Files.deleteIfExists(target);
	}

	private static void writeAssets(Path resRoot, Map<String, byte[]> assets, Path srcRoot,
			Map<String, byte[]> sources) throws Exception {
		Path manifest = Paths.get(MANIFEST);
		if (Files.isRegularFile(manifest)) {
			for (String line : Files.readAllLines(manifest, StandardCharsets.UTF_8)) {
				line = line.trim();
				if (!line.isEmpty() && restoreOrDelete(line)) {
					System.out.println("[Hylex] Removed old file " + line);
				}
			}
			Files.delete(manifest);
		}

		List<String> generated = new ArrayList<String>();

		for (Map.Entry<String, byte[]> a : sources.entrySet()) {
			Path out = srcRoot.resolve(a.getKey()).normalize();
			if (!out.startsWith(srcRoot.normalize())) {
				continue;
			}
			if (Files.exists(out)) {
				System.out.println("[Hylex] ERROR: jar source " + a.getKey() + " would overwrite "
						+ out + ", skipped");
				continue;
			}
			Files.createDirectories(out.getParent());
			Files.write(out, a.getValue());
			generated.add(out.toString());
			System.out.println("[Hylex] Wrote source " + out);
		}

		if (!assets.isEmpty()) {
			if (!Files.isDirectory(resRoot)) {
				System.out.println("[Hylex] Resources folder not found: " + resRoot
						+ " - skipping assets. Pass the correct path as the 3rd argument.");
			} else {
				for (Map.Entry<String, byte[]> a : assets.entrySet()) {
					Path out = resRoot.resolve(a.getKey());
					Files.createDirectories(out.getParent());
					keepOriginal(out);
					Files.write(out, a.getValue());
					generated.add(out.toString());
					System.out.println("[Hylex] Asset " + a.getKey());
				}
			}
		}
		if (generated.isEmpty()) {
			return;
		}
		if (manifest.getParent() != null) {
			Files.createDirectories(manifest.getParent());
		}
		Files.write(manifest, generated, StandardCharsets.UTF_8);
	}

	private static boolean isOgg(byte[] d) {
		return d.length > 4 && d[0] == 'O' && d[1] == 'g' && d[2] == 'g' && d[3] == 'S';
	}

	private static boolean isPng(byte[] d) {
		return d.length > 8 && (d[0] & 0xFF) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G';
	}

	private static String bowModel(String texture) {
		return "{\n" + "    \"parent\": \"builtin/generated\",\n" + "    \"textures\": {\n"
				+ "        \"layer0\": \"items/" + texture + "\"\n" + "    },\n" + "    \"display\": {\n"
				+ "        \"thirdperson\": {\n" + "            \"rotation\": [ -80, 260, -40 ],\n"
				+ "            \"translation\": [ -1, -2, 2.5 ],\n" + "            \"scale\": [ 0.9, 0.9, 0.9 ]\n"
				+ "        },\n" + "        \"firstperson\": {\n" + "            \"rotation\": [ 0, -90, 25 ],\n"
				+ "            \"translation\": [ 1.13, 3.2, 1.13 ],\n" + "            \"scale\": [ 0.68, 0.68, 0.68 ]\n"
				+ "        }\n" + "    }\n" + "}\n";
	}

	private static String handheldModel(String id) {
		return "{\n" + "    \"parent\": \"builtin/generated\",\n" + "    \"textures\": {\n"
				+ "        \"layer0\": \"items/" + id + "\"\n" + "    },\n" + "    \"display\": {\n"
				+ "        \"thirdperson\": {\n" + "            \"rotation\": [ 0, 90, -55 ],\n"
				+ "            \"translation\": [ 0, 4, 0.5 ],\n" + "            \"scale\": [ 0.85, 0.85, 0.85 ]\n"
				+ "        },\n" + "        \"firstperson\": {\n" + "            \"rotation\": [ 0, -135, 25 ],\n"
				+ "            \"translation\": [ 0, 4, 2 ],\n" + "            \"scale\": [ 1.7, 1.7, 1.7 ]\n"
				+ "        }\n" + "    }\n" + "}\n";
	}

	private static String itemModel(String id) {
		return "{\n" + "    \"parent\": \"builtin/generated\",\n" + "    \"textures\": {\n"
				+ "        \"layer0\": \"items/" + id + "\"\n" + "    },\n" + "    \"display\": {\n"
				+ "        \"thirdperson\": {\n" + "            \"rotation\": [ -90, 0, 0 ],\n"
				+ "            \"translation\": [ 0, 1, -3 ],\n" + "            \"scale\": [ 0.55, 0.55, 0.55 ]\n"
				+ "        },\n" + "        \"firstperson\": {\n" + "            \"rotation\": [ 0, -135, 25 ],\n"
				+ "            \"translation\": [ 0, 4, 2 ],\n" + "            \"scale\": [ 1.7, 1.7, 1.7 ]\n"
				+ "        }\n" + "    }\n" + "}\n";
	}

	private static String lit(String s) {
		StringBuilder sb = new StringBuilder("\"");
		for (int i = 0; i < s.length(); ++i) {
			char c = s.charAt(i);
			switch (c) {
			case '\\':
				sb.append("\\\\");
				break;
			case '"':
				sb.append("\\\"");
				break;
			case '\n':
				sb.append("\\n");
				break;
			case '\r':
				break;
			case '\t':
				sb.append("\\t");
				break;
			default:
				if (c < 32 || c > 126) {
					sb.append(String.format("\\u%04x", (int) c));
				} else {
					sb.append(c);
				}
			}
		}
		return sb.append('"').toString();
	}

	private static final class Extras {
		static final Map<String, String[]> TABS = new TreeMap<String, String[]>();
		static final Map<String, String[]> FLUIDS = new TreeMap<String, String[]>();
		static final Map<String, String[]> BREWING = new TreeMap<String, String[]>();
		static final Map<String, String[]> ANVIL = new TreeMap<String, String[]>();
		static final Map<String, String> CONFIGS = new TreeMap<String, String>();
		static final Map<String, Integer> NUM = new TreeMap<String, Integer>();

		static String get(Properties p, String key, String def) {
			return p.getProperty(key, def).trim();
		}

		static void prescan(List<Path> jars) throws Exception {
			for (Path jar : jars) {
				Properties p = readMeta(jar);
				if (p == null) {
					continue;
				}
				for (String id : ids(p, "tabs")) {
					if (validId(id, "tab", jar) && tabOf(id) == null) {
						TABS.put(id, new String[] { get(p, "tab." + id + ".name", id), get(p, "tab." + id + ".icon", "") });
					}
				}
			}
		}

		static void read(Properties p, Path jar) {
			for (String id : ids(p, "fluids")) {
				if (!validId(id, "fluid", jar)) {
					continue;
				}
				String k = "fluid." + id + ".";
				try {
					int fog = Integer.decode(get(p, k + "fogColor", "0x3355AA")) & 0xFFFFFF;
					FLUIDS.put(id, new String[] { get(p, k + "name", id),
							"" + Math.max(1, Integer.parseInt(get(p, k + "tickRate", "5"))),
							"" + Math.max(1, Math.min(7, Integer.parseInt(get(p, k + "spread", "1")))),
							"" + Math.max(0, Math.min(15, Integer.parseInt(get(p, k + "light", "0")))),
							"" + fog, "" + Integer.parseInt(get(p, k + "burn", "0")),
							"" + Boolean.parseBoolean(get(p, k + "infinite", "false")),
							"" + Float.parseFloat(get(p, k + "drag", "0.8")),
							"" + Float.parseFloat(get(p, k + "damage", "0")),
							"" + Float.parseFloat(get(p, k + "fogDensity", "0.1")) });
				} catch (NumberFormatException e) {
					System.out.println("[Hylex] SKIPPED fluid '" + id + "' (bad number)");
				}
			}
			for (String id : ids(p, "brewing")) {
				String k = "brew." + id + ".";
				BREWING.put(id, new String[] { get(p, k + "input", ""), get(p, k + "ingredient", ""), get(p, k + "result", "") });
			}
			for (String id : ids(p, "anvil")) {
				String k = "anvil." + id + ".";
				String cost = get(p, k + "cost", "1");
				ANVIL.put(id, new String[] { get(p, k + "left", ""), get(p, k + "right", ""), get(p, k + "result", ""),
						cost.matches("[0-9]{1,2}") ? cost : "1" });
			}
			for (String id : ids(p, "config")) {
				if (!validId(id, "config", jar)) {
					continue;
				}
				String prefix = "config." + id + ".";
				List<String> keys = new ArrayList<String>();
				for (String key : p.stringPropertyNames()) {
					if (key.startsWith(prefix)) {
						keys.add(key.substring(prefix.length()));
					}
				}
				Collections.sort(keys);
				List<String> defs = new ArrayList<String>();
				for (String key : keys) {
					defs.add(get(p, prefix + key, ""));
				}
				CONFIGS.put(id, lit(id) + ", " + lit(get(p, "name", id)) + ", " + strArray(keys) + ", " + strArray(defs));
			}
		}

		static void assets(Map<String, byte[]> assets) {
			for (String id : FLUIDS.keySet()) {
				for (String t : new String[] { "textures/blocks/" + id + "_still.png", "textures/blocks/" + id + "_flow.png",
						"textures/items/" + id + "_bucket.png" }) {
					if (!assets.containsKey(t)) {
						System.out.println("[Hylex] WARNING: fluid '" + id + "' has no " + t);
					}
				}
				for (String name : new String[] { id, "flowing_" + id }) {
					StringBuilder sb = new StringBuilder("{ \"variants\": {");
					for (int i = 0; i < 16; ++i) {
						sb.append(i > 0 ? "," : "").append("\"level=" + i + "\": { \"model\": \"" + id + "\" }");
					}
					assets.put("blockstates/" + name + ".json", sb.append("} }").toString().getBytes(StandardCharsets.UTF_8));
				}
				assets.put("models/block/" + id + ".json", ("{ \"textures\": { \"particle\": \"blocks/" + id + "_still\" } }")
						.getBytes(StandardCharsets.UTF_8));
			}
		}

		static void lockIds() throws Exception {
			Properties lock = readLock();
			Set<Integer> blockIds = lockedValues(lock, "block");
			for (int i = 2256; i <= 2267; ++i) {
				blockIds.add(i);
			}
			Set<Integer> itemIds = lockedValues(lock, "item");
			for (String id : FLUIDS.keySet()) {
				for (String name : new String[] { id, "flowing_" + id }) {
					int wanted = BLOCK_ID_MIN + (name.hashCode() & 0x7FFFFFFF) % (BLOCK_ID_MAX - BLOCK_ID_MIN);
					NUM.put(name, lockedId(lock, blockIds, "block", name, wanted, BLOCK_ID_MIN, BLOCK_ID_MAX));
				}
				String bucket = id + "_bucket";
				int wanted = ITEM_ID_MIN + (bucket.hashCode() & 0x7FFFFFFF) % (ITEM_ID_MAX - ITEM_ID_MIN);
				NUM.put(bucket, lockedId(lock, itemIds, "item", bucket, wanted, ITEM_ID_MIN, ITEM_ID_MAX));
			}
			writeLock(lock);
		}

		static void save(Path outFile, String name, String body) throws Exception {
			Files.write(outFile.resolveSibling(name + ".java"),
					("package hylex;\n\n// AUTO-GENERATED by GenerateMods.java\n" + body).getBytes(StandardCharsets.UTF_8));
		}

		static void simple(Path outFile, String name, String lines) throws Exception {
			save(outFile, name, "final class " + name + " {\n\n\tstatic void registerAll() {\n" + lines + "\t}\n}\n");
		}

		static void write(Path outFile) throws Exception {
			StringBuilder blocks = new StringBuilder(), buckets = new StringBuilder();
			for (Map.Entry<String, String[]> e : FLUIDS.entrySet()) {
				String id = e.getKey();
				String[] f = e.getValue();
				blocks.append("\t\t{\n\t\t\tModFluids.Fluid f = new ModFluids.Fluid(" + lit(id) + ", " + lit(f[0]) + ");\n");
				String[] fields = { "tickRate", "spread", "light", "fogColor", "burn", "infinite", "drag", "damage", "fogDensity" };
				for (int i = 0; i < fields.length; ++i) {
					blocks.append("\t\t\tf." + fields[i] + " = " + f[i + 1] + (i >= 6 ? "F" : "") + ";\n");
				}
				blocks.append("\t\t\tModFluids.registerBlocks(f, " + NUM.get(id) + ", " + NUM.get("flowing_" + id) + ");\n\t\t}\n");
				buckets.append(NUM.get(id + "_bucket") + ", ");
			}
			save(outFile, "GeneratedFluids", "import net.minecraft.client.renderer.entity.RenderItem;\n\n"
					+ "final class GeneratedFluids {\n\n\tstatic void registerBlocks() {\n" + blocks
					+ "\t}\n\n\tstatic void registerItems() {\n\t\tModFluids.registerBuckets(new int[] { " + buckets
					+ "});\n\t}\n\n\tstatic void registerModels(RenderItem renderItem) {\n\t\tModFluids.registerModels(renderItem);\n\t}\n}\n");
			StringBuilder s = new StringBuilder();
			for (Map.Entry<String, String[]> e : TABS.entrySet()) {
				s.append("\t\tModTabs.register(" + lit(e.getKey()) + ", " + lit(e.getValue()[0]) + ", " + lit(e.getValue()[1]) + ");\n");
			}
			simple(outFile, "GeneratedTabs", s.toString());
			s = new StringBuilder();
			for (String[] b : BREWING.values()) {
				s.append("\t\tModBrewing.add(" + lit(b[0]) + ", " + lit(b[1]) + ", " + lit(b[2]) + ");\n");
			}
			simple(outFile, "GeneratedBrewing", s.toString());
			s = new StringBuilder();
			for (String[] a : ANVIL.values()) {
				s.append("\t\tModAnvil.add(" + lit(a[0]) + ", " + lit(a[1]) + ", " + lit(a[2]) + ", " + a[3] + ");\n");
			}
			simple(outFile, "GeneratedAnvil", s.toString());
			s = new StringBuilder();
			for (String c : CONFIGS.values()) {
				s.append("\t\tModConfig.declare(" + c + ");\n");
			}
			simple(outFile, "GeneratedConfigs", s.toString());
			System.out.println("[Hylex] Wrote " + FLUIDS.size() + " fluid(s), " + TABS.size() + " tab(s), " + BREWING.size()
					+ " brewing, " + ANVIL.size() + " anvil, " + CONFIGS.size() + " config(s)");
		}
	}

	private static final class Content {
		static final Map<String, String> DROPS = new TreeMap<String, String>();
		static final Map<String, String> TRADES = new TreeMap<String, String>();
		static final Map<String, String> ACHIEVEMENTS = new TreeMap<String, String>();

		static String get(Properties p, String key, String def) {
			return p.getProperty(key, def).trim();
		}

		static void read(Properties p, Path jar) {
			for (String id : ids(p, "drops")) {
				String k = "drop." + id + ".";
				try {
					String from = get(p, k + "from", "").toLowerCase();
					String item = get(p, k + "item", "");
					if (from.isEmpty() || item.isEmpty()) {
						System.out.println("[Hylex] SKIPPED drop '" + id + "' (needs from and item)");
						continue;
					}
					String[] count = get(p, k + "count", "1").split("-");
					int min = Integer.parseInt(count[0].trim());
					int max = count.length > 1 ? Integer.parseInt(count[1].trim()) : min;
					DROPS.put(id, lit(from) + ", " + lit(item) + ", " + min + ", " + max + ", "
							+ Float.parseFloat(get(p, k + "chance", "1")) + "F, "
							+ Boolean.parseBoolean(get(p, k + "replace", "false")));
				} catch (NumberFormatException e) {
					System.out.println("[Hylex] SKIPPED drop '" + id + "' (bad number)");
				}
			}
			List<String> jobs = java.util.Arrays.asList("farmer", "librarian", "priest", "blacksmith", "butcher");
			for (String id : ids(p, "trades")) {
				String k = "trade." + id + ".";
				int job = jobs.indexOf(get(p, k + "profession", "farmer").toLowerCase());
				try {
					if (job < 0 || get(p, k + "buy", "").isEmpty() || get(p, k + "sell", "").isEmpty()) {
						System.out.println("[Hylex] SKIPPED trade '" + id + "' (needs a known profession, buy and sell)");
						continue;
					}
					TRADES.put(id, job + ", " + Integer.parseInt(get(p, k + "career", "0")) + ", "
							+ Integer.parseInt(get(p, k + "level", "1")) + ", " + lit(get(p, k + "buy", "")) + ", "
							+ lit(get(p, k + "buy2", "")) + ", " + lit(get(p, k + "sell", "")) + ", "
							+ Integer.parseInt(get(p, k + "uses", "7")) + ", "
							+ Float.parseFloat(get(p, k + "chance", "1")) + "F");
				} catch (NumberFormatException e) {
					System.out.println("[Hylex] SKIPPED trade '" + id + "' (bad number)");
				}
			}
			for (String id : ids(p, "achievements")) {
				if (!validId(id, "achievement", jar)) {
					continue;
				}
				String k = "achievement." + id + ".";
				try {
					ACHIEVEMENTS.put(id, lit(id) + ", " + lit(get(p, k + "name", id)) + ", " + lit(get(p, k + "desc", "")) + ", "
							+ lit(get(p, k + "icon", "book")) + ", " + Integer.parseInt(get(p, k + "x", "0")) + ", "
							+ Integer.parseInt(get(p, k + "y", "0")) + ", " + lit(get(p, k + "parent", "")) + ", "
							+ lit(get(p, k + "trigger", "").toLowerCase()));
				} catch (NumberFormatException e) {
					System.out.println("[Hylex] SKIPPED achievement '" + id + "' (bad x or y)");
				}
			}
		}

		static void save(Path outFile, String name, String call, Map<String, String> entries) throws Exception {
			StringBuilder sb = new StringBuilder("package hylex;\n\n// AUTO-GENERATED by GenerateMods.java\n");
			sb.append("final class " + name + " {\n\n\tstatic void registerAll() {\n");
			for (String args : entries.values()) {
				sb.append("\t\t" + call + "(" + args + ");\n");
			}
			sb.append("\t}\n}\n");
			Files.write(outFile.resolveSibling(name + ".java"), sb.toString().getBytes(StandardCharsets.UTF_8));
		}

		static void write(Path outFile) throws Exception {
			save(outFile, "GeneratedDrops", "ModDrops.add", DROPS);
			save(outFile, "GeneratedTrades", "ModTrades.add", TRADES);
			save(outFile, "GeneratedAchievements", "ModAchievements.add", ACHIEVEMENTS);
			System.out.println("[Hylex] Wrote " + DROPS.size() + " drop rule(s), " + TRADES.size() + " trade(s), "
					+ ACHIEVEMENTS.size() + " achievement(s)");
		}
	}
}
