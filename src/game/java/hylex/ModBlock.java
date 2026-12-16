package hylex;

import net.lax1dude.eaglercraft.v1_8.EaglercraftRandom;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.world.World;

public class ModBlock extends Block {

	private final boolean opaque;
	private final EnumWorldBlockLayer layer;
	private String dropId;
	private Item dropItem;
	private int dropMin = 1, dropMax = 1;
	private String guiId;

	public ModBlock(Material material, float hardness, float resistance, Block.SoundType sound, boolean opaque,
			EnumWorldBlockLayer layer, float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
		super(material);
		this.opaque = opaque;
		this.layer = layer;
		this.setHardness(hardness);
		this.setResistance(resistance);
		this.setStepSound(sound);
		this.fullBlock = opaque;
		this.setLightOpacity(opaque ? 255 : 0);
		this.setBlockBounds(minX, minY, minZ, maxX, maxY, maxZ);
	}

	public ModBlock drop(String id, int min, int max) {
		this.dropId = id;
		this.dropItem = null;
		this.dropMin = min;
		this.dropMax = Math.max(min, max);
		return this;
	}

	public ModBlock gui(String id) {
		this.guiId = id;
		return this;
	}

	@Override
	public boolean onBlockActivated(World worldIn, BlockPos pos, IBlockState state, EntityPlayer playerIn,
			EnumFacing side, float hitX, float hitY, float hitZ) {
		if (this.guiId == null) {
			return super.onBlockActivated(worldIn, pos, state, playerIn, side, hitX, hitY, hitZ);
		}
		if (!worldIn.isRemote) {
			ModGuis.open(playerIn, this.guiId, null);
		}
		return true;
	}

	@Override
	public Item getItemDropped(IBlockState state, EaglercraftRandom rand, int fortune) {
		if (this.dropId == null) {
			return super.getItemDropped(state, rand, fortune);
		}
		if (this.dropId.equals("none")) {
			return null;
		}
		if (this.dropItem == null) {
			this.dropItem = ModItems.lookup(this.dropId);
		}
		return this.dropItem;
	}

	@Override
	public int quantityDropped(EaglercraftRandom rand) {
		if (this.dropId == null) {
			return super.quantityDropped(rand);
		}
		return this.dropMin + rand.nextInt(this.dropMax - this.dropMin + 1);
	}

	@Override
	public boolean isOpaqueCube() {
		return this.opaque;
	}

	@Override
	public boolean isFullCube() {
		return this.opaque;
	}

	@Override
	public EnumWorldBlockLayer getBlockLayer() {
		return this.layer;
	}
}