package hylex;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.ChunkPrimer;


public final class ModSkyTerrain {


	static final int HEIGHT = 0, RANGE = 1, DENSITY = 2, THICKNESS = 3, SCALE = 4, HILLS = 5, HILL_SCALE = 6,
			ROUGHNESS = 7, EDGE = 8, FLATNESS = 9, COAST = 10, TERRACE = 11, UNDERSIDE = 12, BOTTOM_NOISE = 13,
			FILLER_DEPTH = 14, PEAKS = 15, PEAK_HEIGHT = 16, PEAK_SCALE = 17, HOME = 18, HOME_RADIUS = 19,
			HOME_HEIGHT = 20, HOME_DEPTH = 21, LAYER_GAP = 22, LAYER_SHRINK = 23, DRIFT_SCALE = 24, MIN_THICKNESS = 25, COUNT = 26;


	private static final Object[][] OPTIONS = {
			{ "height", 1.0D, 250.0D, "typical top of the islands (y)" },
			{ "range", 0.0D, 120.0D, "how far whole islands drift up/down from height" },
			{ "density", 0.0D, 1.0D, "roughly the share of the sky that is island" },
			{ "thickness", 1.0D, 200.0D, "deepest underside of an island, in blocks" },
			{ "scale", 0.0005D, 0.2D, "island size: smaller = bigger islands (0.012 is about 80 blocks)" },
			{ "hills", 0.0D, 80.0D, "height of the hills on top of an island" },
			{ "hillScale", 0.0005D, 0.5D, "hill size: smaller = wider, gentler hills" },
			{ "roughness", 0.0D, 0.9D, "detail of the noise: 0 smooth, 0.5 natural, 0.8 craggy" },
			{ "edge", 0.01D, 1.0D, "how gradual the coast is: small = cliffs, large = wide shallow edges" },
			{ "flatness", 0.0D, 1.0D, "flattens island tops: 0 rolling, 1 almost table-flat" },
			{ "coast", 0.0D, 40.0D, "how many blocks the ground sinks toward the island edge" },
			{ "terrace", 0.0D, 32.0D, "step height of terraces in blocks (0 = off)" },
			{ "underside", 0.2D, 6.0D, "shape of the bottom: 1 cone, 2 bowl, 4 flat with a deep middle" },
			{ "bottomNoise", 0.0D, 1.0D, "how ragged the underside is" },
			{ "fillerDepth", 0.0D, 32.0D, "filler (dirt) blocks under the top block" },
			{ "peaks", 0.0D, 1.0D, "strength of ridged mountains on the islands (0 = none)" },
			{ "peakHeight", 0.0D, 120.0D, "height of those mountains at full strength" },
			{ "peakScale", 0.0005D, 0.5D, "mountain size: smaller = bigger ranges" },
			{ "home", 0.0D, 1.0D, "1 = always a solid spawn island around 0,0" },
			{ "homeRadius", 4.0D, 128.0D, "radius of the spawn island" },
			{ "homeHeight", 1.0D, 250.0D, "top of the spawn island (y)" },
			{ "homeDepth", 1.0D, 200.0D, "thickness of the spawn island" },
			{ "layerGap", 8.0D, 200.0D, "blocks between island layers (layers > 1)" },
			{ "layerShrink", 0.1D, 1.0D, "each higher layer: density and thickness times this" },
			{ "driftScale", 0.0002D, 0.2D, "size of the regions that drift up/down together" },
			{ "minThickness", 1.0D, 16.0D, "island edges thinner than this are left open (removes tiny specks)" },
	};

	private static final Object[][] GLOBALS = {
			{ "layers", 1.0D, 4.0D, 1.0D, "number of island layers stacked above each other" },
			{ "octaves", 1.0D, 8.0D, 4.0D, "noise detail levels (more = finer detail, a bit slower)" },
			{ "blend", 0.0D, 32.0D, 12.0D, "blocks over which neighbouring biomes blend" },
			{ "seed", -2147483648.0D, 2147483647.0D, 0.0D, "added to the world seed: a different island layout" },
	};

	private static final String[] BLOCK_OPTIONS = { "stone", "bottom", "top", "filler" };

