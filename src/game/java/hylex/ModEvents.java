package hylex;

import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;


public final class ModEvents {

	private ModEvents() {
	}

	public static abstract class Listener {
		public boolean canEnterBiome(EntityPlayerMP p, BiomeGenBase biome) {
			return true;
		}

		public boolean canEnterStructure(EntityPlayerMP p, ModStructures.Instance s) {
			return true;
		}

		public void onEnterBiome(EntityPlayerMP p, BiomeGenBase biome) {
		}

		public void onLeaveBiome(EntityPlayerMP p, BiomeGenBase biome) {
		}

		public void onEnterStructure(EntityPlayerMP p, ModStructures.Instance s) {
		}

		public void onLeaveStructure(EntityPlayerMP p, ModStructures.Instance s) {
		}

		public void onChangeDimension(EntityPlayerMP p, int from, int to) {
		}

		public void onPlayerDeath(EntityPlayerMP p, DamageSource cause) {
		}

		public void onKill(EntityPlayerMP p, EntityLivingBase victim) {
		}

		public void onEquip(EntityPlayerMP p, ItemStack stack, int slot) {
		}

		public void onItemUse(EntityPlayerMP p, ItemStack stack) {
		}

		public void onStructureRemoved(ModStructures.Instance s, String reason) {
		}
	}

	private static final List<Listener> LISTENERS = new ArrayList<Listener>();

	public static void register(Listener l) {
		if (!LISTENERS.contains(l)) {
			LISTENERS.add(l);
		}
	}

	public static void unregister(Listener l) {
		LISTENERS.remove(l);
	}

	private static final class State {
		int ticks, dim = Integer.MIN_VALUE;
		BiomeGenBase biome;
		ModStructures.Instance inst;
		boolean haveAllowed, equipInit;
		double ax, ay, az;
		long lastMsg = -1000L, lastUse = -1L;
		Item lastUseItem;
		final Item[] eqItem = new Item[5];
		final int[] eqMeta = new int[5];
	}

	private static final Map<EntityPlayerMP, State> STATES = new HashMap<EntityPlayerMP, State>();

	private static State state(EntityPlayerMP p) {
		State s = STATES.get(p);
		if (s == null) {
			for (Iterator<EntityPlayerMP> it = STATES.keySet().iterator(); it.hasNext();) {
				if (it.next().isDead) { 
					it.remove();
				}
			}
			s = new State();
			STATES.put(p, s);
		}
		return s;
	}

	public static ModStructures.Instance currentStructure(EntityPlayerMP p) {
		State s = STATES.get(p);
		return s == null ? null : s.inst;
	}

	public static BiomeGenBase currentBiome(EntityPlayerMP p) {
		State s = STATES.get(p);
		return s == null ? null : s.biome;
	}


	public static void tick(EntityPlayerMP p) {
		if (p.worldObj.isRemote || p.isDead || p.getHealth() <= 0.0F) {
			return;
		}
		State s = state(p);
		if (++s.ticks % 4 != 0) {
			return;
		}
		ModRules.ensure();
		World w = p.worldObj;
		int dim = p.dimension;
		if (s.dim != dim) { 
			s.dim = dim;
			s.biome = null;
			s.inst = null;
			s.haveAllowed = false;
		}
		boolean first = s.biome == null;
		int bx = MathHelper.floor_double(p.posX), by = MathHelper.floor_double(p.posY), bz = MathHelper.floor_double(p.posZ);
		BiomeGenBase biome = w.getBiomeGenForCoords(new BlockPos(bx, 0, bz));
		ModStructures.Instance inst = ModStructures.instanceAt(w, dim, bx, by, bz);
		boolean newInst = inst != null && (s.inst == null || !s.inst.key.equals(inst.key));
		boolean newBiome = biome != s.biome;

		String deny = null;
		if (newInst) {
			deny = gateStructure(p, inst);
		}
		if (deny == null && newBiome && !first) {
			deny = gateBiome(p, biome);
		}
		if (deny != null) {
			bounce(p, s, newInst ? inst : null, deny);
			return;
		}

		if (!first) {
			if (s.inst != null && (inst == null || !s.inst.key.equals(inst.key))
					&& !ModStructures.isRemoved(w, s.inst.key)) {
				leaveStructure(p, s.inst);
			}
			if (newInst) {
				enterStructure(p, inst);
			}
			if (newBiome) {
				leaveBiome(p, s.biome);
				enterBiome(p, biome);
			}
		}
		s.biome = biome;
		s.inst = inst;
		s.ax = p.posX;
		s.ay = p.posY;
		s.az = p.posZ;
		s.haveAllowed = true;
		checkEquip(p, s);
	}

