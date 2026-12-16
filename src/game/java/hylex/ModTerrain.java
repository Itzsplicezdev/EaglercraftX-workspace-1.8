package hylex;

import net.lax1dude.eaglercraft.v1_8.EaglercraftRandom;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.NoiseGeneratorPerlin;

public final class ModTerrain {

	public static final int NORMAL = 0, SKY = 1;
	public static final int HOME_RADIUS = 16;

	private static boolean ready;
	private static boolean announced;
	private static long noiseSeed;
	private static NoiseGeneratorPerlin mask, level, hills, rough;

	private ModTerrain() {
	}

	public static boolean allowStructures(BiomeGenBase biome) {
		return !(biome instanceof ModBiome) || ((ModBiome) biome).allowsVanillaStructures();
	}

	public static boolean hasHome(BiomeGenBase biome) {
		return biome instanceof ModBiome && ((ModBiome) biome).terrainMode() == SKY && ((ModBiome) biome).hasHome();
	}

	public static boolean inHome(int wx, int wz) {
		return (long) wx * wx + (long) wz * wz <= (long) HOME_RADIUS * HOME_RADIUS;
	}

	private static void init(long seed) {
		if (ready && seed == noiseSeed) {
			return;
		}
		EaglercraftRandom r = new EaglercraftRandom(seed ^ 0x5CA15L);
		mask = new NoiseGeneratorPerlin(r, 1);
		level = new NoiseGeneratorPerlin(r, 1);
		hills = new NoiseGeneratorPerlin(r, 1);
		rough = new NoiseGeneratorPerlin(r, 1);
		noiseSeed = seed;
		ready = true;
	}

	private static double fbm(NoiseGeneratorPerlin n, double x, double z) {
		return (n.func_151601_a(x, z) + 0.5D * n.func_151601_a(x * 2.0D + 53.1D, z * 2.0D - 17.7D)
				+ 0.25D * n.func_151601_a(x * 4.0D - 9.3D, z * 4.0D + 101.7D)) / 1.75D;
	}

	static boolean column(ModBiome b, int wx, int wz, int sea, int[] out) {
		if (b.hasHome() && inHome(wx, wz)) {
			double d = Math.sqrt((double) wx * (double) wx + (double) wz * (double) wz);
			out[1] = sea;
			out[0] = Math.max(1, sea - (4 + (int) ((double) HOME_RADIUS - d) * 7 / 10));
			return true;
		}
		double s = b.skyScale();
		double m = fbm(mask, (double) wx * s, (double) wz * s);
		double thr = 0.5D - (double) b.skyDensity();
		if (m <= thr) {
			return false;
		}
		double t = Math.min(1.0D, (m - thr) / 0.35D);
		double sm = t * t * (3.0D - 2.0D * t);
		double lv = level.func_151601_a((double) wx * s * 0.35D, (double) wz * s * 0.35D);
		double base = (double) b.skyHeight() + lv * (double) b.skyRange();
		double top = base + hills.func_151601_a((double) wx * 0.05D, (double) wz * 0.05D) * 2.5D;
		double edge = Math.min(1.0D, t * 3.0D);
		top -= (1.0D - edge * edge * (3.0D - 2.0D * edge)) * 3.0D; // rounded rims
		double thick = 3.0D + ((double) b.skyThickness() - 3.0D) * sm;
		double bottom = top - thick - rough.func_151601_a((double) wx * 0.12D, (double) wz * 0.12D) * 2.5D * sm;
		int ti = Math.min(250, (int) Math.round(top));
		int bi = Math.max(1, (int) Math.round(bottom));
		if (ti - bi < 2) {
			bi = Math.max(1, ti - 2);
		}
		if (ti < 3) {
			return false;
		}
		out[0] = bi;
		out[1] = ti;
		return true;
	}

	public static void shape(World world, ChunkPrimer primer, int chunkX, int chunkZ, BiomeGenBase[] biomes) {
		boolean any = false;
		for (int k = 0; k < 256; ++k) {
			if (biomes[k] instanceof ModBiome && ((ModBiome) biomes[k]).terrainMode() == SKY) {
				any = true;
				break;
			}
		}
		if (!any) {
			return;
		}
		init(world.getSeed());
		if (!announced) {
			announced = true;
			System.out.println("[Hylex] ModTerrain: sky islands get their uhh top hopefully or dirt surface inside shape()");
		}
		int sea = world.func_181545_F();
		IBlockState air = Blocks.air.getDefaultState();
		IBlockState stone = Blocks.stone.getDefaultState();
		int[] col = new int[2];
		for (int z = 0; z < 16; ++z) {
			for (int x = 0; x < 16; ++x) {
				BiomeGenBase bg = biomes[x + z * 16];
				if (!(bg instanceof ModBiome) || ((ModBiome) bg).terrainMode() != SKY) {
					continue;
				}
				for (int y = 0; y < 256; ++y) {
					primer.setBlockState(x, y, z, air);
				}
				int wx = chunkX * 16 + x, wz = chunkZ * 16 + z;
				if (column((ModBiome) bg, wx, wz, sea, col)) {
					for (int y = col[0]; y <= col[1]; ++y) {
						primer.setBlockState(x, y, z, stone);
					}
					ModBiome mb = (ModBiome) bg;
					boolean home = mb.hasHome() && inHome(wx, wz);
					primer.setBlockState(x, col[1], z, mb.surfaceTop(home));
					int depth = 3 + ((wx ^ wz) & 1);
					IBlockState filler = mb.surfaceFiller();
					for (int y = col[1] - 1; y >= Math.max(col[0], col[1] - depth); --y) {
						primer.setBlockState(x, y, z, filler);
					}
				}
			}
		}
	}
}
