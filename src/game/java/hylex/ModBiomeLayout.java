package hylex;

import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManagerHell;

public class ModBiomeLayout extends WorldChunkManagerHell {

	private final BiomeGenBase[] biomes;
	private final float[] share;
	private final int shift;
	private final long seed;
	private final ModDimension def;
	private final World world;

	public ModBiomeLayout(ModDimension def, World world, BiomeGenBase[] biomes, float[] weights) {
		super(biomes[0], 0.5F);
		this.def = def;
		this.world = world;
		this.biomes = biomes;
		this.shift = Math.max(3, Math.min(9, def.biomeScale));
		this.seed = world.getSeed() + (long) def.id * 7919L;
		float total = 0.0F;
		for (int i = 0; i < biomes.length; ++i) {
			total += i < weights.length && weights[i] > 0.0F ? weights[i] : 1.0F;
		}
		this.share = new float[biomes.length];
		float acc = 0.0F;
		for (int i = 0; i < biomes.length; ++i) {
			acc += (i < weights.length && weights[i] > 0.0F ? weights[i] : 1.0F) / total;
			this.share[i] = acc;
		}
		this.share[biomes.length - 1] = 1.0F;
	}

	public BiomeGenBase at(int x, int z) {
		float roll = ModBiomes.cellRoll(this.seed, x, z, this.shift);
		BiomeGenBase b = this.biomes[this.biomes.length - 1];
		for (int i = 0; i < this.share.length; ++i) {
			if (roll < this.share[i]) {
				b = this.biomes[i];
				break;
			}
		}
		return this.def.hooks.biomeAt(this.world, x, z, b);
	}

	@Override
	public BiomeGenBase getBiomeGenerator(BlockPos pos) {
		return this.at(pos.getX(), pos.getZ());
	}

	@Override
	public BiomeGenBase getBiomeGenerator(BlockPos pos, BiomeGenBase fallback) {
		return this.at(pos.getX(), pos.getZ());
	}

	@Override
	public BiomeGenBase[] getBiomesForGeneration(BiomeGenBase[] out, int x, int z, int width, int height) {
		if (out == null || out.length < width * height) {
			out = new BiomeGenBase[width * height];
		}
		for (int dz = 0; dz < height; ++dz) {
			for (int dx = 0; dx < width; ++dx) {
				out[dz * width + dx] = this.at((x + dx) * 4 + 2, (z + dz) * 4 + 2);
			}
		}
		return out;
	}

	@Override
	public BiomeGenBase[] loadBlockGeneratorData(BiomeGenBase[] out, int x, int z, int width, int depth) {
		return this.fill(out, x, z, width, depth);
	}

	@Override
	public BiomeGenBase[] getBiomeGenAt(BiomeGenBase[] out, int x, int z, int width, int length, boolean cache) {
		return this.fill(out, x, z, width, length);
	}

	private BiomeGenBase[] fill(BiomeGenBase[] out, int x, int z, int width, int length) {
		if (out == null || out.length < width * length) {
			out = new BiomeGenBase[width * length];
		}
		for (int dz = 0; dz < length; ++dz) {
			for (int dx = 0; dx < width; ++dx) {
				out[dz * width + dx] = this.at(x + dx, z + dz);
			}
		}
		return out;
	}
}