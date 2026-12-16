package hylex;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.IInteractionObject;

public final class ModGuis {

	public static final String PREFIX = "hylex:";

	private static final Map<String, ModGui> GUIS = new HashMap<String, ModGui>();
	private static boolean loaded;

	private ModGuis() {
	}

	private static final class Owner implements IInteractionObject {

		private final ModGui gui;
		private final IInventory inv;

		Owner(ModGui gui, IInventory inv) {
			this.gui = gui;
			this.inv = inv;
		}

		@Override
		public String getName() {
			return this.gui.title();
		}

		@Override
		public boolean hasCustomName() {
			return true;
		}

		@Override
		public IChatComponent getDisplayName() {
			return new ChatComponentText(this.gui.title());
		}

		@Override
		public Container createContainer(InventoryPlayer playerInventory, EntityPlayer player) {
			IInventory use = this.inv != null ? this.inv
					: new InventoryBasic(this.gui.title(), true, Math.max(this.gui.slots(), 0));
			return new ModContainer(this.gui, playerInventory, use, player, this.inv == null);
		}

		@Override
		public String getGuiID() {
			return PREFIX + this.gui.id();
		}
	}

	public static void register(ModGui gui) {
		GUIS.put(gui.id(), gui);
	}

	public static ModGui get(String id) {
		if (!loaded) {
			loaded = true;
			try {
				GeneratedGuis.registerAll();
			} catch (Throwable t) {
				System.out.println("[Hylex] gui registration failed: " + t);
			}
		}
		return GUIS.get(id);
	}

	public static void open(EntityPlayer player, String id, IInventory inventory) {
		if (player == null || player.worldObj.isRemote) {
			return;
		}
		ModGui gui = get(id);
		if (gui == null) {
			System.out.println("[Hylex] unknown gui '" + id + "'");
			return;
		}
		player.displayGui(new Owner(gui, inventory));
	}

	public static GuiScreen clientScreen(String id, EntityPlayer player) {
		ModGui gui = get(id);
		if (gui == null) {
			System.out.println("[Hylex] unknown gui '" + id + "'");
			return null;
		}
		InventoryBasic dummy = new InventoryBasic(gui.title(), true, Math.max(gui.slots(), 0));
		return new ModScreen(gui, new ModContainer(gui, player.inventory, dummy, player, false));
	}
}
