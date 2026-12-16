package hylex;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.biome.WorldChunkManagerHell;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.ChunkProviderGenerate;

public final class ModDimensions {

	private static final List<ModDimension> LIST = new ArrayList<ModDimension>();
	private static final Map<Integer, ModDimension> BY_ID = new HashMap<Integer, ModDimension>();
	private static final Map<String, ModDimension> BY_NAME = new HashMap<String, ModDimension>();
	private static boolean loaded;

	private ModDimensions() {
	}


	public static void register(ModDimension d) {
		if (d.id < 3 || d.id > 127) {
			System.out.println("[Hylex] dimension '" + d.name + "' id " + d.id + " is not in 3..127, ignored");
			return;
		}
		if (BY_ID.containsKey(Integer.valueOf(d.id)) || BY_NAME.containsKey(d.name)) {
			System.out.println("[Hylex] dimension '" + d.name + "' (id " + d.id + ") clashes with another one, ignored");
			return;
		}
		LIST.add(d);
		Collections.sort(LIST, new Comparator<ModDimension>() {
			public int compare(ModDimension a, ModDimension b) {
				return a.id - b.id;
			}
		});
		BY_ID.put(Integer.valueOf(d.id), d);
		BY_NAME.put(d.name, d);
		ModOres.registerDimension(d.name, d.id); // ore.X.dimension=<name> use this since now it is able to target it so yeah
		d.hooks.onRegister(d);
	}

	private static void ensure() {
		if (!loaded) {
			loaded = true;
			GeneratedDimensions.registerAll();
		}
	}

	public static ModDimension get(int id) {
		ensure();
		return BY_ID.get(Integer.valueOf(id));
	}

	public static ModDimension get(String name) {
		ensure();
		return BY_NAME.get(name);
	}

	public static boolean isCustom(int id) {
		return get(id) != null;
	}

	public static boolean isSurface(int id) {
		ModDimension d = get(id);
		return d != null && d.surface;
	}

	public static WorldProvider createProvider(int id) {
		ModDimension d = get(id);
		return d == null ? null : new ModWorldProvider(d);
	}


	public static int serverCount() {
		ensure();
		return LIST.size();
	}

	public static int idAt(int index) {
		return LIST.get(index).id;
	}

	public static int serverIndex(int dimension) {
		ensure();
		for (int i = 0; i < LIST.size(); ++i) {
			if (LIST.get(i).id == dimension) {
				return 3 + i;
			}
		}
		return -1;
	}

	public static void tick(WorldServer world) {
		ModDimension d = get(world.provider.getDimensionId());
		if (d != null) {
			d.hooks.onWorldTick(world);
		}
	}


	public static BiomeGenBase biome(String name) {
		BiomeGenBase[] all = BiomeGenBase.getBiomeGenArray();
		String key = ModBiomes.norm(name);
		for (int i = 0; i < all.length; ++i) {
			BiomeGenBase b = all[i];
			if (b != null && (key.equals(ModBiomes.norm(b.biomeName)) || key.equals(String.valueOf(b.biomeID)))) {
				return b;
			}
		}
		return null;
	}

	public static WorldChunkManager createChunkManager(ModDimension d, World world) {
		List<BiomeGenBase> found = new ArrayList<BiomeGenBase>();
		List<Float> w = new ArrayList<Float>();
		for (int i = 0; i < d.biomes.length; ++i) {
			BiomeGenBase b = biome(d.biomes[i]);
			if (b == null) {
				System.out.println("[Hylex] dimension '" + d.name + "': unknown biome '" + d.biomes[i] + "', ignored");
			} else {
				found.add(b);
				w.add(Float.valueOf(i < d.weights.length ? d.weights[i] : 1.0F));
			}
		}
		if (found.isEmpty()) {
			return new WorldChunkManagerHell(BiomeGenBase.plains, 0.5F);
		}
		BiomeGenBase[] arr = found.toArray(new BiomeGenBase[0]);
		if (arr.length == 1) {
			return new WorldChunkManagerHell(arr[0], 0.5F);
		}
		float[] weights = new float[arr.length];
		for (int i = 0; i < arr.length; ++i) {
			weights[i] = w.get(i).floatValue();
		}
		return new ModBiomeLayout(d, world, arr, weights);
	}

	public static IChunkProvider createChunkGenerator(ModDimension d, World world) {
		IChunkProvider custom = d.hooks.createChunkGenerator(world);
		IChunkProvider inner;
		boolean self = false;
		if (custom != null) {
			inner = custom;
		} else if ("void".equals(d.generator)) {
			inner = new ModVoidChunkProvider(world);
		} else {
			inner = new ChunkProviderGenerate(world, world.getSeed(), d.mapFeatures,
					world.getWorldInfo().getGeneratorOptions());
			self = true; 
		}
		return new ModDimChunkProvider(inner, world, d, self);
	}


	private static double scaleOf(int dim) {
		ModDimension d = get(dim);
		if (d != null) {
			return d.coordScale;
		}
		return dim == -1 ? 8.0D : 1.0D;
	}

