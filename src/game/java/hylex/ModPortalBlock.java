package hylex;

import net.lax1dude.eaglercraft.v1_8.EaglercraftRandom;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBreakable;
import net.minecraft.block.BlockPortal;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public class ModPortalBlock extends BlockBreakable {

	public ModPortalBlock() {
		super(Material.portal, false);
		this.setDefaultState(this.blockState.getBaseState().withProperty(BlockPortal.AXIS, EnumFacing.Axis.X));
		this.setLightLevel(0.75F);
	}

	public AxisAlignedBB getCollisionBoundingBox(World world, BlockPos pos, IBlockState state) {
		return null;
	}

	public void setBlockBoundsBasedOnState(IBlockAccess world, BlockPos pos) {
		EnumFacing.Axis axis = (EnumFacing.Axis) world.getBlockState(pos).getValue(BlockPortal.AXIS);
		float x = axis == EnumFacing.Axis.X ? 0.5F : 0.125F;
		float z = axis == EnumFacing.Axis.Z ? 0.5F : 0.125F;
		this.setBlockBounds(0.5F - x, 0.0F, 0.5F - z, 0.5F + x, 1.0F, 0.5F + z);
	}

	public boolean isFullCube() {
		return false;
	}

	public void onNeighborBlockChange(World world, BlockPos pos, IBlockState state, Block neighbour) {
		ModDimension d = ModPortals.forPortalBlock(this);
		if (d != null && !ModPortals.intact(world, pos, d)) {
			world.setBlockState(pos, Blocks.air.getDefaultState());
		}
	}

	public boolean shouldSideBeRendered(IBlockAccess world, BlockPos pos, EnumFacing side) {
		EnumFacing.Axis axis = null;
		IBlockState state = world.getBlockState(pos);
		if (state.getBlock() == this) {
			axis = (EnumFacing.Axis) state.getValue(BlockPortal.AXIS);
			if (axis == null) {
				return false;
			}
			if (axis == EnumFacing.Axis.Z && side != EnumFacing.EAST && side != EnumFacing.WEST) {
				return false;
			}
			if (axis == EnumFacing.Axis.X && side != EnumFacing.SOUTH && side != EnumFacing.NORTH) {
				return false;
			}
		}
		boolean west = world.getBlockState(pos.west()).getBlock() == this && world.getBlockState(pos.west(2)).getBlock() != this;
		boolean east = world.getBlockState(pos.east()).getBlock() == this && world.getBlockState(pos.east(2)).getBlock() != this;
		boolean north = world.getBlockState(pos.north()).getBlock() == this && world.getBlockState(pos.north(2)).getBlock() != this;
		boolean south = world.getBlockState(pos.south()).getBlock() == this && world.getBlockState(pos.south(2)).getBlock() != this;
		boolean x = west || east || axis == EnumFacing.Axis.X;
		boolean z = north || south || axis == EnumFacing.Axis.Z;
		return x && (side == EnumFacing.WEST || side == EnumFacing.EAST)
				|| z && (side == EnumFacing.NORTH || side == EnumFacing.SOUTH);
	}

	public int quantityDropped(EaglercraftRandom random) {
		return 0;
	}

	public EnumWorldBlockLayer getBlockLayer() {
		return EnumWorldBlockLayer.TRANSLUCENT;
	}

	public void onEntityCollidedWithBlock(World world, BlockPos pos, IBlockState state, Entity entity) {
		ModDimension d = ModPortals.forPortalBlock(this);
		if (d != null) {
			ModPortals.collide(world, pos, entity, d);
		}
	}

	public void randomDisplayTick(World world, BlockPos pos, IBlockState state, EaglercraftRandom random) {
		if (random.nextInt(100) == 0) {
			world.playSound((double) pos.getX() + 0.5D, (double) pos.getY() + 0.5D, (double) pos.getZ() + 0.5D,
					"portal.portal", 0.5F, random.nextFloat() * 0.4F + 0.8F, false);
		}
		for (int i = 0; i < 4; ++i) {
			double x = (double) ((float) pos.getX() + random.nextFloat());
			double y = (double) ((float) pos.getY() + random.nextFloat());
			double z = (double) ((float) pos.getZ() + random.nextFloat());
			double vx = ((double) random.nextFloat() - 0.5D) * 0.5D;
			double vy = ((double) random.nextFloat() - 0.5D) * 0.5D;
			double vz = ((double) random.nextFloat() - 0.5D) * 0.5D;
			int s = random.nextInt(2) * 2 - 1;
			if (world.getBlockState(pos.west()).getBlock() != this && world.getBlockState(pos.east()).getBlock() != this) {
				x = (double) pos.getX() + 0.5D + 0.25D * (double) s;
				vx = (double) (random.nextFloat() * 2.0F * (float) s);
			} else {
				z = (double) pos.getZ() + 0.5D + 0.25D * (double) s;
				vz = (double) (random.nextFloat() * 2.0F * (float) s);
			}
			world.spawnParticle(EnumParticleTypes.PORTAL, x, y, z, vx, vy, vz, new int[0]);
		}
	}

	public Item getItem(World world, BlockPos pos) {
		return null;
	}

	public IBlockState getStateFromMeta(int meta) {
		return this.getDefaultState().withProperty(BlockPortal.AXIS, (meta & 3) == 2 ? EnumFacing.Axis.Z : EnumFacing.Axis.X);
	}

	public int getMetaFromState(IBlockState state) {
		return BlockPortal.getMetaForAxis((EnumFacing.Axis) state.getValue(BlockPortal.AXIS));
	}

	protected BlockState createBlockState() {
		return new BlockState(this, new IProperty[] { BlockPortal.AXIS });
	}
}