	public static String describeOptions() {
		StringBuilder sb = new StringBuilder();
		for (Object[] o : OPTIONS) {
			sb.append("  sky.").append(o[0]).append("  (").append(o[1]).append(" .. ").append(o[2]).append(")  ").append(o[3]).append('\n');
		}
		for (Object[] o : GLOBALS) {
			sb.append("  sky.").append(o[0]).append("  [global] (").append(o[1]).append(" .. ").append(o[2]).append(", default ")
					.append(o[3]).append(")  ").append(o[4]).append('\n');
		}
		sb.append("  sky.engine  [global] hylex (default) or legacy (old generator)\n");
		sb.append("  sky.stone / sky.bottom / sky.top / sky.filler  block names (core, lowest block, surface overrides)\n");
		return sb.toString();
	}


    	static final class Profile {
		final double[] v = new double[COUNT];
		final boolean sky;
		IBlockState top, filler, stone, bottom;
		final Map<String, String> globals = new HashMap<String, String>();

		private Profile(boolean sky) {
			this.sky = sky;
		}

		static Profile build(BiomeGenBase biome) {
			if (!(biome instanceof ModBiome) || ((ModBiome) biome).terrainMode() != ModTerrain.SKY) {
				Profile p = new Profile(false); // a non-sky biome inside an island dimension: open void
				p.v[DENSITY] = 0.0D;
				p.v[THICKNESS] = 1.0D;
				p.v[HEIGHT] = 90.0D;
				p.v[SCALE] = 0.012D;
				p.v[HILL_SCALE] = 0.03D;
				p.v[PEAK_SCALE] = 0.024D;
				p.v[DRIFT_SCALE] = 0.004D;
				p.v[EDGE] = 0.2D;
				p.v[UNDERSIDE] = 1.5D;
				p.v[ROUGHNESS] = 0.45D;
				p.v[HOME_RADIUS] = 28.0D;
				p.v[HOME_HEIGHT] = 90.0D;
				p.v[HOME_DEPTH] = 20.0D;
				p.v[LAYER_GAP] = 45.0D;
				p.v[LAYER_SHRINK] = 0.6D;
				p.v[FILLER_DEPTH] = 3.0D;
				p.v[MIN_THICKNESS] = 3.0D;
				IBlockState s = Blocks.stone.getDefaultState();
				p.top = p.filler = p.stone = s;
				return p;
			}
			ModBiome b = (ModBiome) biome;
			Profile p = new Profile(true);
			double[] v = p.v;
			v[HEIGHT] = b.skyHeight();
			v[RANGE] = b.skyRange();
			v[DENSITY] = b.skyDensity();
			v[THICKNESS] = b.skyThickness();
			v[SCALE] = b.skyScale();
			v[HOME] = b.hasHome() ? 1.0D : 0.0D;
			Map<String, String> opts = b.skyOptions();
			apply(b, opts, v, "height", HEIGHT);
			apply(b, opts, v, "range", RANGE);
			apply(b, opts, v, "density", DENSITY);
			apply(b, opts, v, "thickness", THICKNESS);
			apply(b, opts, v, "scale", SCALE);
			v[HILLS] = Math.max(2.0D, v[RANGE] * 0.35D);
			v[HILL_SCALE] = v[SCALE] * 3.0D;
			v[ROUGHNESS] = 0.45D;
			v[EDGE] = 0.22D;
			v[FLATNESS] = 0.35D;
			v[COAST] = 3.0D;
			v[TERRACE] = 0.0D;
			v[UNDERSIDE] = 1.5D;
			v[BOTTOM_NOISE] = 0.35D;
			v[FILLER_DEPTH] = 3.0D;
			v[PEAKS] = 0.0D;
			v[PEAK_HEIGHT] = 30.0D;
			v[PEAK_SCALE] = v[SCALE] * 2.0D;
			v[HOME_RADIUS] = 28.0D;
			v[HOME_HEIGHT] = v[HEIGHT];
			v[HOME_DEPTH] = Math.max(8.0D, v[THICKNESS] * 0.8D);
			v[LAYER_GAP] = 45.0D;
			v[LAYER_SHRINK] = 0.6D;
			v[DRIFT_SCALE] = v[SCALE] * 0.35D;
			v[MIN_THICKNESS] = 3.0D;
			for (int i = 0; i < OPTIONS.length; ++i) {
				if (i != HEIGHT && i != RANGE && i != DENSITY && i != THICKNESS && i != SCALE) {
					apply(b, opts, v, (String) OPTIONS[i][0], i);
				}
			}
			b.surfaceTop(false);
			p.top = b.surfaceTop(false);
			p.filler = b.surfaceFiller();
			p.stone = Blocks.stone.getDefaultState();
			p.top = block(b, opts, "top", p.top);
			p.filler = block(b, opts, "filler", p.filler);
			p.stone = block(b, opts, "stone", p.stone);
			p.bottom = block(b, opts, "bottom", null);
			for (Object[] g : GLOBALS) {
				String key = norm((String) g[0]);
				if (opts.containsKey(key)) {
					p.globals.put(key, opts.get(key));
				}
			}
			if (opts.containsKey("engine")) {
				p.globals.put("engine", opts.get("engine").trim().toLowerCase());
			}
			for (String key : opts.keySet()) {
				if (!known(key)) {
					System.out.println("[Hylex] biome '" + b.biomeName + "': unknown option sky." + key
							+ " (ignored). Valid options:\n" + describeOptions());
				}
			}
			return p;
		}

