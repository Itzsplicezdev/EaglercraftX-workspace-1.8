package hylex;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import net.lax1dude.eaglercraft.v1_8.EaglercraftRandom;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDynamicLiquid;
import net.minecraft.block.BlockStaticLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderItem;
import net.lax1dude.eaglercraft.v1_8.minecraft.EaglerTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBucket;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public final class ModFluids {

	public static final class Fluid {
		public final String id;
		public String name;
		public int tickRate = 5, spread = 1, light = 0, fogColor = 0x3355AA, burn = 0;
		public boolean infinite;
		public float drag = 0.8F, damage = 0.0F, fogDensity = 0.1F;
		public BlockDynamicLiquid flowing;
		public BlockStaticLiquid still;
		public Item bucket;
		final ModFluidMaterial material;

		public Fluid(String id, String name) {
			this.id = id;
			this.name = name;
			this.material = new ModFluidMaterial(this);
		}
	}

	private static final List<Fluid> FLUIDS = new ArrayList<Fluid>();

	private ModFluids() {
	}

	private static final class Flowing extends BlockDynamicLiquid {
		private final Fluid fluid;

		Flowing(Fluid f) {
			super(f.material);
			this.fluid = f;
			this.setHardness(100.0F);
			this.setLightOpacity(3);
			this.setLightLevel(f.light / 15.0F);
		}

		@Override
		public int tickRate(World world) {
			return this.fluid.tickRate;
		}

		@Override
		public EnumWorldBlockLayer getBlockLayer() {
			return EnumWorldBlockLayer.TRANSLUCENT;
		}

		@Override
		public int colorMultiplier(IBlockAccess access, BlockPos pos, int tint) {
			return 16777215;
		}

		@Override
		public void randomDisplayTick(World world, BlockPos pos, IBlockState state, EaglercraftRandom rand) {
		}

		@Override
		public void onEntityCollidedWithBlock(World world, BlockPos pos, IBlockState state, Entity entity) {
			touch(this.fluid, world, entity);
		}
	}

	private static final class Still extends BlockStaticLiquid {
		private final Fluid fluid;

		Still(Fluid f) {
			super(f.material);
			this.fluid = f;
			this.setHardness(100.0F);
			this.setLightOpacity(3);
			this.setLightLevel(f.light / 15.0F);
		}

		@Override
		public int tickRate(World world) {
			return this.fluid.tickRate;
		}

		@Override
		public EnumWorldBlockLayer getBlockLayer() {
			return EnumWorldBlockLayer.TRANSLUCENT;
		}

		@Override
		public int colorMultiplier(IBlockAccess access, BlockPos pos, int tint) {
			return 16777215;
		}

		@Override
		public void randomDisplayTick(World world, BlockPos pos, IBlockState state, EaglercraftRandom rand) {
		}

		@Override
		public void onEntityCollidedWithBlock(World world, BlockPos pos, IBlockState state, Entity entity) {
			touch(this.fluid, world, entity);
		}
	}

	private static void touch(Fluid f, World world, Entity entity) {
		entity.fallDistance = 0.0F;
		if (!world.isRemote && entity instanceof EntityLivingBase) {
			if (f.damage > 0.0F) {
				entity.attackEntityFrom(DamageSource.generic, f.damage);
			}
			if (f.burn > 0) {
				entity.setFire(f.burn);
			}
		}
	}

	public static void registerBlocks(Fluid f, int stillId, int flowingId) {
		f.flowing = new Flowing(f);
		f.still = new Still(f);
		f.flowing.setUnlocalizedName("hylex_" + f.id);
		f.still.setUnlocalizedName("hylex_" + f.id);
		Block.registerModBlock(flowingId, "flowing_" + f.id, f.flowing);
		Block.registerModBlock(stillId, f.id, f.still);
		FLUIDS.add(f);
	}

	public static void registerBuckets(int[] ids) {
		for (int i = 0; i < FLUIDS.size() && i < ids.length; ++i) {
			Fluid f = FLUIDS.get(i);
			Item bucket = new ItemBucket(f.flowing);
			bucket.setUnlocalizedName("hylex_" + f.id + "_bucket");
			bucket.setContainerItem(Items.bucket);
			bucket.setCreativeTab(CreativeTabs.tabMisc);
			ModNames.item(bucket, f.name + " Bucket");
			Item.registerModItem(ids[i], f.id + "_bucket", bucket);
			f.bucket = bucket;
		}
	}

	public static void registerModels(RenderItem renderItem) {
		for (Fluid f : FLUIDS) {
			renderItem.getItemModelMesher().register(f.bucket, 0,
					new ModelResourceLocation(f.id + "_bucket", "inventory"));
		}
	}

	public static void addTextures(Set<ResourceLocation> textures) {
		for (Fluid f : FLUIDS) {
			textures.add(new ResourceLocation("blocks/" + f.id + "_still"));
			textures.add(new ResourceLocation("blocks/" + f.id + "_flow"));
		}
	}

	public static EaglerTextureAtlasSprite[] sprites(Material material, EaglerTextureAtlasSprite[] vanilla) {
		if (!(material instanceof ModFluidMaterial)) {
			return vanilla;
		}
		String id = ((ModFluidMaterial) material).fluid.id;
		TextureMap map = Minecraft.getMinecraft().getTextureMapBlocks();
		return new EaglerTextureAtlasSprite[] {
				(EaglerTextureAtlasSprite) map.getAtlasSprite("minecraft:blocks/" + id + "_still"),
				(EaglerTextureAtlasSprite) map.getAtlasSprite("minecraft:blocks/" + id + "_flow") };
	}

	public static boolean infinite(Material material) {
		return material instanceof ModFluidMaterial && ((ModFluidMaterial) material).fluid.infinite;
	}

	public static boolean clashes(Material own, Material other) {
		return (own instanceof ModFluidMaterial || other instanceof ModFluidMaterial) && other.isLiquid();
	}

	public static Item bucketFor(Material material) {
		return material instanceof ModFluidMaterial ? ((ModFluidMaterial) material).fluid.bucket : null;
	}

	private static Fluid at(Entity entity) {
		if (entity instanceof EntityPlayer && ((EntityPlayer) entity).capabilities.isFlying) {
			return null;
		}
		Material m = entity.worldObj
				.getBlockState(new BlockPos(entity.posX, entity.getEntityBoundingBox().minY + 0.4D, entity.posZ))
				.getBlock().getMaterial();
		return m instanceof ModFluidMaterial ? ((ModFluidMaterial) m).fluid : null;
	}

	public static boolean in(Entity entity) {
		return at(entity) != null;
	}

	public static boolean move(EntityLivingBase e, float strafe, float forward) {
		Fluid f = at(e);
		if (f == null) {
			return false;
		}
		double startY = e.posY;
		e.fallDistance = 0.0F;
		e.moveFlying(strafe, forward, 0.02F);
		e.moveEntity(e.motionX, e.motionY, e.motionZ);
		e.motionX *= f.drag;
		e.motionY *= 0.8D;
		e.motionZ *= f.drag;
		e.motionY -= 0.02D;
		if (e.isCollidedHorizontally
				&& e.isOffsetPositionInLiquid(e.motionX, e.motionY + 0.6D - e.posY + startY, e.motionZ)) {
			e.motionY = 0.3D;
		}
		return true;
	}
}
