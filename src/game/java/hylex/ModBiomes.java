package hylex;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.world.biome.BiomeGenBase;

public final class ModBiomes {

	private ModBiomes() {
	}

	private static final Map<String, String> RULES = new LinkedHashMap<String, String>();

	private static BiomeGenBase[] table;

	private static String allReplacement;

	private static List<BiomeGenBase> spawnList;

	private static boolean isHellOrEnd(int id) {
		return id == 8 || id == 9;
	}

	public static int freeId(int wanted) {
		BiomeGenBase[] all = BiomeGenBase.getBiomeGenArray();
		if (wanted >= 0 && wanted < all.length && all[wanted] == null) {
			return wanted;
		}
		for (int i = 40; i < 128; ++i) {
			if (all[i] == null) {
				if (wanted >= 0) {
					System.out.println("[Hylex] biome id " + wanted + " is taken, using " + i + " instead");
				}
				return i;
			}
		}
		throw new IllegalStateException("no free biome id left");
	}

	public static String norm(String s) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < s.length(); ++i) {
			char c = Character.toLowerCase(s.charAt(i));
			if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '+') {
				sb.append(c);
			}
		}
		return sb.toString();
	}

	public static boolean matches(BiomeGenBase biome, String[] wanted) {
		if (biome == null) {
			return false;
		}
		BiomeGenBase[] all = BiomeGenBase.getBiomeGenArray();
		BiomeGenBase base = biome.biomeID >= 128 && all[biome.biomeID - 128] != null ? all[biome.biomeID - 128] : biome;
		String name = norm(base.biomeName);
		String id = String.valueOf(base.biomeID);
		for (String w : wanted) {
			if (w.equals("all") || w.equals(name) || w.equals(id)) {
				return true;
			}
		}
		return false;
	}

	public static void disable(String biome, String replacement) {
		RULES.put(norm(biome), norm(replacement));
		rebuild();
	}

	public static BiomeGenBase resolve(BiomeGenBase biome) {
		BiomeGenBase[] t = table;
		if (t == null || biome == null) {
			return biome;
		}
		int id = biome.biomeID;
		if (id >= 0 && id < t.length && t[id] != null) {
			return t[id];
		}
		return biome;
	}

	public static void disableAll(String replacement) {
		allReplacement = norm(replacement);
		rebuild();
	}

	public static List<BiomeGenBase> spawnBiomes(List<BiomeGenBase> vanilla) {
		if (table == null) {
			return vanilla;
		}
		List<BiomeGenBase> l = spawnList;
		if (l == null) {
			BiomeGenBase[] all = BiomeGenBase.getBiomeGenArray();
			List<BiomeGenBase> built = new ArrayList<BiomeGenBase>();
			for (int i = 0; i < all.length; ++i) {
				if (all[i] != null && !isHellOrEnd(i)) {
					built.add(all[i]);
				}
			}
			l = Collections.unmodifiableList(built);
			spawnList = l;
		}
		return l;
	}

	public static boolean isDisabled(BiomeGenBase biome) {
		return resolve(biome) != biome;
	}

	public static final int LAND = 0, OCEAN = 1, DEEP = 2, ANY_OCEAN = 3;

	private static final class Rare {
		final int id, kind;
		final float chance;

		Rare(int id, int kind, float chance) {
			this.id = id;
			this.kind = kind;
			this.chance = chance;
		}
	}

	private static final List<Rare> LAND_RARE = new ArrayList<Rare>();
	private static final List<Rare> OCEAN_RARE = new ArrayList<Rare>();
	@SuppressWarnings("unchecked")
	private static final List<Rare>[] DIM_RARE = new List[] { new ArrayList<Rare>(), new ArrayList<Rare>(),
			new ArrayList<Rare>() };
	private static final long[] DIM_SEED = new long[3];

	public static void rare(int dim, int biomeId, float chance, String replaces) {
		if (chance <= 0.0F || dim < 0 || dim > 2) {
			return;
		}
		if (dim != 0) {
			DIM_RARE[dim].add(new Rare(biomeId, LAND, chance));
		} else if ("ocean".equals(replaces)) {
			OCEAN_RARE.add(new Rare(biomeId, OCEAN, chance));
		} else if ("deepocean".equals(replaces)) {
			OCEAN_RARE.add(new Rare(biomeId, DEEP, chance));
		} else if ("anyocean".equals(replaces)) {
			OCEAN_RARE.add(new Rare(biomeId, ANY_OCEAN, chance));
		} else {
			LAND_RARE.add(new Rare(biomeId, LAND, chance));
		}
	}

	public static boolean hasRare() {
		return !LAND_RARE.isEmpty();
	}

	public static boolean hasOceanRare() {
		return !OCEAN_RARE.isEmpty();
	}

	public static boolean hasDimension(int dim) {
		return dim >= 1 && dim