package hylex;

import java.util.HashMap;
import java.util.Map;

import com.google.common.collect.Multimap;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

public final class ModMaterials {

	private ModMaterials() {
	}

	public static final class Tool {
		public final int durability, harvestLevel, enchantability;
		public final float efficiency, damage;
		public final String repair;
		public final boolean ironTier;

		Tool(int durability, float efficiency, int harvestLevel, float damage, int enchantability, String repair,
				boolean ironTier) {
			this.durability = durability;
			this.efficiency = efficiency;
			this.harvestLevel = harvestLevel;
			this.damage = damage;
			this.enchantability = enchantability;
			this.repair = repair;
			this.ironTier = ironTier;
		}
	}

	public static final class Armor {
		public final int durabilityFactor, enchantability;
		public final int[] defense;
		public final String repair, texture;
		public final int[][] setEffects;

		Armor(int durabilityFactor, int[] defense, int enchantability, String repair, String texture,
				int[][] setEffects) {
			this.durabilityFactor = durabilityFactor;
			this.defense = defense;
			this.enchantability = enchantability;
			this.repair = repair;
			this.texture = texture;
			this.setEffects = setEffects;
		}
	}

	public static final class Bow {
		public final int durability, drawTicks, enchantability, punch;
		public final float velocity, damage;
		public final boolean flame;
		public final String repair, ammo;

		Bow(int durability, int drawTicks, float velocity, float damage, int enchantability, int punch, boolean flame,
				String repair, String ammo) {
			this.durability = durability;
			this.drawTicks = drawTicks;
			this.velocity = velocity;
			this.damage = damage;
			this.enchantability = enchantability;
			this.punch = punch;
			this.flame = flame;
			this.repair = repair;
			this.ammo = ammo;
		}
	}

	private static final Map<String, Bow> BOWS = new HashMap<String, Bow>();
	private static final Map<String, Tool> TOOLS = new HashMap<String, Tool>();
	private static final Map<String, Armor> ARMORS = new HashMap<String, Armor>();

	public static void tool(String id, int durability, float efficiency, int harvestLevel, float damage,
			int enchantability, String repair, boolean ironTier) {
		TOOLS.put(id, new Tool(durability, efficiency, harvestLevel, damage, enchantability, repair, ironTier));
	}

	public static void tool(String id, int durability, float efficiency, int harvestLevel, float damage,
			int enchantability, String repair) {
		tool(id, durability, efficiency, harvestLevel, damage, enchantability, repair,
				harvestLevel >= ModHarvest.IRON_LEVEL);
	}

	public static void armor(String id, int durabilityFactor, int[] defense, int enchantability, String repair,
			String texture, String setEffects) {
		ARMORS.put(id, new Armor(durabilityFactor, defense, enchantability, repair, texture, parseEffects(setEffects)));
	}

	private static final String[] EFFECT_NAMES = { "speed", "slowness", "haste", "mining_fatigue", "strength", null,
			null, "jump_boost", "nausea", "regeneration", "resistance", "fire_resistance", "water_breathing",
			"invisibility", "blindness", "night_vision", "hunger", "weakness", "poison", "wither", "health_boost",
			"absorption", "saturation" };

	public static int effectId(String name) {
		for (int i = 0; i < EFFECT_NAMES.length; ++i) {
			if (name.equals(EFFECT_NAMES[i])) {
				return i + 1;
			}
		}
		return -1;
	}

	private static int[][] parseEffects(String spec) {
		if (spec == null || spec.trim().isEmpty()) {
			return new int[0][];
		}
		String[] parts = spec.split(",");
		int[][] out = new int[parts.length][];
		int n = 0;
		for (int i = 0; i < parts.length; ++i) {
			String[] kv = parts[i].trim().split(":");
			int id = effectId(kv[0].trim());
			int amp = 0;
			try {
				if (kv.length > 1) {
					amp = Math.max(0, Integer.parseInt(kv[1].trim()));
				}
			} catch (NumberFormatException e) {
				id = -1;
			}
			if (id < 0) {
				System.out.println("[Hylex] unknown armor effect '" + parts[i].trim() + "', ignored");
				continue;
			}
			out[n++] = new int[] { id, amp };
		}
		int[][] trimmed = new int[n][];
		System.arraycopy(out, 0, trimmed, 0, n);
		return trimmed;
	}

	public static void bow(String id, int durability, int drawTicks, float velocity, float damage, int enchantability,
			int punch, boolean flame, String repair, String ammo) {
		BOWS.put(id, new Bow(durability, drawTicks, velocity, damage, enchantability, punch, flame, repair, ammo));
	}

	public static Bow getBow(String id) {
		Bow b = BOWS.get(id);
		if (b == null) {
			throw new IllegalStateException("[Hylex] no bow stats registered for '" + id + "' (item." + id + ".type=bow ?)");
		}
		return b;
	}

	public static Tool getTool(String id) {
		Tool t = TOOLS.get(id);
		if (t == null) {
			throw new IllegalStateException("[Hylex] no tool stats registered for '" + id
					+ "' (is it declared with item." + id + ".toolMaterial= ?)");
		}
		return t;
	}

	public static Armor getArmor(String id) {
		Armor a = ARMORS.get(id);
		if (a == null) {
			throw new IllegalStateException("[Hylex] no armor material '" + id + "' (armorMaterials= in hylex.mod.properties)");
		}
		return a;
	}

	public static boolean repairs(String name, ItemStack repair) {
		if (name == null || name.isEmpty() || repair == null) {
			return false;
		}
		Item it = ModItems.lookup(name);
		return it != null && repair.getItem() == it;
	}


	public static void setAttack(Multimap<String, AttributeModifier> map, float damage, AttributeModifier modifier) {
		String key = SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName();
		// Teavm limitations so forgive me here lol
		map.get(key).clear();
		if (damage > 0.0F) {
			map.put(key, modifier);
		}
	}
}
