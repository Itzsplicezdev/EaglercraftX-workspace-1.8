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
		return dim >= 1 && dim <= 2 && !DIM_RARE[dim].isEmpty();
	}

	public static int rollLand(int biomeId, int roll) {
		float r = (float) roll / 10000.0F, acc = 0.0F;
		for (int i = 0; i < LAND_RARE.size(); ++i) {
			Rare e = LAND_RARE.get(i);
			acc += e.chance;
			if (r < acc) {
				return e.id;
			}
		}
		return biomeId;
	}

	public static int pickOcean(int oceanId, float roll) {
		boolean deep = oceanId == BiomeGenBase.deepOcean.biomeID;
		float acc = 0.0F;
		for (int i = 0; i < OCEAN_RARE.size(); ++i) {
			Rare e = OCEAN_RARE.get(i);
			if (e.kind == ANY_OCEAN || (e.kind == DEEP && deep) || (e.kind == OCEAN && !deep)) {
				acc += e.chance;
				if (roll < acc) {
					return e.id;
				}
			}
		}
		return oceanId;
	}

	public static void setDimensionSeed(int dim, long seed) {
		if (dim >= 0 && dim <= 2) {
			DIM_SEED[dim] = seed;
		}
	}

	public static BiomeGenBase dimensionBiome(BiomeGenBase vanilla, int x, int z) {
		int dim = vanilla == BiomeGenBase.hell ? 1 : (vanilla == BiomeGenBase.sky ? 2 : 0);
		if (dim == 0 || DIM_RARE[dim].isEmpty()) {
			return vanilla;
		}
		if (dim == 2 && (long) x * x + (long) z * z < 4096L) {
			return vanilla;
		}
		float roll = cellRoll(DIM_SEED[dim] + dim, x, z, dim == 1 ? 6 : 5);
		float acc = 0.0F;
		List<Rare> l = DIM_RARE[dim];
		for (int i = 0; i < l.size(); ++i) {
			acc += l.get(i).chance;
			if (roll < acc) {
				BiomeGenBase b = BiomeGenBase.getBiome(l.get(i).id);
				return b != null ? b : vanilla;
			}
		}
		return vanilla;
	}

	private static long mix(long z) {
		z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
		z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
		return z ^ (z >>> 31);
	}

	public static float cellRoll(long seed, int x, int z, int shift) {
		int cx = x >> shift, cz = z >> shift, mask = (1 << shift) - 1;
		long best = 0L, bestD = Long.MAX_VALUE;
		for (int dx = -1; dx <= 1; ++dx) {
			for (int dz = -1; dz <= 1; ++dz) {
				int gx = cx + dx, gz = cz + dz;
				long h = mix(seed ^ mix((long) gx * 341873128712L + (long) gz * 132897987541L));
				long px = ((long) gx << shift) + (h & mask);
				long pz = ((long) gz << shift) + ((h >>> 20) & mask);
				long ddx = (long) x - px, ddz = (long) z - pz;
				long d = ddx * ddx + ddz * ddz;
				if (d < bestD) {
					bestD = d;
					best = h;
				}
			}
		}
		return (float) ((best >>> 40) & 0xFFFFFFL) / 16777216.0F;
	}

	private static BiomeGenBase find(BiomeGenBase[] all, String key) {
		for (int i = 0; i < all.length; ++i) {
			BiomeGenBase b = all[i];
			if (b != null && (key.equals(norm(b.biomeName)) || key.equals(String.valueOf(b.biomeID)))) {
				return b;
			}
		}
		return null;
	}

	private static String ruleFor(BiomeGenBase[] all, BiomeGenBase b) {
		String r = RULES.get(norm(b.biomeName));
		if (r == null) {
			r = RULES.get(String.valueOf(b.biomeID));
		}
		if (r == null && b.biomeID >= 128 && all[b.biomeID - 128] != null) {
			BiomeGenBase base = all[b.biomeID - 128];
			r = RULES.get(norm(base.biomeName));
			if (r == null) {
				r = RULES.get(String.valueOf(base.biomeID));
			}
		}
		return r;
	}

	private static BiomeGenBase target(BiomeGenBase[] all, BiomeGenBase b) {
		String rule = ruleFor(all, b);
		if (rule == null) {
			return null;
		}
		BiomeGenBase cur = null;
		for (int step = 0; step < 8 && rule != null; ++step) {
			cur = find(all, rule);
			if (cur == null) {
				return null;
			}
			rule = ruleFor(all, cur);
		}
		if (rule != null || cur == b) {
			return null;
		}
		return cur;
	}

	private static void rebuild() {
		BiomeGenBase[] all = BiomeGenBase.getBiomeGenArray();
		BiomeGenBase[] t = new BiomeGenBase[all.length];
		boolean any = false;
		BiomeGenBase allTarget = allReplacement == null ? null : find(all, allReplacement);
		for (int i = 0; i < all.length; ++i) {
			if (all[i] == null) {
				continue;
			}
			BiomeGenBase r = target(all, all[i]);
			if (allTarget != null) {
				BiomeGenBase end = r != null ? r : all[i];
				if (end != allTarget && !isHellOrEnd(end.biomeID)) {
					r = allTarget;
				}
			}
			if (r != null && r != all[i]) {
				t[i] = r;
				any = true;
			}
		}
		table = any ? t : null;
		spawnList = null;
	}
}