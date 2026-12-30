package hylex;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;

import net.minecraft.tileentity.TileEntity;

public final class ModTiles {

	private static final Set<String> DONE = new HashSet<String>();

	private ModTiles() {
	}

	public static void register(String id, Class<? extends TileEntity> type, Supplier<? extends TileEntity> factory) {
		if (DONE.add(id)) {
			TileEntity.addModMapping(type, factory, id);
		}
	}
}