	private static String gateStructure(EntityPlayerMP p, ModStructures.Instance inst) {
		List<ModRules.Rule> rules = ModRules.forStructure(inst.getStructureId());
		for (int i = 0; i < rules.size(); ++i) {
			if (!rules.get(i).passes(p)) {
				return rules.get(i).denyMessage();
			}
		}
		for (int i = 0; i < LISTENERS.size(); ++i) {
			try {
				if (!LISTENERS.get(i).canEnterStructure(p, inst)) {
					return "";
				}
			} catch (Throwable t) {
				t.printStackTrace();
			}
		}
		return null;
	}

	private static String gateBiome(EntityPlayerMP p, BiomeGenBase biome) {
		List<ModRules.Rule> rules = ModRules.forBiome(biome);
		for (int i = 0; i < rules.size(); ++i) {
			if (!rules.get(i).passes(p)) {
				return rules.get(i).denyMessage();
			}
		}
		for (int i = 0; i < LISTENERS.size(); ++i) {
			try {
				if (!LISTENERS.get(i).canEnterBiome(p, biome)) {
					return "";
				}
			} catch (Throwable t) {
				t.printStackTrace();
			}
		}
		return null;
	}

	private static void bounce(EntityPlayerMP p, State s, ModStructures.Instance inst, String msg) {
		double x, y, z;
		if (s.haveAllowed) {
			x = s.ax;
			y = s.ay;
			z = s.az;
		} else if (inst != null) {
			double[] d = { p.posX - inst.minX, inst.maxX + 1 - p.posX, p.posZ - inst.minZ, inst.maxZ + 1 - p.posZ };
			int k = 0;
			for (int i = 1; i < 4; ++i) {
				if (d[i] < d[k]) {
					k = i;
				}
			}
			x = k == 0 ? inst.minX - 2.5D : (k == 1 ? inst.maxX + 3.5D : p.posX);
			z = k == 2 ? inst.minZ - 2.5D : (k == 3 ? inst.maxZ + 3.5D : p.posZ);
			y = p.worldObj.getTopSolidOrLiquidBlock(new BlockPos(x, 0.0D, z)).getY();
			if (y < 1.0D) {
				y = p.posY;
			}
		} else {
			return;
		}
		p.playerNetServerHandler.setPlayerLocation(x, y, z, p.rotationYaw, p.rotationPitch);
		p.fallDistance = 0.0F;
		p.motionX = 0.0D;
		p.motionY = 0.0D;
		p.motionZ = 0.0D;
		long now = p.worldObj.getTotalWorldTime();
		if (!msg.isEmpty() && now - s.lastMsg > 40L) {
			s.lastMsg = now;
			ModRules.tell(p, msg);
		}
	}

	private static void enterStructure(EntityPlayerMP p, ModStructures.Instance in) {
		for (int i = 0; i < LISTENERS.size(); ++i) {
			try {
				LISTENERS.get(i).onEnterStructure(p, in);
			} catch (Throwable t) {
				t.printStackTrace();
			}
		}
		areaActions(p, ModRules.forStructure(in.getStructureId()), in.key, true);
	}

	private static void leaveStructure(EntityPlayerMP p, ModStructures.Instance in) {
		for (int i = 0; i < LISTENERS.size(); ++i) {
			try {
				LISTENERS.get(i).onLeaveStructure(p, in);
			} catch (Throwable t) {
				t.printStackTrace();
			}
		}
		areaActions(p, ModRules.forStructure(in.getStructureId()), in.key, false);
	}

	private static void enterBiome(EntityPlayerMP p, BiomeGenBase b) {
		for (int i = 0; i < LISTENERS.size(); ++i) {
			try {
				LISTENERS.get(i).onEnterBiome(p, b);
			} catch (Throwable t) {
				t.printStackTrace();
			}
		}
		areaActions(p, ModRules.forBiome(b), "biome:" + b.biomeName, true);
	}

