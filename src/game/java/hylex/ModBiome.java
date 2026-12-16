package hylex;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.lax1dude.eaglercraft.v1_8.EaglercraftRandom;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeDecorator;
import net.minecraft.world.biome.BiomeEndDecorator;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.ChunkPrimer;

public class ModBiome extends BiomeGenBase {

	private static final boolean SKY_SURFACE_IN_SHAPE = false;
	private static final int SCATTER = 0, BUSH = 1, PILLAR = 2, ISLAND = 3, SEABED = 4, KELP = 5, TREE = 6, CLOUD = 7;

	private static class Feature {
		final int kind;
		final String blockName;
		final float count;
		final int min, max;
		Block block;
		boolean looked;
		String blockName2;
		Block block2;
		boolean looked2;

		Block block2() {
			if (!this.looked2) {
				this.looked2 = true;
				this.block2 = this.blockName2 == null ? null : lookup(this.blockName2);
			}
			return this.block2;
		}

		Feature(int kind, String blockName, float count, int min, int max) {
			this.kind = kind;
			this.blockName = blockName;
			this.count = count;
			this.min = min;
			this.max = Math.max(min, max);
		}

		Block block() {
			if (!this.looked) {
				this.looked = true;
				this.block = lookup(this.blockName);
			}
			return this.block;
		}
	}

	static Block lookup(String name) {
		Block b = GeneratedBlocks.byId(name);
		return b != null ? b : Block.getBlockFromName(name);
	}

	private static class Decorator extends BiomeDecorator {
		void counts(int trees, int flowers, int tallGrass) {
			this.treesPerChunk = trees <= 0 ? -999 : trees;
			this.flowersPerChunk = flowers;
			this.grassPerChunk = tallGrass;
		}
	}

	private final List<Feature> features = new ArrayList<Feature>();
	private int grassColor = -1;
	private int foliageColor = -1;
	private int fogTint = -1;
	private int skyTint = -1;
	private static boolean anyColors;

	private int dim;
	private boolean anyGround;
	private BiomeDecorator endDecorator;

	private int terrain = ModTerrain.NORMAL;
	private int skyHeight = 90, skyRange = 20, skyThickness = 28;
	private float skyDensity = 0.35F, skyScale = 0.012F;
	private boolean home = true;
	private boolean structures = true;

	private String topName, fillerName;
	private boolean surfaceLooked;

	public ModBiome(int id, String name) {
		super(ModBiomes.freeId(id));
		this.biomeName = name;
		this.color = 0x9AA596;
		this.field_150609_ah = this.color;
		this.decoration(0, 4, 10);
		this.temperature = 0.8F;
		this.rainfall = 0.4F;
	}

	@Override
	protected BiomeDecorator createBiomeDecorator() {
		return new Decorator();
	}

	public ModBiome tint(int grass, int foliage, int water) {
		if (grass >= 0) {
			this.grassColor = grass;
		}
		if (foliage >= 0) {
			this.foliageColor = foliage;
		}
		if (water >= 0) {
			this.waterColorMultiplier = water;
		}
		return this;
	}

	public ModBiome colors(int fog, int sky) {
		this.fogTint = fog;
		this.skyTint = sky;
		if (fog >= 0 || sky >= 0) {
			anyColors = true;
		}
		return this;
	}

	public int getFogTint() {
		return this.fogTint;
	}

	public int getSkyTint() {
		return this.skyTint;
	}

	public static boolean hasColors() {
		return anyColors;
	}

	public ModBiome tree(String log, String leaves, float perChunk, int minHeight, int maxHeight) {
		Feature f = new Feature(TREE, log, perChunk, minHeight, maxHeight);
		f.blockName2 = leaves;
		this.features.add(f);
		return this;
	}

	public ModBiome cloud(String block, float perChunk, int minY, int maxY) {
		this.features.add(new Feature(CLOUD, block, perChunk, minY, maxY));
		return this;
	}

	public ModBiome climate(float temperature, float rainfall) {
		this.temperature = temperature;
		this.rainfall = rainfall;
		return this;
	}

	public ModBiome heights(float root, float variation) {
		this.minHeight = root;
		this.maxHeight = variation;
		return this;
	}

	public ModBiome decoration(int trees, int flowers, int tallGrass) {
		((Decorator) this.theBiomeDecorator).counts(trees, flowers, tallGrass);
		return this;
	}

	public ModBiome dimension(int dim) {
		if (dim == 0) {
			return this;
		}
		this.dim = dim;
		this.anyGround = true;
		this.spawnableMonsterList.clear();
		this.spawnableCreatureList.clear();
		this.spawnableWaterCreatureList.clear();
		this.spawnableCaveCreatureList.clear();
		if (dim == 2) {
			this.endDecorator = new BiomeEndDecorator();
		}
		return this;
	}

