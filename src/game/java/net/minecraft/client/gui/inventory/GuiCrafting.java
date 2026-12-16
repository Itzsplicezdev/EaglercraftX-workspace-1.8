package net.minecraft.client.gui.inventory;

import java.util.List;

import net.lax1dude.eaglercraft.v1_8.Mouse;
import net.lax1dude.eaglercraft.v1_8.opengl.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ContainerWorkbench;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

/** Crafting table with the recipe book + search box (RecipeBookPanel). */
public class GuiCrafting extends GuiContainer {
	private static final ResourceLocation craftingTableGuiTextures = new ResourceLocation(
			"textures/gui/container/crafting_table.png");
	private final RecipeBookPanel book = RecipeBookPanel.crafting(3, 10, 45);

	public GuiCrafting(InventoryPlayer playerInv, World worldIn) {
		this(playerInv, worldIn, BlockPos.ORIGIN);
	}

	public GuiCrafting(InventoryPlayer playerInv, World worldIn, BlockPos blockPosition) {
		super(new ContainerWorkbench(playerInv, worldIn, blockPosition != null ? blockPosition : BlockPos.ORIGIN));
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
		this.fontRendererObj.drawString(I18n.format("container.crafting", new Object[0]), 28, 6, 4210752);
		this.fontRendererObj.drawString(I18n.format("container.inventory", new Object[0]), 8, this.ySize - 96 + 2,
				4210752);
	}

	protected void drawGuiContainerBackgroundLayer(float var1, int var2, int var3) {
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		this.mc.getTextureManager().bindTexture(craftingTableGuiTextures);
		this.drawTexturedModalRect(this.guiLeft, this.guiTop, 0, 0, this.xSize, this.ySize);
	}
}