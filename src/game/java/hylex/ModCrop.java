package hylex;

import net.lax1dude.eaglercraft.v1_8.EaglercraftRandom;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

public class ModCrop extends BlockCrops {

	private final String seedId;
	private final String produceId;
	private final int produceMin, produceMax, seedMin, seedMax;
	private final float growthChance;
	private Item seed;
	private Item produce;

	public ModCrop(String seedId, String produceId, int produceMin, int produceMax, int seedMin, int seedMax) {
		this(seedId, produceId, produceMin, produceMax, seedMin, seedMax, 0.0F);
	}

	public ModCrop(String seedId, String produceId, int produceMin, int produceMax, int seedMin, int seedMax,
			float growthChance) {
		super();
		this.seedId = seedId;
		this.produceId = produceId;
		this.produceMin = produceMin;
		this.produceMax = Math.max(produceMin, produceMax);
		this.seedMin = seedMin;
		this.seedMax = Math.max(seedMin, seedMax);
		this.growthChance = growthChance;
	}

	@Override
	public void updateTick(World worldIn, BlockPos pos, IBlockState state, EaglercraftRandom rand) {
		super.updateTick(worldIn, pos, state, rand);
		if (this.growthChance <= 0.0F || worldIn.isRemote) {
			return;
		}
		IBlockState now = worldIn.getBlockState(pos);
		if (now.getBlock() != this) {
			return;
		}
		int age = ((Integer) now.getValue(AGE)).intValue();
		if (age < 7 && worldIn.getLightFromNeighbors(pos.up()) >= 9 && rand.nextFloat() < this.growthChance) {
			worldIn.setBlockState(pos, now.withProperty(AGE, Integer.valueOf(age + 1)), 2);
		}
	}

	@Override
	protected Item getSeed() {
		if (this.seed == null) {
			this.seed = Item.getByNameOrId(this.seedId);
		}
		return this.seed;
	}

	@Override
	protected Item getCrop() {
		if (this.produce == null) {
			this.produce = Item.getByNameOrId(this.produceId);
		}
		return this.produce;
	}

	@Override
	public void dropBlockAsItemWithChance(World worldIn, BlockPos pos, IBlockState state, float chance, int fortune) {
		if (worldIn.isRemote) {
			return;
		}
		int age = ((Integer) state.getValue(AGE)).intValue();
		Item seedItem = this.getSeed();
		if (age >= 7) {
			Item cropItem = this.getCrop();
			if (cropItem != null) {
				int n = this.produceMin + worldIn.rand.nextInt(this.produceMax - this.produceMin + 1);
				for (int i = 0; i < n; ++i) {
					spawnAsEntity(worldIn, pos, new ItemStack(cropItem, 1, 0));
				}
			}
			if (seedItem != null) {
				int n = this.seedMin + worldIn.rand.nextInt(this.seedMax - this.seedMin + 1);
				for (int i = 0; i < n; ++i) {
					spawnAsEntity(worldIn, pos, new ItemStack(seedItem, 1, 0));
				}
			}
		} else if (seedItem != null) {
			spawnAsEntity(worldIn, pos, new ItemStack(seedItem, 1, 0));
		}
	}
}