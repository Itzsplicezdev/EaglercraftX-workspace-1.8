package hylex;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;


public class ModPortalLighter extends Item {

	public ModPortalLighter() {
		super();
	}

	@Override
	public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, BlockPos pos, EnumFacing side, float hx,
			float hy, float hz) {
		if (!player.canPlayerEdit(pos.offset(side), side, stack)) {
			return false;
		}
		if (ModPortals.tryLight(world, pos, side, stack, player)) {
			if (!player.capabilities.isCreativeMode) {
				--stack.stackSize;
			}
			return true;
		}
		return false;
	}
}
