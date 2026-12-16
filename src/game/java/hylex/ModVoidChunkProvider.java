package hylex;

import java.util.List;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.util.BlockPos;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.chunk.IChunkProvider;

public class ModVoidChunkProvider implements IChunkProvider {

	private final World world;

	public ModVoidChunkProvider(World world) {
		this.world = world;
	}

	public boolean chunkExists(int x, int z) {
		return true;
	}

	public Chunk provideChunk(int x, int z) {
		Chunk chunk = new Chunk(this.world, new ChunkPrimer(), x, z);
		BiomeGenBase[] biomes = this.world.getWorldChunkManager().loadBlockGeneratorData(null, x * 16, z * 16, 16, 16);
		byte[] ids = chunk.getBiomeArray();
		for (int k = 0; k < ids.length; ++k) {
			ids[k] = (byte) biomes[k].biomeID;
		}
		chunk.generateSkylightMap();
		return chunk;
	}

	public Chunk provideChunk(BlockPos pos) {
		return this.provideChunk(pos.getX() >> 4, pos.getZ() >> 4);
	}

	public void populate(IChunkProvider provider, int x, int z) {
	}

	public boolean func_177460_a(IChunkProvider provider, Chunk chunk, int x, int z) {
		return false;
	}

	public boolean saveChunks(boolean all, IProgressUpdate progress) {
		return true;
	}

	public void saveExtraData() {
	}

	public boolean unloadQueuedChunks() {
		return false;
	}

	public boolean canSave() {
		return true;
	}

	public String makeString() {
		return "ModVoidSource";
	}

	public List<BiomeGenBase.SpawnListEntry> getPossibleCreatures(EnumCreatureType type, BlockPos pos) {
		return this.world.getBiomeGenForCoords(pos).getSpawnableList(type);
	}

	public BlockPos getStrongholdGen(World world, String name, BlockPos pos) {
		return null;
	}

	public int getLoadedChunkCount() {
		return 0;
	}

	public void recreateStructures(Chunk chunk, int x, int z) {
	}

	public Chunk getLoadedChunk(int x, int z) {
		return this.provideChunk(x, z);
	}
}
