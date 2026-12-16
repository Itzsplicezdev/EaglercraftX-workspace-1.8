package hylex;

import net.lax1dude.eaglercraft.v1_8.EaglercraftRandom;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.IChunkProvider;

public class ModDimensionHooks {

	public void onRegister(ModDimension dimension) {
	}


	public IChunkProvider createChunkGenerator(World world) {
		return null;
	}

	public BiomeGenBase biomeAt(World world, int x, int z, BiomeGenBase layout) {
		return layout;
	}

	public void populateChunk(World world, int chunkX, int chunkZ) {
	}

	public void onWorldTick(WorldServer world) {
	}

	public IBlockState platformBlock(World world) {
		return Blocks.stone.getDefaultState();
	}

	public BlockPos spawnPoint(World world) {
		return null;
	}

	public boolean canCoordinateBeSpawn(World world, int x, int z, boolean vanillaAnswer) {
		return vanillaAnswer;
	}


	public boolean allowTravel(Entity entity, int from, int to) {
		return true;
	}

	public void onPlayerEnter(EntityPlayerMP player, int fromDimension) {
	}

	public void onPlayerLeave(EntityPlayerMP player, int toDimension) {
	}

	public void onEntityEnter(Entity entity, int fromDimension) {
	}

	public BlockPos arrivalPoint(Entity entity, WorldServer destination, int fromDimension) {
		return null;
	}

	public void onPortalLit(World world, BlockPos origin, EntityPlayer lighter) {
	}

	public void onPortalBuilt(WorldServer world, BlockPos origin) {
	}


	public float celestialAngle(long worldTime, float partialTicks, float vanilla) {
		return vanilla;
	}

	public void skyColor(World world, Entity viewer, float partialTicks, float[] rgb) {
	}

	public void fogColor(World world, Entity viewer, float partialTicks, float[] rgb) {
	}

	public float[] sunriseColors(float celestialAngle, float partialTicks, float[] vanilla) {
		return vanilla;
	}

	public float cloudHeight(float configured) {
		return configured;
	}

	public void lightTable(float[] table) {
	}

	public boolean showFog(int x, int z, boolean configured) {
		return configured;
	}

	public double voidFogYFactor(double configured) {
		return configured;
	}

	protected static EaglercraftRandom random(World world) {
		return world.rand;
	}
}
