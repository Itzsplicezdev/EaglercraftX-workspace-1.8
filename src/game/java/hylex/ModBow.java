package hylex;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;


public class ModBow extends ItemBow {

	private static final List<ModBow> ALL = new ArrayList<ModBow>();

	protected final ModMaterials.Bow stats;
	private final String modelName;
	private final ModelResourceLocation[] pulling = new ModelResourceLocation[3];
	private Item ammoItem;

	public ModBow(String id) {
		super();
		this.stats = ModMaterials.getBow(id);
		this.modelName = id;
		this.setMaxDamage(this.stats.durability);
		for (int i = 0; i < 3; ++i) {
			this.pulling[i] = new ModelResourceLocation(id + "_pulling_" + i, "inventory");
		}
		ALL.add(this);
	}

	/** Called by ModelBakery so the _pulling_N item models of every bow get loaded. */
	public static void addVariants(Map<Item, List<String>> variantNames) {
		for (ModBow b : ALL) {
			List<String> names = new ArrayList<String>();
			names.add(b.modelName);
			for (int i = 0; i < 3; ++i) {
				names.add(b.modelName + "_pulling_" + i);
			}
			variantNames.put(b, names);
		}
	}


	public ModelResourceLocation getPullingModel(int used) {
		float v = used * 20.0F / this.stats.drawTicks;
		if (v >= 18.0F) {
			return this.pulling[2];
		} else if (v > 13.0F) {
			return this.pulling[1];
		} else if (used > 0) {
			return this.pulling[0];
		}
		return null;
	}

	protected Item getAmmo() {
		if (this.ammoItem == null) {
			Item it = ModItems.lookup(this.stats.ammo);
			this.ammoItem = it != null ? it : Items.arrow;
		}
		return this.ammoItem;
	}

	@Override
	public void onPlayerStoppedUsing(ItemStack stack, World world, EntityPlayer player, int timeLeft) {
		boolean free = player.capabilities.isCreativeMode
				|| EnchantmentHelper.getEnchantmentLevel(Enchantment.infinity.effectId, stack) > 0;
		Item ammo = this.getAmmo();
		if (!free && !player.inventory.hasItem(ammo)) {
			return;
		}
		int used = this.getMaxItemUseDuration(stack) - timeLeft;
		float f = (float) used / (float) this.stats.drawTicks;
		f = (f * f + f * 2.0F) / 3.0F;
		if ((double) f < 0.1D) {
			return;
		}
		if (f > 1.0F) {
			f = 1.0F;
		}

		EntityArrow arrow = new EntityArrow(world, player, f * this.stats.velocity);
		if (f == 1.0F) {
			arrow.setIsCritical(true);
		}
		double damage = arrow.getDamage() + (double) this.stats.damage;
		int power = EnchantmentHelper.getEnchantmentLevel(Enchantment.power.effectId, stack);
		if (power > 0) {
			damage += (double) power * 0.5D + 0.5D;
		}
		arrow.setDamage(damage);
		int punch = EnchantmentHelper.getEnchantmentLevel(Enchantment.punch.effectId, stack) + this.stats.punch;
		if (punch > 0) {
			arrow.setKnockbackStrength(punch);
		}
		if (this.stats.flame || EnchantmentHelper.getEnchantmentLevel(Enchantment.flame.effectId, stack) > 0) {
			arrow.setFire(100);
		}

		stack.damageItem(1, player);
		world.playSoundAtEntity(player, "random.bow", 1.0F, 1.0F / (itemRand.nextFloat() * 0.4F + 1.2F) + f * 0.5F);
		if (free) {
			arrow.canBePickedUp = 2;
		} else {
			player.inventory.consumeInventoryItem(ammo);
		}
		if (!world.isRemote) {
			world.spawnEntityInWorld(arrow);
		}
	}

	@Override
	public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
		ModEvents.itemUsed(player, stack);
		if (player.capabilities.isCreativeMode || player.inventory.hasItem(this.getAmmo())) {
			player.setItemInUse(stack, this.getMaxItemUseDuration(stack));
		}
		return stack;
	}

	@Override
	public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, BlockPos pos, EnumFacing side,
			float hx, float hy, float hz) {
		ModEvents.itemUsed(player, stack);
		return super.onItemUse(stack, player, world, pos, side, hx, hy, hz);
	}

	@Override
	public int getItemEnchantability() {
		return this.stats.enchantability;
	}

	@Override
	public boolean getIsRepairable(ItemStack toRepair, ItemStack repair) {
		return ModMaterials.repairs(this.stats.repair, repair);
	}
}