		private static void apply(ModBiome b, Map<String, String> opts, double[] v, String name, int idx) {
			String raw = opts.get(norm(name));
			if (raw == null) {
				return;
			}
			double min = ((Double) OPTIONS[idx][1]).doubleValue(), max = ((Double) OPTIONS[idx][2]).doubleValue();
			try {
				String t = raw.trim().toLowerCase();
				double d = t.equals("true") ? 1.0D : (t.equals("false") ? 0.0D : Double.parseDouble(t));
				if (d < min || d > max || d != d) {
					System.out.println("[Hylex] biome '" + b.biomeName + "': sky." + name + "=" + raw + " is outside "
							+ min + " .. " + max + ", clamped");
					d = d != d ? min : Math.max(min, Math.min(max, d));
				}
				v[idx] = d;
			} catch (NumberFormatException e) {
				System.out.println("[Hylex] biome '" + b.biomeName + "': sky." + name + "=" + raw
						+ " is not a number, using " + v[idx]);
			}
		}

		private static IBlockState block(ModBiome b, Map<String, String> opts, String name, IBlockState fallback) {
			String raw = opts.get(name);
			if (raw == null || raw.trim().isEmpty()) {
				return fallback;
			}
			Block blk = ModBiome.lookup(raw.trim());
			if (blk == null || blk == Blocks.air) {
				System.out.println("[Hylex] biome '" + b.biomeName + "': sky." + name + " block '" + raw
						+ "' does not exist, using " + (fallback == null ? "nothing" : fallback.getBlock().getLocalizedName()));
				return fallback;
			}
			return blk.getDefaultState();
		}
	}

	private static boolean known(String key) {
		for (Object[] o : OPTIONS) {
			if (norm((String) o[0]).equals(key)) {
				return true;
			}
		}
		for (Object[] o : GLOBALS) {
			if (norm((String) o[0]).equals(key)) {
				return true;
			}
		}
		for (String s : BLOCK_OPTIONS) {
			if (s.equals(key)) {
				return true;
			}
		}
		return key.equals("engine");
	}

