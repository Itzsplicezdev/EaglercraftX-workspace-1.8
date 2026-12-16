package hylex;

import com.google.common.collect.Multimap;

import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemPickaxe;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;


public class ModPickaxe extends ItemPickaxe {

	protected final ModMaterials.Tool stats;

	public ModPickaxe(String id) {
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
	public boolean canHarvestBlock(Block block) {
		if (ModHarvest.needsIron(block)) {
			return this.stats.ironTier; 
		}
		int level = this.stats.harvestLevel;
		if (block == Blocks.obsidian) {
			return level >= 3;
		}
		if (block == Blocks.diamond_block || block == Blocks.diamond_ore || block == Blocks.emerald_ore
				|| block == Blocks.emerald_block || block == Blocks.gold_block || block == Blocks.gold_ore
				|| block == Blocks.redstone_ore || block == Blocks.lit_redstone_ore) {
			return level >= 2;
		}
		if (block == Blocks.iron_block || block == Blocks.iron_ore || block == Blocks.lapis_block
				|| block == Blocks.lapis_ore) {
			return level >= 1;
		}
		Material m = block.getMaterial();
		return m == Material.rock || m == Material.iron || m == Material.anvil;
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
