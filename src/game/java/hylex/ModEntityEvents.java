package hylex;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

public final class ModEntityEvents {

	private ModEntityEvents() {
	}

	public static class Removed extends ModEvent {
		public final World world;
		public final Entity entity;

		public Removed(World world, Entity entity) {
			this.world = world;
			this.entity = entity;
		}
	}

	public static class Heal extends ModEvent {
		public final EntityLivingBase entity;
		public float amount;

		public Heal(EntityLivingBase entity, float amount) {
			this.entity = entity;
			this.amount = amount;
		}

		@Override
		public boolean cancellable() {
			return true;
		}
	}

	public static class Fall extends ModEvent {
		public final EntityLivingBase entity;
		public float distance;
		public float multiplier;

		public Fall(EntityLivingBase entity, float distance, float multiplier) {
			this.entity = entity;
			this.distance = distance;
			this.multiplier = multiplier;
		}

		@Override
		public boolean cancellable() {
			return true;
		}
	}

	public static class Target extends ModEvent {
		public final EntityLiving entity;
		public EntityLivingBase target;

		public Target(EntityLiving entity, EntityLivingBase target) {
			this.entity = entity;
			this.target = target;
		}

		@Override
		public boolean cancellable() {
			return true;
		}
	}
}