	private static void leaveBiome(EntityPlayerMP p, BiomeGenBase b) {
		for (int i = 0; i < LISTENERS.size(); ++i) {
			try {
				LISTENERS.get(i).onLeaveBiome(p, b);
			} catch (Throwable t) {
				t.printStackTrace();
			}
		}
		areaActions(p, ModRules.forBiome(b), "biome:" + b.biomeName, false);
	}

	private static void areaActions(EntityPlayerMP p, List<ModRules.Rule> rules, String areaKey, boolean enter) {
		for (int i = 0; i < rules.size(); ++i) {
			ModRules.Rule r = rules.get(i);
			ModRules.Action[] acts = enter ? r.enter : r.leave;
			if (acts == null) {
				continue;
			}
			if (r.once && !ModWorldData.get(p.worldObj).claim(p.getUniqueID().toString(),
					(enter ? "E:" : "L:") + r.id + ":" + areaKey)) {
				continue;
			}
			ModRules.run(p, acts);
		}
	}

	private static void checkEquip(EntityPlayerMP p, State s) {
		ItemStack[] cur = new ItemStack[5];
		System.arraycopy(p.inventory.armorInventory, 0, cur, 0, 4);
		cur[4] = p.inventory.getCurrentItem();
		for (int i = 0; i < 5; ++i) {
			Item it = cur[i] == null ? null : cur[i].getItem();
			int meta = cur[i] == null ? 0 : cur[i].getMetadata();
			if (it != s.eqItem[i] || meta != s.eqMeta[i]) {
				s.eqItem[i] = it;
				s.eqMeta[i] = meta;
				if (s.equipInit && it != null) {
					equipped(p, cur[i], i);
				}
			}
		}
		s.equipInit = true;
	}

	// ------------------------------------------------------------------ things that happen (called from the hooks)

	private static void equipped(EntityPlayerMP p, ItemStack st, int slot) {
		for (int i = 0; i < LISTENERS.size(); ++i) {
			try {
				LISTENERS.get(i).onEquip(p, st, slot);
			} catch (Throwable t) {
				t.printStackTrace();
			}
		}
		ModRules.trigger(p, currentStructure(p), "equip", st, null);
	}

	public static void playerDied(EntityPlayerMP p, DamageSource cause) {
		ModRules.ensure();
		for (int i = 0; i < LISTENERS.size(); ++i) {
			try {
				LISTENERS.get(i).onPlayerDeath(p, cause);
			} catch (Throwable t) {
				t.printStackTrace();
			}
		}
		ModRules.trigger(p, currentStructure(p), "death", null, null);
	}

	public static void entityKilled(EntityPlayerMP p, EntityLivingBase victim) {
		ModRules.ensure();
		for (int i = 0; i < LISTENERS.size(); ++i) {
			try {
				LISTENERS.get(i).onKill(p, victim);
			} catch (Throwable t) {
				t.printStackTrace();
			}
		}
		ModRules.trigger(p, currentStructure(p), "kill", null, victim);
	}

	public static void dimensionChange(EntityPlayerMP p, int from, int to) {
		ModRules.ensure();
		for (int i = 0; i < LISTENERS.size(); ++i) {
			try {
				LISTENERS.get(i).onChangeDimension(p, from, to);
			} catch (Throwable t) {
				t.printStackTrace();
			}
		}
	}

	public static void itemUsed(EntityPlayer player, ItemStack stack) {
		if (!(player instanceof EntityPlayerMP) || stack == null || player.worldObj.isRemote) {
			return;
		}
		EntityPlayerMP p = (EntityPlayerMP) player;
		State s = state(p);
		long now = p.worldObj.getTotalWorldTime();
		if (s.lastUse == now && s.lastUseItem == stack.getItem()) {
			return;
		}
		s.lastUse = now;
		s.lastUseItem = stack.getItem();
		ModRules.ensure();
		for (int i = 0; i < LISTENERS.size(); ++i) {
			try {
				LISTENERS.get(i).onItemUse(p, stack);
			} catch (Throwable t) {
				t.printStackTrace();
			}
		}
		ModRules.trigger(p, s.inst, "use", stack, null);
	}

	static void structureRemoved(ModStructures.Instance in, String reason) {
		for (int i = 0; i < LISTENERS.size(); ++i) {
			try {
				LISTENERS.get(i).onStructureRemoved(in, reason);
			} catch (Throwable t) {
				t.printStackTrace();
			}
		}
	}
}