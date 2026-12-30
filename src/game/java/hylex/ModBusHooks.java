package hylex;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.S23PacketBlockChange;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

public final class ModBusHooks {

	private ModBusHooks() {
	}

	private static void resync(EntityPlayer player) {
		if (player instanceof EntityPlayerMP) {
			((EntityPlayerMP) player).sendContainerToPlayer(player.inventoryContainer);
		}
	}

	public static boolean allowBreak(World world, EntityPlayer player, BlockPos pos, IBlockState state) {
		if (world.isRemote || !ModBus.has(ModBusEvents.BlockBreak.class)
				|| !ModBus.post(new ModBusEvents.BlockBreak(world, player, pos, state)).isCancelled()) {
			return true;
		}
		if (player instanceof EntityPlayerMP) {
			EntityPlayerMP p = (EntityPlayerMP) player;
			p.playerNetServerHandler.sendPacket(new S23PacketBlockChange(world, pos));
			TileEntity te = world.getTileEntity(pos);
			if (te != null && te.getDescriptionPacket() != null) {
				p.playerNetServerHandler.sendPacket(te.getDescriptionPacket());
			}
		}
		return false;
	}

	public static boolean allowInteract(World world, EntityPlayer player, ItemStack stack, BlockPos pos, EnumFacing side) {
		if (world.isRemote || !ModBus.has(ModBusEvents.BlockInteract.class)
				|| !ModBus.post(new ModBusEvents.BlockInteract(world, player, pos, side, stack)).isCancelled()) {
			return true;
		}
		resync(player);
		return false;
	}

	public static boolean allowPlace(World world, EntityPlayer player, ItemStack stack, BlockPos clicked, EnumFacing side) {
		if (world.isRemote || stack == null || !(stack.getItem() instanceof ItemBlock)
				|| !ModBus.has(ModBusEvents.BlockPlace.class)
				|| !((ItemBlock) stack.getItem()).canPlaceBlockOnSide(world, clicked, side, player, stack)) {
			return true;
		}
		BlockPos pos = world.getBlockState(clicked).getBlock().isReplaceable(world, clicked) ? clicked
				: clicked.offset(side);
		if (!ModBus.post(new ModBusEvents.BlockPlace(world, player, pos, stack)).isCancelled()) {
			return true;
		}
		resync(player);
		return false;
	}

	public static boolean allowUse(World world, EntityPlayer player, ItemStack stack) {
		if (world.isRemote || !ModBus.has(ModBusEvents.ItemUse.class)
				|| !ModBus.post(new ModBusEvents.ItemUse(world, player, stack)).isCancelled()) {
			return true;
		}
		resync(player);
		return false;
	}

	public static boolean allowSpawn(World world, Entity entity) {
		return world.isRemote || entity instanceof EntityPlayer || !ModBus.has(ModBusEvents.EntitySpawn.class)
				|| !ModBus.post(new ModBusEvents.EntitySpawn(world, entity)).isCancelled();
	}

	public static void joined(World world, Entity entity) {
		if (!world.isRemote && ModBus.has(ModBusEvents.EntityJoin.class)) {
			ModBus.post(new ModBusEvents.EntityJoin(world, entity));
		}
	}

	public static float hurt(EntityLivingBase entity, DamageSource source, float amount) {
		if (entity.worldObj.isRemote || !ModBus.has(ModBusEvents.EntityHurt.class)) {
			return amount;
		}
		ModBusEvents.EntityHurt e = ModBus.post(new ModBusEvents.EntityHurt(entity, source, amount));
		return e.isCancelled() ? -1.0F : Math.max(0.0F, e.amount);
	}

	public static boolean allowDeath(EntityLivingBase entity, DamageSource source) {
		if (entity.worldObj.isRemote || !ModBus.has(ModBusEvents.EntityDeath.class)
				|| !ModBus.post(new ModBusEvents.EntityDeath(entity, source)).isCancelled()) {
			return true;
		}
		if (entity.getHealth() <= 0.0F) {
			entity.setHealth(1.0F);
		}
		return false;
	}

	public static boolean allowAttack(EntityPlayer player, Entity target) {
		return player.worldObj.isRemote || !ModBus.has(ModBusEvents.AttackEntity.class)
				|| !ModBus.post(new ModBusEvents.AttackEntity(player, target)).isCancelled();
	}

	public static boolean allowEntityInteract(EntityPlayer player, Entity target) {
		return player.worldObj.isRemote || !ModBus.has(ModBusEvents.EntityInteract.class)
				|| !ModBus.post(new ModBusEvents.EntityInteract(player, target)).isCancelled();
	}
}
