package hylex;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.material.Material;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

public final class ModStructures {

	private static final List<ModStructure> DEFS = new ArrayList<ModStructure>();
	private static boolean loaded;
	private static final Map<Long, Integer> Y_CACHE = new LinkedHashMap<Long, Integer>();
	private static final int NONE = Integer.MIN_VALUE;

	private ModStructures() {
	}

	public static final class Instance {
		public final ModStructure structure;
		public final String key;
		public final int dim, minX, minZ, maxX, maxZ, rot;
		public int y0;
		final long hash;
		final int ax, az, oc, oz;

		Instance(ModStructure s, int dim, long hash, int oc, int oz, int ax, int az, int rot) {
			this.structure = s;
			this.dim = dim;
			this.hash = hash;
			this.oc = oc;
			this.oz = oz;
			this.ax = ax;
			this.az = az;
			this.rot = rot;
			this.minX = ax - s.sizeX(rot) / 2;
			this.minZ = az - s.sizeZ(rot) / 2;
			this.maxX = this.minX + s.sizeX(rot) - 1;
			this.maxZ = this.minZ + s.sizeZ(rot) - 1;
			this.key = s.id + "@" + oc + "," + oz;
		}

		public String getStructureId() {
			return this.structure.id;
		}

		public boolean contains(int x, int y, int z) {
			return x >= this.minX && x <= this.maxX && z >= this.minZ && z <= this.maxZ && y >= this.y0 - 1
					&& y <= this.y0 + this.structure.h + 1;
		}
	}

	public static void add(ModStructure s) {
		DEFS.add(s);
	}

	private static void ensure() {
		if (!loaded) {
			loaded = true;
			ModRules.ensure();
			GeneratedStructures.registerAll();
		}
	}

	public static boolean has(int dim) {
		ensure();
		for (int i = 0; i < DEFS.size(); ++i) {
			if (DEFS.get(i).dim == dim) {
				return true;
			}
		}
		return false;
	}

	private static long mix(long z) {
		z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
		z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
		return z ^ (z >>> 31);
	}

	private static Instance anchor(ModStructure s, int dim, long seed, int oc, int oz) {
		long h = mix(seed ^ mix((long) s.salt + (long) oc * 341873128712L + (long) oz * 132897987541L));
		float roll = (float) ((h >>> 11) & 0xFFFFFFL) / 16777216.0F;
		if (roll >= s.chance) {
			return null;
		}
		int ax = oc * 16 + 8 + (int) ((h >>> 40) & 15L);
		int az = oz * 16 + 8 + (int) ((h >>> 44) & 15L);
		int rot = s.rotate ? (int) ((h >>> 48) & 3L) : 0;
		return new Instance(s, dim, h, oc, oz, ax, az, rot);
	}

	private static boolean usable(World world, Instance in) {
		if (!ModBiomes.matches(world.getBiomeGenForCoords(new BlockPos(in.ax, 0, in.az)), in.structure.biomes)) {
			return false;
		}
		if (isRemoved(world, in.key)) {
			return false;
		}
		int y0 = baseY(world, in);
		in.y0 = y0;
		return y0 != NONE;
	}

	public static void populate(World world, int dim, int cx, int cz) {
		ensure();
		if (DEFS.isEmpty()) {
			return;
		}
		long seed = world.getSeed();
		int wx0 = cx * 16 + 8, wz0 = cz * 16 + 8, wx1 = wx0 + 15, wz1 = wz0 + 15;
		for (int d = 0; d < DEFS.size(); ++d) {
			ModStructure s = DEFS.get(d);
			if (s.dim != dim || s.chance <= 0.0F) {
				continue;
			}
			int reach = Math.max(s.w, s.l) / 32 + 2;
			for (int oc = cx - reach; oc <= cx + reach; ++oc) {
				for (int oz = cz - reach; oz <= cz + reach; ++oz) {
					Instance in = anchor(s, dim, seed, oc, oz);
					if (in == null || in.maxX < wx0 || in.minX > wx1 || in.maxZ < wz0 || in.minZ > wz1) {
						continue;
					}
					if (usable(world, in)) {
						s.paste(world, in.rot, in.minX, in.y0, in.minZ, wx0, wz0, wx1, wz1);
					}
				}
			}
		}
	}


	public static Instance instanceAt(World world, int dim, int x, int y, int z) {
		ensure();
		long seed = world.getSeed();
		for (int d = 0; d < DEFS.size(); ++d) {
			ModStructure s = DEFS.get(d);
			if (s.dim != dim || s.chance <= 0.0F) {
				continue;
			}
			int reach = Math.max(s.w, s.l) / 32 + 2;
			int cx = x >> 4, cz = z >> 4;
			for (int oc = cx - reach; oc <= cx + reach; ++oc) {
				for (int oz = cz - reach; oz <= cz + reach; ++oz) {
					Instance in = anchor(s, dim, seed, oc, oz);
					if (in == null || x < in.minX || x > in.maxX || z < in.minZ || z > in.maxZ) {
						continue;
					}
					if (usable(world, in) && in.contains(x, y, z)) {
						return in;
					}
				}
			}
		}
		return null;
	}

