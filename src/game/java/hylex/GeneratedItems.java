package hylex;

import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemSeeds;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

public final class GeneratedItems {

	private GeneratedItems() {
	}


	public static Item byId(String id) {
		return null;
	}

	public static void registerAll() {
		GeneratedBlocks.registerItemBlocks();
	}

	public static void registerModels(RenderItem renderItem) {
		GeneratedBlocks.registerModels(renderItem);
	}
}
