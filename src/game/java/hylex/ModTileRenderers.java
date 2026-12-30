package hylex;

import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;

public final class ModTileRenderers {

	private ModTileRenderers() {
	}

	public static <T extends TileEntity> void register(Class<T> type, TileEntitySpecialRenderer<T> renderer) {
		TileEntityRendererDispatcher.instance.registerModRenderer(type, renderer);
	}
}
