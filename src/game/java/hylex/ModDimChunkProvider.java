package hylex;

import java.util.List;

import net.minecraft.block.BlockFalling;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.util.BlockPos;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.chunk.IChunkProvider;

public class ModDimChunkProvider implements IChunkProvider {

	private final IChunkProvider inner;
	private final World world;
	private final ModDimension def;
	private final boolean innerRunsOresAndStructures;

	public ModDimChunkProvider(IChunkProvider inner, World world, ModDimension def, boolean innerRunsOresAndStructures) {
		this.inner = inner;
		this.world = world;
		this.def = def;
		this.innerRunsOresAndStructures = innerRunsOresAndStructures;
	}

	public boolean chunkExists(int x, int z) {
		return this.inner.chunkExists(x, z);
	}

	private int mode = -1;
	private ModSkyTerrain islands;

	private boolean useIslands() {
		if (this.mode < 0) {
			try {
				this.islands = ModSkyTerrain.forDimension(this.def, this.world);
			} catch (Throwable t) {
				System.out.println("[Hylex] sky-island terrain could not start, using the normal generator: " + t);
				this.islands = null;
			}
			this.mode = this.islands != null ? 1 : 0;
		}
		return this.mode == 1;
	}

	public Chunk provideChunk(int x, int z) {
		if (this.useIslands()) {
			try {
				BiomeGenBase[] biomes = this.world.getWorldChunkManager().loadBlockGeneratorData(null, x * 16, z * 16,
						16, 16);
				ChunkPrimer primer = new ChunkPrimer();
				this.islands.generate(primer, x, z, biomes);
				Chunk chunk = new Chunk(this.world, primer, x, z);
				byte[] ids = chunk.getBiomeArray();
				for (int k = 0; k < ids.length; ++k) {
					ids[k] = (byte) biomes[k].biomeID;
				}
				chunk.generateSkylightMap();
				return chunk;
			} catch (Throwable t) {
				System.out.println("[Hylex] sky-island terrain failed for chunk " + x + "," + z
						+ ", falling back to the normal generator: " + t);
			}
		}
		Chunk chunk = this.inner.provideChunk(x, z);
		try {
			this.paintSkySurface(chunk, x, z);
		} catch (Throwable t) {
			System.out.println("[Hylex] sky surface pass failed for chunk " + x + "," + z + ": " + t);
		}
		return chunk;
	}

	private void paintSkySurface(Chunk chunk, int cx, int cz) {
		ExtendedBlockStorage[] storage = chunk.getBlockStorageArray();
		for (int lx = 0; lx < 16; ++lx) {
			for (int lz = 0; lz < 16; ++lz) {
				int wx = cx * 16 + lx, wz = cz * 16 + lz;
				BiomeGenBase b = this.world.getWorldChunkManager().getBiomeGenerator(new BlockPos(wx, 0, wz));
				if (!(b instanceof ModBiome) || ((ModBiome) b).terrainMode() != ModTerrain.SKY) {
					continue;
				}
				ModBiome biome = (ModBiome) b;
				IBlockState top = biome.surfaceTop(false);
				IBlockState filler = biome.surfaceFiller();
				int depth = 3 + (((wx * 734287 + wz * 912931) >>> 7) & 1);
				int left = -1;
				for (int y = 255; y > 0; --y) {
					ExtendedBlockStorage sec = storage[y >> 4];
					if (sec == null) {
						left = -1;
						y = (y >> 4) << 4;
						continue;
					}
					IBlockState s = sec.get(lx, y & 15, lz);
					Material m = s.getBlock().getMaterial();
					if (m == Material.air) {
						left = -1;
					} else if (m == Material.rock) {
						if (left == -1) {
							sec.set(lx, y & 15, lz, top);
							left = depth;
						} else if (left > 0) {
							sec.set(lx, y & 15, lz, filler);
							--left;
						}
					} else if (left == -1) {
						left = 0;
					}
				}
			}
		}
	}

	public Chunk provideChunk(BlockPos pos) {
		return this.provideChunk(pos.getX() >> 4, pos.getZ() >> 4);
	}

	public void populate(IChunkProvider provider, int x, int z) {
		this.inner.populate(provider, x, z);
		BlockFalling.fallInstantly = true;
		if (!this.innerRunsOresAndStructures) {
			BlockPos origin = new BlockPos(x * 16, 0, z * 16);
			BiomeGenBase biome = this.world.getBiomeGenForCoords(origin.add(16, 0, 16));
			if (biome instanceof ModBiome) {
				biome.decorate(this.world, this.world.rand, origin);
			}
			ModOres.populate(this.world, this.def.id, x, z);
			ModStructures.populate(this.world, this.def.id, x, z);
		}
		this.def.hooks.populateChunk(this.world, x, z);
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