	public ModBiome sky(int height, int range, float density, int thickness, float scale, boolean home) {
		this.terrain = ModTerrain.SKY;
		this.skyHeight = height;
		this.skyRange = range;
		this.skyDensity = density;
		this.skyThickness = Math.max(4, thickness);
		this.skyScale = scale;
		this.home = home;
		this.structures = false;
		return this;
	}

	private final Map<String, String> skyOptions = new LinkedHashMap<String, String>();

	public ModBiome skyOpt(String key, String value) {
		if (key != null && value != null) {
			this.skyOptions.put(ModSkyTerrain.norm(key), value);
		}
		return this;
	}

	Map<String, String> skyOptions() {
		return this.skyOptions;
	}

	public ModBiome structures(boolean allowed) {
		this.structures = allowed;
		return this;
	}

	public ModBiome surface(String top, String filler) {
		this.topName = top == null || top.isEmpty() ? null : top;
		this.fillerName = filler == null || filler.isEmpty() ? null : filler;
		return this;
	}

	public ModBiome scatter(String block, float perChunk) {
		this.features.add(new Feature(SCATTER, block, perChunk, 1, 1));
		return this;
	}

	public ModBiome bush(String block, float perChunk) {
		this.features.add(new Feature(BUSH, block, perChunk, 1, 1));
		return this;
	}

	public ModBiome pillar(String block, float perChunk, int minHeight, int maxHeight) {
		this.features.add(new Feature(PILLAR, block, perChunk, minHeight, maxHeight));
		return this;
	}

	public ModBiome island(String block, float perChunk, int minR, int maxR) {
		this.features.add(new Feature(ISLAND, block, perChunk, minR, maxR));
		return this;
	}

	public ModBiome seabed(String block, float perChunk) {
		this.features.add(new Feature(SEABED, block, perChunk, 1, 1));
		return this;
	}

	public ModBiome kelp(String block, float perChunk, int minHeight, int maxHeight) {
		this.features.add(new Feature(KELP, block, perChunk, minHeight, maxHeight));
		return this;
	}

	int terrainMode() {
		return this.terrain;
	}

	int skyHeight() {
		return this.skyHeight;
	}

	int skyRange() {
		return this.skyRange;
	}

	int skyThickness() {
		return this.skyThickness;
	}

	float skyDensity() {
		return this.skyDensity;
	}

	float skyScale() {
		return this.skyScale;
	}

	boolean hasHome() {
		return this.home;
	}

	boolean allowsVanillaStructures() {
		return this.structures;
	}

	@Override
	public int getGrassColorAtPos(BlockPos pos) {
		return this.grassColor >= 0 ? this.grassColor : super.getGrassColorAtPos(pos);
	}

	@Override
	public int getFoliageColorAtPos(BlockPos pos) {
		return this.foliageColor >= 0 ? this.foliageColor : super.getFoliageColorAtPos(pos);
	}

	private int surfaceTries;

	private void lookSurface() {
		if (this.surfaceLooked) {
			return;
		}
		Block t = this.topName == null ? null : lookup(this.topName);
		Block f = this.fillerName == null ? null : lookup(this.fillerName);
		if (t != null) {
			this.topBlock = t.getDefaultState();
		}
		if (f != null) {
			this.fillerBlock = f.getDefaultState();
		}
		boolean complete = (this.topName == null || t != null) && (this.fillerName == null || f != null);
		if (complete || ++this.surfaceTries >= 3) {
			this.surfaceLooked = true;
			System.out.println("[Hylex] biome '" + this.biomeName + "' surface: top " + this.topName + " -> "
					+ (t != null ? "found" : (this.topName == null ? "vanilla default" : "NOT FOUND, using vanilla grass")) + ", filler "
					+ this.fillerName + " -> "
					+ (f != null ? "found" : (this.fillerName == null ? "vanilla default" : "NOT FOUND, using vanilla dirt")));
		}
	}

	public IBlockState surfaceTop(boolean home) {
		this.lookSurface();
		return this.topBlock;
	}

	IBlockState topState() {
		this.lookSurface();
		return this.topBlock;
	}

	public IBlockState surfaceFiller() {
		this.lookSurface();
		return this.fillerBlock;
	}

