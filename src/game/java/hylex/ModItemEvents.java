package hylex;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

public final class ModItemEvents {

	public static class Pickup extends ModEvent {
		public final EntityPlayer player;
		public final EntityItem entity;
		public final ItemStack stack;

		public Pickup(EntityPlayer player, EntityItem entity) {
			this.player = player;
			this.entity = entity;
			this.stack = entity.getEntityItem();
		}

		@Override
		public boolean cancellable() {
			return true;
		}
	}

	public static class Toss extends ModEvent {
		public final EntityPlayer player;
		public final ItemStack stack;

		public Toss(EntityPlayer player, ItemStack stack) {
			this.player = player;
			this.stack = stack;
		}

		@Override
		public boolean cancellable() {
			return true;
		}
	}

	private ModItemEvents() {
	}

	public static boolean allowPickup(EntityPlayer player, EntityItem entity) {
		return !ModBus.has(Pickup.class) || !ModBus.post(new Pickup(player, entity)).isCancelled();
	}

	public static boolean allowToss(EntityPlayer player, ItemStack stack, boolean dropAround) {
		if (dropAround || !(player instanceof EntityPlayerMP) || !player.isEntityAlive() || !ModBus.has(Toss.class)
				|| !ModBus.post(new Toss(player, stack)).isCancelled()) {
			return true;
		}
		final EntityPlayerMP p = (EntityPlayerMP) player;
		boolean returned = p.capabilities.isCreativeMode;
		if (!returned) {
			p.inventory.addItemStackToInventory(stack);
			returned = stack.stackSize <= 0;
		}
		ModScheduler.later(1, () -> {
			p.sendContainerToPlayer(p.openContainer);
			p.updateHeldItem();
		});
		return !returned;
	}
}
