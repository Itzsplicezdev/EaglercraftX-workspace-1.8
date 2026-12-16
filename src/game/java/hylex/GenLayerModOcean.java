package hylex;

import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.gen.layer.GenLayer;
import net.minecraft.world.gen.layer.IntCache;

public class GenLayerModOcean extends GenLayer {

	public GenLayerModOcean(long seed, GenLayer parent) {
		super(seed);
		this.parent = parent;
	}

	public int[] getInts(int x, int z, int w, int h) {
		int[] in = this.parent.getInts(x, z, w, h);
		int[] out = IntCache.getIntCache(w * h);
		int ocean = BiomeGenBase.ocean.biomeID, deep = BiomeGenBase.deepOcean.biomeID;
		for (int j = 0; j < h; ++j) {
			for (int i = 0; i < w; ++i) {
				int id = in[i + j * w];
				if (id == ocean || id == deep) {
					id = ModBiomes.pickOcean(id, ModBiomes.cellRoll(this.worldGenSeed, x + i, z + j, 4));
				}
				out[i + j * w] = id;
			}
		}
		return out;
	}
}
