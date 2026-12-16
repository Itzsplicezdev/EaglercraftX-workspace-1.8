package hylex;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.util.ResourceLocation;

public abstract class ModGui {

	public static final ResourceLocation CHEST_TEXTURE = new ResourceLocation("textures/gui/container/generic_54.png");

	public abstract String id();

	public String title() {
		return this.id();
	}

	public int slots() {
		return 0;
	}

	public int rows() {
		return (this.slots() + 8) / 9;
	}

	public int xSize() {
		return 176;
	}

	public int ySize() {
		return 114 + this.rows() * 18;
	}

	public int playerInvY() {
		return 31 + this.rows() * 18;
	}

	public boolean canUse(ModContainer container, EntityPlayer player) {
		return true;
	}

	public void addSlots(ModContainer container) {
		IInventory inv = container.inventory();
		int n = Math.min(this.slots(), inv.getSizeInventory());
		for (int i = 0; i < n; ++i) {
			container.addSlot(new Slot(inv, i, 8 + (i % 9) * 18, 18 + (i / 9) * 18));
		}
	}

	public void onOpen(ModContainer container, EntityPlayer player) {
	}

	public void onTick(ModContainer container, EntityPlayer player) {
	}

	public void onClose(ModContainer container, EntityPlayer player) {
	}

	public void onButton(ModContainer container, EntityPlayer player, int button) {
	}

	public void initScreen(ModScreen screen) {
	}

	public void onClientButton(ModScreen screen, int button) {
	}

	public void drawBackground(ModScreen screen, float partialTicks, int mouseX, int mouseY) {
		int rows = this.rows();
		screen.bind(CHEST_TEXTURE);
		screen.blit(screen.left(), screen.top(), 0, 0, screen.w(), rows * 18 + 17);
		screen.blit(screen.left(), screen.top() + rows * 18 + 17, 0, 126, screen.w(), 96);
	}

	public void drawForeground(ModScreen screen, int mouseX, int mouseY) {
		screen.text(this.title(), 8, 6, 4210752);
		screen.text("Inventory", 8, screen.h() - 94, 4210752);
	}
}
