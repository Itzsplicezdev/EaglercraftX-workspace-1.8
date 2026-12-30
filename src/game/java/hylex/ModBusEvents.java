package hylex;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

public final class ModBusEvents {

	private ModBusEvents() {
	}

	public static class BlockBreak extends ModEvent {
		public final World world;
		public final EntityPlayer player;
		public final BlockPos pos;
		public final IBlockState state;

		public BlockBreak(World world, EntityPlayer player, BlockPos pos, IBlockState state) {
			this.world = world;
			this.player = player;
			this.pos = pos;
			this.state = state;
		}

		@Override
		public boolean cancellable() {
			return true;
		}
	}

	public static class BlockPlace extends ModEvent {
		public final World world;
		public final EntityPlayer player;
		public final BlockPos pos;
		public final ItemStack stack;

		public BlockPlace(World world, EntityPlayer player, BlockPos pos, ItemStack stack) {
			this.world = world;
			this.player = player;
			this.pos = pos;
			this.stack = stack;
		}

		@Override
		public boolean cancellable() {
			return true;
		}
	}

	public static class BlockInteract extends ModEvent {
		public final World world;
		public final EntityPlayer player;
		public final BlockPos pos;
		public final EnumFacing side;
		public final ItemStack stack;

		public BlockInteract(World world, EntityPlayer player, BlockPos pos, EnumFacing side, ItemStack stack) {
			this.world = world;
			this.player = player;
			this.pos = pos;
			this.side = side;
			this.stack = stack;
		}

		@Override
		public boolean cancellable() {
			return true;
		}
	}

	public static class ItemUse extends ModEvent {
		public final World world;
		public final EntityPlayer player;
		public final ItemStack stack;

		public ItemUse(World world, EntityPlayer player, ItemStack stack) {
			this.world = world;
			this.player = player;
			this.stack = stack;
		}

		@Override
		public boolean cancellable() {
			return true;
		}
	}

	public static class EntitySpawn extends ModEvent {
		public final World world;
		public final Entity entity;

		public EntitySpawn(World world, Entity entity) {
			this.world = world;
			this.entity = entity;
		}

		@Override
		public boolean cancellable() {
			return true;
		}
	}

	public static class EntityJoin extends ModEvent {
		public final World world;
		public final Entity entity;

		public EntityJoin(World world, Entity entity) {
			this.world = world;
			this.entity = entity;
		}
	}

	public static class EntityHurt extends ModEvent {
		public final EntityLivingBase entity;
		public final DamageSource source;
		public float amount;

		public EntityHurt(EntityLivingBase entity, DamageSource source, float amount) {
			this.entity = entity;
			this.source = source;
			this.amount = amount;
		}

		@Override
		public boolean cancellable() {
			return true;
		}
	}

	public static class EntityDeath extends ModEvent {
		public final EntityLivingBase entity;
		public final DamageSource source;

		public EntityDeath(EntityLivingBase entity, DamageSource source) {
			this.entity = entity;
			this.source = source;
		}

		@Override
		public boolean cancellable() {
			return true;
		}
	}

	public static class AttackEntity extends ModEvent {
		public final EntityPlayer player;
		public final Entity target;

		public AttackEntity(EntityPlayer player, Entity target) {
			this.player = player;
			this.target = target;
		}

		@Override
		public boolean cancellable() {
			return true;
		}
	}

	public static class EntityInteract extends ModEvent {
		public final EntityPlayer player;
		public final Entity target;

		public EntityInteract(EntityPlayer player, Entity target) {
			this.player = player;
			this.target = target;
		}

		@Override
		public boolean cancellable() {
			return true;
		}
	}
}
