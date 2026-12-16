package hylex;

import com.google.common.collect.Multimap;

import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSpade;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

public class ModShovel extends ItemSpade {

	protected final ModMaterials.Tool stats;

	public ModShovel(String id) {
		super(Item.ToolMaterial.WOOD);
		this.stats = ModMaterials.getTool(id);
		this.setMaxDamage(this.stats.durability);
		this.efficiencyOnProperMaterial = this.stats.efficiency;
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
	public Multimap<String, AttributeModifier> getItemAttributeModifiers() {
		Multimap<String, AttributeModifier> map = super.getItemAttributeModifiers();
		ModMaterials.setAttack(map, this.stats.damage,
				new AttributeModifier(itemModifierUUID, "Tool modifier", (double) this.stats.damage, 0));
		return map;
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