	@Override
	public void genTerrainBlocks(World world, EaglercraftRandom rand, ChunkPrimer primer, int x, int z, double noise) {
		this.lookSurface();
		if (this.terrain != ModTerrain.SKY) {
			super.genTerrainBlocks(world, rand, primer, x, z, noise);
			return;
		}
		if (SKY_SURFACE_IN_SHAPE) {
			return;
		}
		int px = z & 15, pz = x & 15;
		int wx = (x & ~15) + px, wz = (z & ~15) + pz;
		boolean isHome = this.home && ModTerrain.inHome(wx, wz);
		IBlockState top = this.topBlock;
		int depth = Math.max(1, (int) (noise / 3.0D + 3.0D + rand.nextDouble() * 0.25D));
		int left = -1;
		for (int y = 255; y >= 0; --y) {
			IBlockState s = primer.getBlockState(px, y, pz);
			if (s.getBlock().getMaterial() == Material.air) {
				left = -1;
			} else if (s.getBlock().getMaterial() == Material.rock) {
				if (left == -1) {
					primer.setBlockState(px, y, pz, top);
					left = depth;
				} else if (left > 0) {
					primer.setBlockState(px, y, pz, this.fillerBlock);
					--left;
				}
			} else if (left == -1) {
				left = 0;
			}
		}
	}

	@Override
	public void decorate(World world, EaglercraftRandom rand, BlockPos chunkPos) {
		if (this.dim == 0) {
			super.decorate(world, rand, chunkPos);
		} else if (this.dim == 2) {
			this.endDecorator.decorate(world, rand, this, chunkPos);
		}
		for (int i = 0; i < this.features.size(); ++i) {
			Feature f = this.features.get(i);
			Block block = f.block();
			if (block == null) {
				continue;
			}
			int n = (int) f.count;
			if (rand.nextFloat() < f.count - (float) n) {
				++n;
			}
			for (int k = 0; k < n; ++k) {
				if (f.kind == ISLAND) {
					this.makeIsland(world, rand, chunkPos, block, f.min, f.max);
					continue;
				}
				if (f.kind == CLOUD) {
					this.makeCloud(world, rand, chunkPos, block, f.min, f.max);
					continue;
				}
				if (f.kind == TREE) {
					this.makeTree(world, rand, chunkPos, block, f.block2(), f.min, f.max);
					continue;
				}
				int x = chunkPos.getX() + 9 + rand.nextInt(14);
				int z = chunkPos.getZ() + 9 + rand.nextInt(14);
				if (f.kind == SEABED || f.kind == KELP) {
					this.makeSeabed(world, rand, x, z, block, f);
					continue;
				}
				BlockPos above = this.dim == 1 ? netherGround(world, x, z)
						: world.getTopSolidOrLiquidBlock(new BlockPos(x, 0, z));
				if (above == null || above.getY() < 1) {
					continue;
				}
				Block below = world.getBlockState(above.down()).getBlock();
				if (this.anyGround ? !below.getMaterial().isSolid()
					: (below != Blocks.grass && below != this.topBlock.getBlock())) {
					continue;
				}
				if (f.kind == SCATTER) {
					if (canReplace(world, above)) {
						world.setBlockState(above, block.getDefaultState(), 2);
					}
				} else if (f.kind == BUSH) {
					this.makeBush(world, rand, above, block);
				} else {
					this.makePillar(world, rand, above, block, f.min + rand.nextInt(f.max - f.min + 1));
				}
			}
		}
	}

	private static boolean canReplace(World world, BlockPos pos) {
		Material m = world.getBlockState(pos).getBlock().getMaterial();
		return m == Material.air || m == Material.plants || m == Material.vine;
	}

	private static boolean isWater(World world, BlockPos pos) {
		return world.getBlockState(pos).getBlock().getMaterial() == Material.water;
	}

	private static BlockPos netherGround(World world, int x, int z) {
		for (int y = 120; y > 32; --y) {
			BlockPos p = new BlockPos(x, y, z);
			if (world.isAirBlock(p) && world.getBlockState(p.down()).getBlock().getMaterial().isSolid()) {
				return p;
			}
		}
		return null;
	}

	private void makeSeabed(World world, EaglercraftRandom rand, int x, int z, Block block, Feature f) {
		BlockPos p = world.getTopSolidOrLiquidBlock(new BlockPos(x, 0, z));
		if (p.getY() < 2 || !isWater(world, p) || !world.getBlockState(p.down()).getBlock().getMaterial().isSolid()) {
			return;
		}
		if (f.kind == SEABED) {
			world.setBlockState(p, block.getDefaultState(), 2);
			return;
		}
		int h = f.min + rand.nextInt(f.max - f.min + 1);
		for (int y = 0; y < h; ++y) {
			BlockPos q = p.up(y);
			if (!isWater(world, q)) {
				break;
			}
			world.setBlockState(q, block.getDefaultState(), 2);
		}
	}

	private void makeBush(World world, EaglercraftRandom rand, BlockPos base, Block block) {
		set(world, base, block);
		set(world, base.north(), block);
		set(world, base.south(), block);
		set(world, base.east(), block);
		set(world, base.west(), block);
		set(world, base.up(), block);
		if (rand.nextBoolean()) {
			set(world, base.north().east(), block);
		}
		if (rand.nextBoolean()) {
			set(world, base.south().west(), block);
		}
	}

	private static void set(World world, BlockPos pos, Block block) {
		if (canReplace(world, pos)) {
			world.setBlockState(pos, block.getDefaultState(), 2);
		}
	}

