package hylex;

import net.lax1dude.eaglercraft.v1_8.opengl.GlStateManager;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.util.ResourceLocation;

public class ModScreen extends GuiContainer {

	private final ModGui gui;
	private final ModContainer container;

	public ModScreen(ModGui gui, ModContainer container) {
		super(container);
		this.gui = gui;
		this.container = container;
		this.xSize = gui.xSize();
		this.ySize = gui.ySize();
	}

	@Override
	public void initGui() {
		super.initGui();
		this.gui.initScreen(this);
	}

	public GuiButton addButton(int id, int x, int y, int width, int height, String text) {
		GuiButton button = new GuiButton(id, this.guiLeft + x, this.guiTop + y, width, height, text);
		this.buttonList.add(button);
		return button;
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		this.gui.onClientButton(this, button.id);
		this.mc.playerController.sendEnchantPacket(this.container.windowId, button.id);
	}

	@Override
	protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
		this.gui.drawForeground(this, mouseX, mouseY);
	}

	@Override
	protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
		this.gui.drawBackground(this, partialTicks, mouseX, mouseY);
	}

	public ModContainer container() {
		return this.container;
	}

	public int left() {
		return this.guiLeft;
	}

	public int top() {
		return this.guiTop;
	}

	public int w() {
		return this.xSize;
	}

	public int h() {
		return this.ySize;
	}

	public void text(String text, int x, int y, int color) {
		this.fontRendererObj.drawString(text, x, y, color);
	}

	public void bind(ResourceLocation texture) {
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		this.mc.getTextureManager().bindTexture(texture);
	}

	public void blit(int x, int y, int u, int v, int width, int height) {
		this.drawTexturedModalRect(x, y, u, v, width, height);
	}

	public void rect(int x1, int y1, int x2, int y2, int color) {
		Gui.drawRect(this.guiLeft + x1, this.guiTop + y1, this.guiLeft + x2, this.guiTop + y2, color);
	}
}
