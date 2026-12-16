package hylex;

import net.minecraft.block.Block;
import net.minecraft.block.BlockBush;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.world.World;


public class ModPlant extends BlockBush {

	public ModPlant(Block.SoundType sound, float hardness, float minX, float minY, float minZ, float maxX, float maxY,
			float maxZ) {
		super(Material.plants);
		this.setHardness(hardness);
		this.setStepSound(sound);
		this.setTickRandomly(false);
		this.setBlockBounds(minX, minY, minZ, maxX, maxY, maxZ);
	}

	@Override
	public EnumWorldBlockLayer getBlockLayer() {
		return EnumWorldBlockLayer.CUTOUT;
	}

	@Override
	public boolean isReplaceable(World worldIn, BlockPos pos) {
		return true;
	}

	@Override
	public void dropBlockAsItemWithChance(World worldIn, BlockPos pos, IBlockState state, float chance, int fortune) {
	
	}
}
