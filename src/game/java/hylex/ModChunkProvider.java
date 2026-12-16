package hylex;

import java.util.List;

import net.minecraft.block.BlockFalling;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.util.BlockPos;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;

public class ModChunkProvider implements IChunkProvider {
	private final IChunkProvider inner;
	private final World world;
	private final int dim;

	private ModChunkProvider(IChunkProvider inner, World world, int dim) {
		this.inner = inner;
		this.world = world;
		this.dim = dim;
	}

	public static IChunkProvider wrapIfNeeded(IChunkProvider inner, World world, int dim) {
		ModBiomes.setDimensionSeed(dim, world.getSeed());
		if (ModBiomes.hasDimension(dim) || ModStructures.has(dim)) {
			return new ModChunkProvider(inner, world, dim);
		}
		return inner;
	}

	public boolean chunkExists(int x, int z) {
		return this.inner.chunkExists(x, z);
	}

	public Chunk provideChunk(int x, int z) {
		Chunk chunk = this.inner.provideChunk(x, z);
		if (ModBiomes.hasDimension(this.dim)) {
			BiomeGenBase[] biomes = this.world.getWorldChunkManager().loadBlockGeneratorData(null, x * 16, z * 16, 16,
					16);
			byte[] ids = chunk.getBiomeArray();
			for (int k = 0; k < ids.length; ++k) {
				ids[k] = (byte) biomes[k].biomeID;
			}
		}
		return chunk;
	}

	public Chunk provideChunk(BlockPos pos) {
		return this.provideChunk(pos.getX() >> 4, pos.getZ() >> 4);
	}

	public void populate(IChunkProvider provider, int x, int z) {
		this.inner.populate(provider, x, z);
		BlockFalling.fallInstantly = true;
		BlockPos origin = new BlockPos(x * 16, 0, z * 16);
		BiomeGenBase biome = this.world.getBiomeGenForCoords(origin.add(16, 0, 16));
		if (biome instanceof ModBiome) {
			biome.decorate(this.world, this.world.rand, origin);
		}
		ModStructures.populate(this.world, this.dim, x, z);
		BlockFalling.fallInstantly = false;
	}

	public boolean func_177460_a(IChunkProvider provider, Chunk chunk, int x, int z) {
		return this.inner.func_177460_a(provider, chunk, x, z);
	}

	public boolean saveChunks(boolean all, IProgressUpdate progress) {
		return this.inner.saveChunks(all, progress);
	}

	public void saveExtraData() {
		this.inner.saveExtraData();
	}

	public boolean unloadQueuedChunks() {
		return this.inner.unloadQueuedChunks();
	}

	public boolean canSave() {
		return this.inner.canSave();
	}

	public String makeString() {
		return this.inner.makeString();
	}

	public List<BiomeGenBase.SpawnListEntry> getPossibleCreatures(EnumCreatureType type, BlockPos pos) {
		return this.inner.getPossibleCreatures(type, pos);
	}

	public BlockPos getStrongholdGen(World world, String name, BlockPos pos) {
		return this.inner.getStrongholdGen(world, name, pos);
	}

	public int getLoadedChunkCount() {
		return this.inner.getLoadedChunkCount();
	}

	public void recreateStructures(Chunk chunk, int x, int z) {
		this.inner.recreateStructures(chunk, x, z);
	}

	public Chunk getLoadedChunk(int x, int z) {
		return this.inner.getLoadedChunk(x, z);
	}
}