	static String norm(String key) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < key.length(); ++i) {
			char c = Character.toLowerCase(key.charAt(i));
			if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')) {
				sb.append(c);
			}
		}
		String s = sb.toString();
		return s.startsWith("sky") && s.length() > 3 && !s.equals("sky") ? s.substring(3) : s; // "skyHeight" = "height"
	}

	private static final Map<BiomeGenBase, Profile> PROFILES = new HashMap<BiomeGenBase, Profile>();

	static Profile profile(BiomeGenBase b) {
		Profile p = PROFILES.get(b);
		if (p == null) {
			p = Profile.build(b);
			PROFILES.put(b, p);
		}
		return p;
	}


	private final World world;
	private final long seed;
	private final int layers, octaves, blendCells;

	private ModSkyTerrain(World world, Profile first) {
		this.world = world;
		this.layers = (int) global(first, 0);
		this.octaves = (int) global(first, 1);
		this.blendCells = ((int) global(first, 2) + 3) / 4;
		this.seed = world.getSeed() * 6364136223846793005L + (long) global(first, 3) * 1442695040888963407L + 0x5C1A1D5L;
	}

	private static double global(Profile p, int idx) {
		Object[] g = GLOBALS[idx];
		double def = ((Double) g[3]).doubleValue();
		String raw = p.globals.get(norm((String) g[0]));
		if (raw == null) {
			return def;
		}
		try {
			double d = Double.parseDouble(raw.trim());
			return Math.max(((Double) g[1]).doubleValue(), Math.min(((Double) g[2]).doubleValue(), d));
		} catch (NumberFormatException e) {
			System.out.println("[Hylex] sky." + g[0] + "=" + raw + " is not a number, using " + def);
			return def;
		}
	}

	static ModSkyTerrain forDimension(ModDimension def, World world) {
		if (def.biomes == null || def.biomes.length == 0) {
			return null;
		}
		BiomeGenBase[] all = BiomeGenBase.getBiomeGenArray();
		List<BiomeGenBase> found = new ArrayList<BiomeGenBase>();
		for (String name : def.biomes) {
			String n = ModBiomes.norm(name);
			BiomeGenBase hit = null;
			for (int i = 0; i < all.length && hit == null; ++i) {
				if (all[i] != null && (n.equals(ModBiomes.norm(all[i].biomeName)) || n.equals(String.valueOf(all[i].biomeID)))) {
					hit = all[i];
				}
			}
			if (hit == null) {
				return null; 
			}
			if (!(hit instanceof ModBiome) || ((ModBiome) hit).terrainMode() != ModTerrain.SKY) {
				return null; 
			}
			found.add(hit);
		}
		Profile first = profile(found.get(0));
		if ("legacy".equals(first.globals.get("engine"))) {
			System.out.println("[Hylex] dimension '" + def.name + "': sky.engine=legacy, using the old island generator");
			return null;
		}
		ModSkyTerrain t = new ModSkyTerrain(world, first);
		System.out.println("[Hylex] dimension '" + def.name + "': Hylex sky-island terrain (" + found.size()
				+ " biomes, layers " + t.layers + ", octaves " + t.octaves + ", blend " + (t.blendCells * 4) + ")");
		return t;
	}

	void generate(ChunkPrimer primer, int cx, int cz, BiomeGenBase[] biomes) {
		int r = this.blendCells;
		int n = 5 + 2 * r;
		double[][][] raw = new double[n][n][];
		int bx = cx * 16, bz = cz * 16;
		for (int i = 0; i < n; ++i) {
			for (int j = 0; j < n; ++j) {
				BiomeGenBase b = this.world.getWorldChunkManager()
						.getBiomeGenerator(new BlockPos(bx + (i - r) * 4, 0, bz + (j - r) * 4));
				raw[i][j] = profile(b).v;
			}
		}
		// smoothed parameters on the 5x5 lattice inside the chunk (box filter of radius r cells)
		double[][][] lat = new double[5][5][];
		int w = (2 * r + 1) * (2 * r + 1);
		for (int a = 0; a < 5; ++a) {
			for (int c = 0; c < 5; ++c) {
				double[] acc = new double[COUNT];
				for (int i = a; i <= a + 2 * r; ++i) {
					for (int j = c; j <= c + 2 * r; ++j) {
						double[] v = raw[i][j];
						for (int k = 0; k < COUNT; ++k) {
							acc[k] += v[k];
						}
					}
				}
				for (int k = 0; k < COUNT; ++k) {
					acc[k] /= w;
				}
				lat[a][c] = acc;
			}
		}
		double[] p = new double[COUNT];
		for (int lx = 0; lx < 16; ++lx) {
			for (int lz = 0; lz < 16; ++lz) {
				int a = lx >> 2, c = lz >> 2;
				double fx = (lx & 3) / 4.0D, fz = (lz & 3) / 4.0D;
				double[] p00 = lat[a][c], p10 = lat[a + 1][c], p01 = lat[a][c + 1], p11 = lat[a + 1][c + 1];
				for (int k = 0; k < COUNT; ++k) {
					double top = p00[k] + (p10[k] - p00[k]) * fx;
					double bot = p01[k] + (p11[k] - p01[k]) * fx;
					p[k] = top + (bot - top) * fz;
				}
				BiomeGenBase cb = biomes != null && biomes.length >= 256 ? biomes[lz * 16 + lx] : null;
				Profile prof = profile(cb != null ? cb : this.world.getWorldChunkManager()
						.getBiomeGenerator(new BlockPos(bx + lx, 0, bz + lz)));
				this.column(primer, lx, lz, bx + lx, bz + lz, p, prof);
			}
		}
	}

	private static final long MASK = 0x1F3A5C7EL, HILL = 0x2B4D6F81L, DRIFT = 0x3C5E7092L, BOTTOM = 0x4D6F81A3L,
			PEAK = 0x5E7092B4L;

	private void column(ChunkPrimer primer, int lx, int lz, int x, int z, double[] p, Profile prof) {
		if (prof.top == null) {
			return;
		}
		int fillerDepth = (int) Math.round(p[FILLER_DEPTH]);
		double rough = p[ROUGHNESS];
		for (int li = 0; li < this.layers; ++li) {
			long ls = this.seed + (long) li * 0x5DEECE66DL;
			double shrink = li == 0 ? 1.0D : Math.pow(p[LAYER_SHRINK], li);
			double sc = p[SCALE] * (1.0D + li * 0.5D); // higher layers: smaller islands

			// 1. is there island here, and how far inside it (0 at the coast, 1 deep inside)
			// the outline uses one octave less and a softer roughness than the hills: clean coasts, no confetti
			double m = clamp(fbm(ls ^ MASK, x * sc, z * sc, Math.max(1, this.octaves - 1), rough * 0.8D) * 1.8D, -1.0D,
					1.0D) * 0.5D + 0.5D;
			double dens = p[DENSITY] * shrink;
			double t = 0.5D + (0.5D - dens) * 0.45D; // calibrated so density is roughly the share of sky covered
			double isl = dens <= 0.0D ? 0.0D : smooth(t, t + p[EDGE], m);
			double hw = 0.0D;
			if (li == 0 && p[HOME] > 0.0D) {
				double d = Math.sqrt((double) x * x + (double) z * z);
				hw = p[HOME] * (1.0D - smooth(p[HOME_RADIUS] * 0.6D, p[HOME_RADIUS], d));
				isl = Math.max(isl, hw);
			}
			if (isl <= 0.0D) {
				continue;
			}

			// 2. top surface: region drift + hills (flattened) + optional ridged peaks - coastal drop
			double drift = fbm(ls ^ DRIFT, x * p[DRIFT_SCALE], z * p[DRIFT_SCALE], 2, 0.5D) * 1.6D;
			double h = clamp(fbm(ls ^ HILL, x * p[HILL_SCALE], z * p[HILL_SCALE], this.octaves, rough) * 1.6D, -1.0D, 1.0D);
			double fl = p[FLATNESS];
			h = h * (1.0D - fl) + h * h * h * fl;
			double top = p[HEIGHT] + li * p[LAYER_GAP] + clamp(drift, -1.0D, 1.0D) * p[RANGE]
					+ h * p[HILLS] * (0.35D + 0.65D * isl) - p[COAST] * (1.0D - isl);
			if (p[PEAKS] > 0.0D && p[PEAK_HEIGHT] > 0.0D) {
				double rg = 1.0D - Math.abs(noise(ls ^ PEAK, x * p[PEAK_SCALE], z * p[PEAK_SCALE]));
				rg = rg * rg * rg;
				top += p[PEAKS] * p[PEAK_HEIGHT] * rg * isl * isl;
			}
			if (p[TERRACE] >= 1.0D) {
				double k = top / p[TERRACE];
				double base = Math.floor(k);
				top = (base + smooth(0.35D, 0.65D, k - base)) * p[TERRACE];
			}
			if (hw > 0.0D) {
				top += (p[HOME_HEIGHT] - top) * hw;
			}

			// 3. underside
			double bn = fbm(ls ^ BOTTOM, x * sc * 5.0D, z * sc * 5.0D, 2, 0.5D);
			double depth = p[THICKNESS] * shrink * Math.pow(isl, p[UNDERSIDE])
					* (1.0D - p[BOTTOM_NOISE] * 0.5D * (1.0D + clamp(bn * 1.6D, -1.0D, 1.0D)));
			if (hw > 0.0D) {
				depth = Math.max(depth, p[HOME_DEPTH] * hw);
			}
			if (depth < Math.max(1.0D, p[MIN_THICKNESS] * (hw > 0.0D ? 0.0D : 1.0D))) {
				continue; // too thin: open sky, gives a clean natural coastline
			}

			int yt = (int) Math.round(clamp(top, 2.0D, 255.0D));
			int yb = Math.max(1, yt - (int) Math.round(depth) + 1);
			for (int y = yt; y >= yb; --y) {
				int d = yt - y;
				IBlockState s = d == 0 ? prof.top : (d <= fillerDepth ? prof.filler : prof.stone);
				if (y == yb && prof.bottom != null && yt - yb > fillerDepth + 1) {
					s = prof.bottom;
				}
				primer.setBlockState(lx, y, lz, s);
			}
		}
	}

	// ------------------------------------------------------------------ noise (gradient noise, deterministic)

	private static final double[] GX = new double[16], GZ = new double[16];

	static {
		for (int i = 0; i < 16; ++i) {
			double a = i * Math.PI / 8.0D + 0.2D;
			GX[i] = Math.cos(a);
			GZ[i] = Math.sin(a);
		}
	}

	private static long mix(long z) {
		z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
		z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
		return z ^ (z >>> 31);
	}

	private static double grad(long seed, int ix, int iz, double dx, double dz) {
		int h = (int) (mix(seed ^ ((long) ix * 0x9E3779B97F4A7C15L) ^ ((long) iz * 0xC2B2AE3D27D4EB4FL)) >>> 60);
		return GX[h] * dx + GZ[h] * dz;
	}

	private static double fade(double t) {
		return t * t * t * (t * (t * 6.0D - 15.0D) + 10.0D);
	}

	/** Smooth gradient noise, about -1..1. */
	static double noise(long seed, double x, double z) {
		double flx = Math.floor(x), flz = Math.floor(z);
		int ix = (int) flx, iz = (int) flz;
		double fx = x - flx, fz = z - flz;
		double u = fade(fx), w = fade(fz);
		double a = grad(seed, ix, iz, fx, fz);
		double b = grad(seed, ix + 1, iz, fx - 1.0D, fz);
		double c = grad(seed, ix, iz + 1, fx, fz - 1.0D);
		double d = grad(seed, ix + 1, iz + 1, fx - 1.0D, fz - 1.0D);
		double ab = a + (b - a) * u, cd = c + (d - c) * u;
		return (ab + (cd - ab) * w) * 1.41D;
	}

	/** Fractal noise: 'octaves' layers, each twice as fine and 'rough' times as strong. About -1..1 (narrower). */
	static double fbm(long seed, double x, double z, int octaves, double rough) {
		double sum = 0.0D, amp = 1.0D, norm = 0.0D, f = 1.0D;
		for (int i = 0; i < octaves; ++i) {
			sum += amp * noise(seed + (long) i * 1013904223L, x * f + i * 17.31D, z * f - i * 9.73D);
			norm += amp;
			amp *= rough;
			f *= 2.03D;
		}
		return norm > 0.0D ? sum / norm : 0.0D;
	}

	private static double smooth(double e0, double e1, double x) {
		if (e1 <= e0) {
			return x >= e0 ? 1.0D : 0.0D;
		}
		double t = clamp((x - e0) / (e1 - e0), 0.0D, 1.0D);
		return t * t * (3.0D - 2.0D * t);
	}

	private static double clamp(double v, double lo, double hi) {
		return v < lo ? lo : (v > hi ? hi : v);
	}
}
