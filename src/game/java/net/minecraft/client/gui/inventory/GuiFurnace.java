package net.minecraft.client.gui.inventory;

import java.util.List;

import net.lax1dude.eaglercraft.v1_8.Mouse;
import net.lax1dude.eaglercraft.v1_8.opengl.GlStateManager;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ContainerFurnace;
import net.minecraft.inventory.IInventory;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.ResourceLocation;

/** Furnace with the smeltables list + search box (RecipeBookPanel). */
public class GuiFurnace extends GuiContainer {
	private static final ResourceLocation furnaceGuiTextures = new ResourceLocation(
			"textures/gui/container/furnace.png");
	private final InventoryPlayer playerInventory;
	private IInventory tileFurnace;
	private final RecipeBookPanel book = RecipeBookPanel.smelting(0, 3, 38);

	public GuiFurnace(InventoryPlayer playerInv, IInventory furnaceInv) {
		super(new ContainerFurnace(playerInv, furnaceInv));
		this.playerInventory = playerInv;
		this.tileFurnace = furnaceInv;
	}

	public void initGui() {
		super.initGui();
		this.guiLeft = (this.width - this.xSize) / 2 + 50;
		this.book.init(this.mc, this.inventorySlots);
	}

	public void updateScreen() {
		super.updateScreen();
		this.book.tick();
	}

	public void onGuiClosed() {
		super.onGuiClosed();
		this.book.close();
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		super.drawScreen(mouseX, mouseY, partialTicks);
		this.book.setPosition(this.guiLeft - RecipeBookPanel.WIDTH - 5, this.guiTop);
		this.book.draw(mouseX, mouseY);
		List<String> tip = this.book.getTooltip();
		if (tip != null) {
			this.drawHoveringText(tip, mouseX, mouseY);
		}
	}

	public void handleMouseInput() {
		try {
			super.handleMouseInput();
		} catch (RuntimeException e) {
			throw e;
		} catch (Exception e) {
		}
		this.book.mouseWheel(Mouse.getEventDWheel());
	}

	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
		if (this.book.mouseClicked(mouseX, mouseY, mouseButton)) {
			return;
		}
		super.mouseClicked(mouseX, mouseY, mouseButton);
	}

	protected void keyTyped(char typedChar, int keyCode) {
		if (this.book.keyTyped(typedChar, keyCode)) {
			return;
		}
		super.keyTyped(typedChar, keyCode);
	}

	protected void drawGuiContainerForegroundLayer(int var1, int var2) {
		String s = this.tileFurnace.getDisplayName().getUnformattedText();
		this.fontRendererObj.drawString(s, this.xSize / 2 - this.fontRendererObj.getStringWidth(s) / 2, 6, 4210752);
		this.fontRendererObj.drawString(this.playerInventory.getDisplayName().getUnformattedText(), 8,
				this.ySize - 96 + 2, 4210752);
	}

	protected void drawGuiContainerBackgroundLayer(float var1, int var2, int var3) {
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		this.mc.getTextureManager().bindTexture(furnaceGuiTextures);
		int i = this.guiLeft;
		int j = this.guiTop;
		this.drawTexturedModalRect(i, j, 0, 0, this.xSize, this.ySize);

		if (TileEntityFurnace.isBurning(this.tileFurnace)) {
			int k = this.getBurnLeftScaled(13);
			this.drawTexturedModalRect(i + 56, j + 36 + 12 - k, 176, 12 - k, 14, k + 1);
		}

		int l = this.getCookProgressScaled(24);
		this.drawTexturedModalRect(i + 79, j + 34, 176, 14, l + 1, 16);
	}

	private int getCookProgressScaled(int pixels) {
		int i = this.tileFurnace.getField(2);
		int j = this.tileFurnace.getField(3);
		return j != 0 && i != 0 ? i * pixels / j : 0;
	}

	private int getBurnLeftScaled(int pixels) {
		int i = this.tileFurnace.getField(1);
		if (i == 0) {
			i = 200;
		}

		return this.tileFurnace.getField(0) * pixels / i;
	}
}