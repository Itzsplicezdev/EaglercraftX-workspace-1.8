package hylex;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

public class ModArmor extends ItemArmor {

	private static final int[] BASE_DURABILITY = { 11, 16, 15, 13 };

	protected final ModMaterials.Armor stats;
	protected final String materialId;
	protected final int slot;

	public ModArmor(String materialId, int slot) {
		super(ItemArmor.ArmorMaterial.IRON, 2, slot);
		this.stats = ModMaterials.getArmor(materialId);
		this.materialId = materialId;
		this.slot = slot;
		this.damageReduceAmount = this.stats.defense[slot];
		this.setMaxDamage(this.stats.durabilityFactor * BASE_DURABILITY[slot]);
	}

	public String getMaterialId() {
		return this.materialId;
	}

	public static int piecesWorn(EntityPlayer player, String materialId) {
		int n = 0;
		ItemStack[] worn = player.inventory.armorInventory;
		for (int i = 0; i < worn.length; ++i) {
			if (worn[i] != null && worn[i].getItem() instanceof ModArmor
					&& ((ModArmor) worn[i].getItem()).materialId.equals(materialId)) {
				++n;
			}
		}
		return n;
	}

	public static boolean wearingFullSet(EntityPlayer player, String materialId) {
		return piecesWorn(player, materialId) == 4;
	}

	public void onArmorTick(World world, EntityPlayer player, ItemStack stack) {
		if (world.isRemote || this.slot != 0 || this.stats.setEffects.length == 0 || player.ticksExisted % 10 != 0) {
			return;
		}
		if (!wearingFullSet(player, this.materialId)) {
			return;
		}
		for (int i = 0; i < this.stats.setEffects.length; ++i) {
			int id = this.stats.setEffects[i][0];
			int duration = id == 16 ? 260 : 40;
			player.addPotionEffect(new PotionEffect(id, duration, this.stats.setEffects[i][1], true, false));
		}
	}

	public static String textureName(ItemArmor armor) {
		if (armor instanceof ModArmor) {
			return ((ModArmor) armor).stats.texture;
		}
		return armor.getArmorMaterial().getName();
	}

	@Override
	public int getItemEnchantability() {
		return this.stats.enchantability;
	}

	@Override
	public boolean getIsRepairable(ItemStack toRepair, ItemStack repair) {
		return ModMaterials.repairs(this.stats.repair, repair);
	}

	@Override
	public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
		ModEvents.itemUsed(player, stack);
		return super.onItemRightClick(stack, world, player);
	}

	@Override
	public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, BlockPos pos, EnumFacing side,
			float hx, float hy, float hz) {
		ModEvents.itemUsed(player, stack);
		return super.onItemUse(stack, player, world, pos, side, hx, hy, hz);
	}
}