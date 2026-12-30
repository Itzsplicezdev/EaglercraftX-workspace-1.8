package hylex;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

public final class ModEntityHooks {

	private ModEntityHooks() {
	}

	public static void removed(World world, Entity entity) {
		if (!world.isRemote && ModBus.has(ModEntityEvents.Removed.class)) {
			ModBus.post(new ModEntityEvents.Removed(world, entity));
		}
	}

	public static float heal(EntityLivingBase entity, float amount) {
		if (entity.worldObj.isRemote || !ModBus.has(ModEntityEvents.Heal.class)) {
			return amount;
		}
		ModEntityEvents.Heal e = ModBus.post(new ModEntityEvents.Heal(entity, amount));
		return e.isCancelled() ? 0.0F : e.amount;
	}

	public static float[] fall(EntityLivingBase entity, float distance, float multiplier) {
		if (entity.worldObj.isRemote || !ModBus.has(ModEntityEvents.Fall.class)) {
			return new float[] { distance, multiplier };
		}
		ModEntityEvents.Fall e = ModBus.post(new ModEntityEvents.Fall(entity, distance, multiplier));
		return e.isCancelled() ? null : new float[] { e.distance, e.multiplier };
	}

	public static EntityLivingBase target(EntityLiving entity, EntityLivingBase target) {
		if (entity.worldObj.isRemote || target == null || target == entity.getAttackTarget()
				|| !ModBus.has(ModEntityEvents.Target.class)) {
			return target;
		}
		ModEntityEvents.Target e = ModBus.post(new ModEntityEvents.Target(entity, target));
		return e.isCancelled() ? entity.getAttackTarget() : e.target;
	}

	public static boolean allowDamageDeath(EntityLivingBase entity, DamageSource source) {
		boolean allowed = ModBusHooks.allowDeath(entity, source);
		if (allowed) {
			entity.hylexDeathPosted = true;
		}
		return allowed;
	}

	public static boolean allowDeathUpdate(EntityLivingBase entity) {
		return entity.worldObj.isRemote || entity.hylexDeathPosted || allowDamageDeath(entity, DamageSource.generic);
	}
}
