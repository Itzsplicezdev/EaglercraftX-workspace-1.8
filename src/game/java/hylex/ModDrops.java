package hylex;

import java.util.ArrayList;
import java.util.List;

import net.lax1dude.eaglercraft.v1_8.EaglercraftRandom;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

public final class ModDrops {

	public static class MobDrops extends ModEvent {
		public final EntityLivingBase entity;
		public final DamageSource source;
		public final int looting;
		public final List<EntityItem> drops;

		public MobDrops(EntityLivingBase entity, DamageSource source, int looting, List<EntityItem> drops) {
			this.entity = entity;
			this.source = source;
			this.looting = looting;
			this.drops = drops;
		}

		public void add(ItemStack stack) {
			EntityItem item = new EntityItem(this.entity.worldObj, this.entity.posX, this.entity.posY, this.entity.posZ,
					stack);
			item.setDefaultPickupDelay();
			this.drops.add(item);
		}
	}

	public static class BlockDrops extends ModEvent {
		public final World world;
		public final BlockPos pos;
		public final IBlockState state;
		public final List<ItemStack> drops;

		public BlockDrops(World world, BlockPos pos, IBlockState state, List<ItemStack> drops) {
			this.world = world;
			this.pos = pos;
			this.state = state;
			this.drops = drops;
		}
	}

	public static class ChestLoot extends ModEvent {
		public final String table;
		public final IInventory inventory;
		public final EaglercraftRandom random;

		public ChestLoot(String table, IInventory inventory, EaglercraftRandom random) {
			this.table = table;
			this.inventory = inventory;
			this.random = random;
		}
	}

	public static class Fishing extends ModEvent {
		public final EntityPlayer player;
		public ItemStack result;

		public Fishing(EntityPlayer player, ItemStack result) {
			this.player = player;
			this.result = result;
		}
	}

	private static final class Rule {
		String from, item;
		int min, max;
		float chance;
		boolean replace;
	}

	private static final List<Rule> RULES = new ArrayList<Rule>();
	private static final EaglercraftRandom RAND = new EaglercraftRandom();
	private static boolean loaded;
	private static EntityLivingBase capturing;
	private static List<EntityItem> captured;

	private ModDrops() {
	}

	public static void add(String from, String item, int min, int max, float chance, boolean replace) {
		Rule r = new Rule();
		r.from = from.toLowerCase();
		r.item = item;
		r.min = Math.max(1, min);
		r.max = Math.max(r.min, max);
		r.chance = chance;
		r.replace = replace;
		RULES.add(r);
	}

	private static List<Rule> rules(String from) {
		if (!loaded) {
			loaded = true;
			GeneratedDrops.registerAll();
		}
		List<Rule> out = new ArrayList<Rule>();
		for (Rule r : RULES) {
			if (r.from.equals(from)) {
				out.add(r);
			}
		}
		return out;
	}

	private static boolean replaces(List<Rule> rules) {
		for (Rule r : rules) {
			if (r.replace) {
				return true;
			}
		}
		return false;
	}

	private static List<ItemStack> roll(List<Rule> rules, EaglercraftRandom rand) {
		List<ItemStack> out = new ArrayList<ItemStack>();
		for (Rule r : rules) {
			if (rand.nextFloat() < r.chance) {
				ItemStack stack = ModStacks.parse(r.item, 0);
				if (stack != null) {
					stack.stackSize = r.min + rand.nextInt(r.max - r.min + 1);
					out.add(stack);
				}
			}
		}
		return out;
	}

	public static void beginMob(EntityLivingBase entity) {
		capturing = entity;
		captured = new ArrayList<EntityItem>();
	}

	public static boolean capture(Object entity, EntityItem item) {
		if (entity != capturing || captured == null) {
			return false;
		}
		captured.add(item);
		return true;
	}

	public static void endMob(EntityLivingBase entity, DamageSource source, int looting) {
		if (entity != capturing) {
			return;
		}
		List<EntityItem> drops = captured;
		capturing = null;
		captured = null;
		String name = EntityList.getEntityString(entity);
		if (name != null) {
			name = name.toLowerCase();
			if (name.startsWith("hylex_")) {
				name = name.substring(6);
			}
		}
		List<Rule> rules = rules("mob:" + name);
		if (replaces(rules)) {
			drops.clear();
		}
		MobDrops e = new MobDrops(entity, source, looting, drops);
		for (ItemStack s : roll(rules, RAND)) {
			e.add(s);
		}
		ModBus.post(e);
		for (EntityItem item : e.drops) {
			entity.worldObj.spawnEntityInWorld(item);
		}
	}

	public static boolean block(Block block, World world, BlockPos pos, IBlockState state, float chance, int fortune) {
		Object key = Block.blockRegistry.getNameForObject(block);
		String name = String.valueOf(key);
		name = name.substring(name.indexOf(':') + 1);
		List<Rule> rules = rules("block:" + name);
		if (rules.isEmpty() && !ModBus.has(BlockDrops.class)) {
			return false;
		}
		List<ItemStack> drops = new ArrayList<ItemStack>();
		if (!replaces(rules)) {
			int n = block.quantityDroppedWithBonus(fortune, world.rand);
			for (int i = 0; i < n; ++i) {
				if (world.rand.nextFloat() <= chance) {
					Item item = block.getItemDropped(state, world.rand, fortune);
					if (item != null) {
						drops.add(new ItemStack(item, 1, block.damageDropped(state)));
					}
				}
			}
		}
		drops.addAll(roll(rules, world.rand));
		for (ItemStack s : ModBus.post(new BlockDrops(world, pos, state, drops)).drops) {
			Block.spawnAsEntity(world, pos, s);
		}
		return true;
	}

	public static ItemStack fishing(EntityPlayer player, ItemStack vanilla) {
		ItemStack result = vanilla;
		for (Rule r : rules("fishing")) {
			if (RAND.nextFloat() < r.chance) {
				ItemStack stack = ModStacks.parse(r.item, 0);
				if (stack != null) {
					stack.stackSize = r.min + RAND.nextInt(r.max - r.min + 1);
					result = stack;
					break;
				}
			}
		}
		return ModBus.post(new Fishing(player, result)).result;
	}

	public static void chest(Object structure, IInventory inventory, EaglercraftRandom random) {
		String c = structure.getClass().getName();
		String table = c.contains("Stronghold") ? "stronghold"
				: c.contains("Village") ? "village_blacksmith"
						: c.contains("NetherBridge") ? "nether_fortress"
								: c.contains("DesertPyramid") ? "desert_pyramid"
										: c.contains("JunglePyramid") ? "jungle_temple" : null;
		if (table != null) {
			chest(table, inventory, random);
		}
	}

	public static void chest(String table, IInventory inventory, EaglercraftRandom random) {
		List<Rule> rules = rules("chest:" + table);
		if (replaces(rules)) {
			for (int i = 0; i < inventory.getSizeInventory(); ++i) {
				inventory.setInventorySlotContents(i, null);
			}
		}
		for (ItemStack s : roll(rules, random)) {
			List<Integer> empty = new ArrayList<Integer>();
			for (int i = 0; i < inventory.getSizeInventory(); ++i) {
				if (inventory.getStackInSlot(i) == null) {
					empty.add(i);
				}
			}
			if (!empty.isEmpty()) {
				inventory.setInventorySlotContents(empty.get(random.nextInt(empty.size())), s);
			}
		}
		ModBus.post(new ChestLoot(table, inventory, random));
	}
}
