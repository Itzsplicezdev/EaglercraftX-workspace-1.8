package hylex;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.block.Block;


public final class ModHarvest {

	public static final int IRON_LEVEL = 2;

	private static final Map<Block, Boolean> NEEDS_IRON = new HashMap<Block, Boolean>();

	private ModHarvest() {
	}

	public static void needIron(Block block) {
		NEEDS_IRON.put(block, Boolean.TRUE);
	}

	public static boolean needsIron(Block block) {
		return !NEEDS_IRON.isEmpty() && NEEDS_IRON.containsKey(block);
	}
}
