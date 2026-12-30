package hylex;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

public final class ModMoveEvents {

	private ModMoveEvents() {
	}

	public static class Jump extends ModEvent {
		public final EntityPlayer player;

		public Jump(EntityPlayer player) {
			this.player = player;
		}

		@Override
		public boolean cancellable() {
			return true;
		}
	}

	public static class Consume extends ModEvent {
		public final EntityPlayer player;
		public final ItemStack stack;

		public Consume(EntityPlayer player, ItemStack stack) {
			this.player = player;
			this.stack = stack;
		}

		@Override
		public boolean cancellable() {
			return true;
		}
	}

	public static class Climb extends ModEvent {
		public final EntityLivingBase entity;
		public boolean climbing;

		public Climb(EntityLivingBase entity, boolean climbing) {
			this.entity = entity;
			this.climbing = climbing;
		}
	}

	public static class Breathe extends ModEvent {
		public final EntityLivingBase entity;
		public boolean canBreathe;

		public Breathe(EntityLivingBase entity, boolean canBreathe) {
			this.entity = entity;
			this.canBreathe = canBreathe;
		}
	}

	public static class DigSpeed extends ModEvent {
		public final EntityPlayer player;
		public final Block block;
		public float speed;

		public DigSpeed(EntityPlayer player, Block block, float speed) {
			this.player = player;
			this.block = block;
			this.speed = speed;
		}
	}

	public static class SwimSpeed extends ModEvent {
		public final EntityLivingBase entity;
		public float speed;

		public SwimSpeed(EntityLivingBase entity, float speed) {
			this.entity = entity;
			this.speed = speed;
		}
	}

	public static boolean jump(EntityPlayer player) {
		return !ModBus.has(Jump.class) || !ModBus.post(new Jump(player)).isCancelled();
	}

	public static boolean consume(EntityPlayer player, ItemStack stack) {
		return !ModBus.has(Consume.class) || !ModBus.post(new Consume(player, stack)).isCancelled();
	}

	public static boolean climb(EntityLivingBase entity, boolean climbing) {
		return ModBus.has(Climb.class) ? ModBus.post(new Climb(entity, climbing)).climbing : climbing;
	}

	public static boolean breathe(EntityLivingBase entity, boolean canBreathe) {
		return ModBus.has(Breathe.class) ? ModBus.post(new Breathe(entity, canBreathe)).canBreathe : canBreathe;
	}

	public static float digSpeed(EntityPlayer player, Block block, float speed) {
		return ModBus.has(DigSpeed.class) ? ModBus.post(new DigSpeed(player, block, speed)).speed : speed;
	}

	public static float swimSpeed(EntityLivingBase entity, float speed) {
		return ModBus.has(SwimSpeed.class) ? ModBus.post(new SwimSpeed(entity, speed)).speed : speed;
	}
}
