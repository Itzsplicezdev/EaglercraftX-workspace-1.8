package hylex;

import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.border.WorldBorder;
import net.minecraft.world.chunk.IChunkProvider;

public class ModWorldProvider extends WorldProvider {

	private final ModDimension def;

	public ModWorldProvider(ModDimension def) {
		this.def = def;
	}

	public ModDimension def() {
		return this.def;
	}

	@Override
	protected void registerWorldChunkManager() {
		this.dimensionId = this.def.id;
		this.hasNoSky = this.def.noSky;
		this.isHellWorld = this.def.waterVaporizes;
		this.worldChunkMgr = ModDimensions.createChunkManager(this.def, this.worldObj);
	}

	@Override
	protected void generateLightBrightnessTable() {
		float f = this.def.ambientLight;
		for (int i = 0; i <= 15; ++i) {
			float f1 = 1.0F - (float) i / 15.0F;
			this.lightBrightnessTable[i] = (1.0F - f1) / (f1 * 3.0F + 1.0F) * (1.0F - f) + f;
		}
		this.def.hooks.lightTable(this.lightBrightnessTable);
	}

	@Override
	public IChunkProvider createChunkGenerator() {
		return ModDimensions.createChunkGenerator(this.def, this.worldObj);
	}

	@Override
	public float calculateCelestialAngle(long worldTime, float partialTicks) {
		float vanilla = this.def.timeAngle >= 0.0F ? this.def.timeAngle
				: super.calculateCelestialAngle(worldTime, partialTicks);
		return this.def.hooks.celestialAngle(worldTime, partialTicks, vanilla);
	}

	@Override
	public float[] calcSunriseSunsetColors(float celestialAngle, float partialTicks) {
		float[] vanilla = this.def.sunriseColors ? super.calcSunriseSunsetColors(celestialAngle, partialTicks) : null;
		return this.def.hooks.sunriseColors(celestialAngle, partialTicks, vanilla);
	}

	@Override
	public Vec3 getFogColor(float celestialAngle, float partialTicks) {
		if (this.def.fogColor < 0) {
			return super.getFogColor(celestialAngle, partialTicks);
		}
		float f = MathHelper.cos(celestialAngle * 3.1415927F * 2.0F) * 2.0F + 0.5F;
		f = MathHelper.clamp_float(f, 0.0F, 1.0F);
		float[] c = ModDimensions.rgb(this.def.fogColor);
		return new Vec3((double) (c[0] * (f * 0.94F + 0.06F)), (double) (c[1] * (f * 0.94F + 0.06F)),
				(double) (c[2] * (f * 0.91F + 0.09F)));
	}

	@Override
	public boolean isSkyColored() {
		return this.def.skyColored;
	}

	@Override
	public boolean canRespawnHere() {
		return this.def.canRespawn;
	}

	@Override
	public boolean isSurfaceWorld() {
		return this.def.surface;
	}

	@Override
	public float getCloudHeight() {
		return this.def.hooks.cloudHeight(this.def.cloudHeight);
	}

	@Override
	public boolean canCoordinateBeSpawn(int x, int z) {
		boolean vanilla = this.def.noSky ? false : super.canCoordinateBeSpawn(x, z);
		return this.def.hooks.canCoordinateBeSpawn(this.worldObj, x, z, vanilla);
	}

	@Override
	public BlockPos getSpawnCoordinate() {
		return this.def.hooks.spawnPoint(this.worldObj);
	}

	@Override
	public double getVoidFogYFactor() {
		return this.def.hooks.voidFogYFactor(this.def.voidFog);
	}

	@Override
	public boolean doesXZShowFog(int x, int z) {
		return this.def.hooks.showFog(x, z, this.def.showFog);
	}

	@Override
	public String getDimensionName() {
		return this.def.displayName;
	}

	@Override
	public String getInternalNameSuffix() {
		return "_" + this.def.name;
	}

	@Override
	public WorldBorder getWorldBorder() {
		final double scale = this.def.coordScale;
		if (scale == 1.0D) {
			return super.getWorldBorder();
		}
		return new WorldBorder() {
			public double getCenterX() {
				return super.getCenterX() / scale;
			}

			public double getCenterZ() {
				return super.getCenterZ() / scale;
			}
		};
	}
}