	public static List<Instance> instancesNear(World world, int dim, double x, double z, int radius, String id) {
		ensure();
		List<Instance> out = new ArrayList<Instance>();
		long seed = world.getSeed();
		for (int d = 0; d < DEFS.size(); ++d) {
			ModStructure s = DEFS.get(d);
			if (s.dim != dim || s.chance <= 0.0F || (id != null && !s.id.equals(id))) {
				continue;
			}
			int reach = Math.max(s.w, s.l) / 32 + 2 + radius / 16 + 1;
			int cx = (int) Math.floor(x) >> 4, cz = (int) Math.floor(z) >> 4;
			for (int oc = cx - reach; oc <= cx + reach; ++oc) {
				for (int oz = cz - reach; oz <= cz + reach; ++oz) {
					Instance in = anchor(s, dim, seed, oc, oz);
					if (in == null) {
						continue;
					}
					double dx = x < in.minX ? in.minX - x : (x > in.maxX ? x - in.maxX : 0.0D);
					double dz = z < in.minZ ? in.minZ - z : (z > in.maxZ ? z - in.maxZ : 0.0D);
					if (dx * dx + dz * dz <= (double) radius * radius && usable(world, in)) {
						out.add(in);
					}
				}
			}
		}
		return out;
	}

	public static boolean isRemoved(World world, String key) {
		return ModWorldData.get(world).isRemoved(key);
	}


	public static void remove(World world, Instance in, String reason) {
		ModWorldData.get(world).markRemoved(in.key);
		in.structure.erase(world, in.rot, in.minX, in.y0, in.minZ);
		ModEvents.structureRemoved(in, reason);
	}


	private static int baseY(World world, Instance in) {
		Long key = Long.valueOf(mix((long) in.structure.salt ^ ((long) in.oc << 32) ^ (long) in.oz ^ ((long) in.dim << 60)));
		Integer cached = Y_CACHE.get(key);
		if (cached != null) {
			return cached.intValue();
		}
		int y = compute(world, in);
		if (Y_CACHE.size() > 512) {
			Y_CACHE.clear();
		}
		Y_CACHE.put(key, Integer.valueOf(y));
		return y;
	}

	private static int compute(World world, Instance in) {
		ModStructure s = in.structure;
		int sea = world.func_181545_F();
		if (s.placement == ModStructure.SKY) {
			return s.minY + (int) ((in.hash >>> 52) % (long) (s.maxY - s.minY + 1)) + s.offsetY;
		}
		if (s.placement == ModStructure.WATER) {
			return sea + s.offsetY;
		}
		int[] xs = { in.minX - 1, (in.minX + in.maxX) / 2, in.maxX + 1 };
		int[] zs = { in.minZ - 1, (in.minZ + in.maxZ) / 2, in.maxZ + 1 };
		int lowest = Integer.MAX_VALUE;
		for (int i = 0; i < 3; ++i) {
			for (int j = 0; j < 3; ++j) {
				if (i == 1 && j == 1) {
					continue;
				}
				int g = in.dim == 0 || ModDimensions.isSurface(in.dim) ? groundTop(world, xs[i], zs[j]) // Hylex: surface dimensions
						: floorTop(world, xs[i], zs[j]);
				if (g >= 0 && g < lowest) {
					lowest = g;
				}
			}
		}
		if (lowest == Integer.MAX_VALUE) {
			return NONE;
		}
		if (in.dim == 0) {
			boolean flooded = world.getBlockState(new BlockPos(in.ax, sea - 1, in.az)).getBlock()
					.getMaterial() == Material.water;
			if (s.placement == ModStructure.SEAFLOOR ? !flooded : lowest < sea - 1 && flooded) {
				return NONE;
			}
		}
		return lowest + 1 + s.offsetY;
	}

	private static boolean isGround(Material m) {
		return m == Material.ground || m == Material.grass || m == Material.rock || m == Material.sand
				|| m == Material.clay || m == Material.ice || m == Material.packedIce || m == Material.craftedSnow;
	}

	private static int groundTop(World world, int x, int z) {
		int top = world.getHeight(new BlockPos(x, 0, z)).getY();
		for (int y = Math.min(255, top); y > 0; --y) {
			if (isGround(world.getBlockState(new BlockPos(x, y, z)).getBlock().getMaterial())) {
				return y;
			}
		}
		return -1;
	}

	private static int floorTop(World world, int x, int z) {
		for (int y = 100; y > 8; --y) {
			BlockPos p = new BlockPos(x, y, z);
			if (world.isAirBlock(p) && world.getBlockState(p.down()).getBlock().getMaterial().isSolid()) {
				return y - 1;
			}
		}
		return -1;
	}
}