	private void makePillar(World world, EaglercraftRandom rand, BlockPos base, Block block, int height) {
		for (int y = 0; y < height; ++y) {
			if (!canReplace(world, base.up(y))) {
				return;
			}
		}
		for (int y = 0; y < height; ++y) {
			world.setBlockState(base.up(y), block.getDefaultState(), 2);
		}
	}

	private void makeIsland(World world, EaglercraftRandom rand, BlockPos chunkPos, Block core, int minR, int maxR) {
		int r = Math.max(2, Math.min(7, minR + rand.nextInt(maxR - minR + 1)));
		int span = 16 - 2 * r;
		int cx = chunkPos.getX() + 8 + r + rand.nextInt(span);
		int cz = chunkPos.getZ() + 8 + r + rand.nextInt(span);
		int ground = world.getTopSolidOrLiquidBlock(new BlockPos(cx, 0, cz)).getY();
		int y0 = Math.min(200, Math.max(ground + 20, 95) + rand.nextInt(25));
		int depth = r + 2 + rand.nextInt(3);
		IBlockState grass = Blocks.grass.getDefaultState();
		IBlockState dirt = Blocks.dirt.getDefaultState();
		IBlockState rock = core.getDefaultState();
		for (int d = 0; d <= depth; ++d) {
			float rad = (float) r * (1.0F - (float) d / (float) (depth + 1)) + 0.5F;
			rad += (rand.nextFloat() - 0.5F) * 0.6F;
			IBlockState s = d == 0 ? grass : (d <= 2 ? dirt : rock);
			for (int dx = -r; dx <= r; ++dx) {
				for (int dz = -r; dz <= r; ++dz) {
					if ((float) (dx * dx + dz * dz) <= rad * rad) {
						world.setBlockState(new BlockPos(cx + dx, y0 - d, cz + dz), s, 2);
					}
				}
			}
		}
	}

	private void makeTree(World world, EaglercraftRandom rand, BlockPos chunkPos, Block log, Block leaves, int minH,
			int maxH) {
		if (leaves == null) {
			return;
		}
		int x = chunkPos.getX() + 10 + rand.nextInt(12);
		int z = chunkPos.getZ() + 10 + rand.nextInt(12);
		BlockPos base = world.getTopSolidOrLiquidBlock(new BlockPos(x, 0, z));
		if (base == null || base.getY() < 1 || base.getY() > 235) {
			return;
		}
		Material under = world.getBlockState(base.down()).getBlock().getMaterial();
		if (under != Material.grass && under != Material.ground) {
			return;
		}
		int h = minH + rand.nextInt(Math.max(1, maxH - minH + 1));
		for (int y = 0; y < h + 2; ++y) {
			if (!canReplace(world, base.up(y))) {
				return;
			}
		}
		IBlockState leafState = leaves.getDefaultState();
		for (int ly = h - 3; ly <= h; ++ly) {
			int r = ly >= h - 1 ? 1 : 2;
			for (int dx = -r; dx <= r; ++dx) {
				for (int dz = -r; dz <= r; ++dz) {
					if (r == 2 && Math.abs(dx) == 2 && Math.abs(dz) == 2) {
						continue;
					}
					BlockPos p = base.add(dx, ly, dz);
					if (canReplace(world, p)) {
						world.setBlockState(p, leafState, 2);
					}
				}
			}
		}
		for (int y = 0; y < h; ++y) {
			world.setBlockState(base.up(y), log.getDefaultState(), 2);
		}
	}

	private void makeCloud(World world, EaglercraftRandom rand, BlockPos chunkPos, Block block, int minY, int maxY) {
		int rx = 3 + rand.nextInt(3);
		int rz = 3 + rand.nextInt(3);
		int ry = 1 + rand.nextInt(2);
		int cx = chunkPos.getX() + 8 + rx + rand.nextInt(16 - 2 * rx);
		int cz = chunkPos.getZ() + 8 + rz + rand.nextInt(16 - 2 * rz);
		int cy = minY + rand.nextInt(Math.max(1, maxY - minY + 1));
		IBlockState state = block.getDefaultState();
		for (int dx = -rx; dx <= rx; ++dx) {
			for (int dy = -ry; dy <= ry; ++dy) {
				for (int dz = -rz; dz <= rz; ++dz) {
					double d = (double) (dx * dx) / (double) (rx * rx) + (double) (dy * dy) / (double) (ry * ry)
							+ (double) (dz * dz) / (double) (rz * rz);
					if (d <= 1.0D && rand.nextInt(8) != 0) {
						BlockPos p = new BlockPos(cx + dx, cy + dy, cz + dz);
						if (world.isAirBlock(p)) {
							world.setBlockState(p, state, 2);
						}
					}
				}
			}
		}
	}
}