	public static boolean transfer(Entity entity, int fromDim, int toDim, WorldServer from, WorldServer to) {
		ModDimension a = get(fromDim);
		ModDimension b = get(toDim);
		if (a == null && b == null) {
			return false;
		}
		ModDimension portalDef = b != null ? b : a;
		float yaw = entity.rotationYaw;
		double ratio = scaleOf(fromDim) / scaleOf(toDim);
		double x = MathHelper.clamp_double(entity.posX * ratio, to.getWorldBorder().minX() + 16.0D,
				to.getWorldBorder().maxX() - 16.0D);
		double z = MathHelper.clamp_double(entity.posZ * ratio, to.getWorldBorder().minZ() + 16.0D,
				to.getWorldBorder().maxZ() - 16.0D);
		entity.setLocationAndAngles(x, entity.posY, z, entity.rotationYaw, entity.rotationPitch);
		if (entity.isEntityAlive()) {
			from.updateEntityWithOptionalForce(entity, false);
		}
		x = (double) MathHelper.clamp_int((int) x, -29999872, 29999872);
		z = (double) MathHelper.clamp_int((int) z, -29999872, 29999872);
		if (entity.isEntityAlive()) {
			entity.setLocationAndAngles(x, entity.posY, z, entity.rotationYaw, entity.rotationPitch);
			ModPortals.arrive(entity, fromDim, toDim, to, portalDef, yaw);
			to.spawnEntityInWorld(entity);
			to.updateEntityWithOptionalForce(entity, false);
		}
		entity.setWorld(to);
		if (entity instanceof EntityPlayerMP) {
			if (a != null) {
				a.hooks.onPlayerLeave((EntityPlayerMP) entity, toDim);
			}
			if (b != null) {
				b.hooks.onPlayerEnter((EntityPlayerMP) entity, fromDim);
			}
		} else if (b != null) {
			b.hooks.onEntityEnter(entity, fromDim);
		}
		return true;
	}


	public static float[] rgb(int c) {
		return new float[] { (float) (c >> 16 & 255) / 255.0F, (float) (c >> 8 & 255) / 255.0F, (float) (c & 255) / 255.0F };
	}

	private static float daylight(World world, float partialTicks) {
		float f = MathHelper.cos(world.getCelestialAngle(partialTicks) * 3.1415927F * 2.0F) * 2.0F + 0.5F;
		return MathHelper.clamp_float(f, 0.0F, 1.0F);
	}

	private static ModDimension defOf(World world) {
		return world.provider instanceof ModWorldProvider ? ((ModWorldProvider) world.provider).def() : null;
	}

	private static final float[] TINT = new float[4];
	private static World tintWorld;
	private static int tintX = Integer.MIN_VALUE, tintZ, tintKind;

	private static float[] biomeTint(World world, int x, int z, int kind) {
		int qx = x >> 2, qz = z >> 2;
		if (world == tintWorld && qx == tintX && qz == tintZ && kind == tintKind) {
			return TINT;
		}
		tintWorld = world;
		tintX = qx;
		tintZ = qz;
		tintKind = kind;
		float r = 0.0F, g = 0.0F, bl = 0.0F;
		int n = 0, total = 0;
		for (int dx = -2; dx <= 2; ++dx) {
			for (int dz = -2; dz <= 2; ++dz) {
				++total;
				BiomeGenBase biome = world.getBiomeGenForCoords(new BlockPos(x + dx * 6, 0, z + dz * 6));
				if (biome instanceof ModBiome) {
					int c = kind == 0 ? ((ModBiome) biome).getFogTint() : ((ModBiome) biome).getSkyTint();
					if (c >= 0) {
						float[] f = rgb(c);
						r += f[0];
						g += f[1];
						bl += f[2];
						++n;
					}
				}
			}
		}
		if (n == 0) {
			TINT[3] = 0.0F;
		} else {
			TINT[0] = r / (float) n;
			TINT[1] = g / (float) n;
			TINT[2] = bl / (float) n;
			TINT[3] = (float) n / (float) total;
		}
		return TINT;
	}

	private static Vec3 colour(World world, Entity viewer, float pt, Vec3 vanilla, boolean sky) {
		ModDimension d = defOf(world);
		boolean biomes = ModBiome.hasColors();
		if (d == null && !biomes) {
			return vanilla;
		}
		float[] c = { (float) vanilla.xCoord, (float) vanilla.yCoord, (float) vanilla.zCoord };
		float day = daylight(world, pt);
		float lit = sky ? day : day * 0.94F + 0.06F;
		if (d != null && sky && d.skyColor >= 0) {
			float[] o = rgb(d.skyColor);
			float rain = 1.0F - world.getRainStrength(pt) * 0.5F;
			c[0] = o[0] * lit * rain;
			c[1] = o[1] * lit * rain;
			c[2] = o[2] * lit * rain;
		}
		if (biomes && viewer != null) {
			float[] t = biomeTint(world, MathHelper.floor_double(viewer.posX), MathHelper.floor_double(viewer.posZ),
					sky ? 1 : 0);
			if (t[3] > 0.0F) {
				float rain = 1.0F - world.getRainStrength(pt) * 0.5F;
				for (int i = 0; i < 3; ++i) {
					c[i] = c[i] * (1.0F - t[3]) + t[i] * lit * rain * t[3];
				}
			}
		}
		if (d != null) {
			if (sky) {
				d.hooks.skyColor(world, viewer, pt, c);
			} else {
				d.hooks.fogColor(world, viewer, pt, c);
			}
		}
		return new Vec3((double) c[0], (double) c[1], (double) c[2]);
	}

	public static Vec3 skyColor(World world, Entity viewer, float partialTicks, Vec3 vanilla) {
		return colour(world, viewer, partialTicks, vanilla, true);
	}

	public static Vec3 fogColor(World world, Entity viewer, float partialTicks, Vec3 vanilla) {
		return colour(world, viewer, partialTicks, vanilla, false);
	}
}
