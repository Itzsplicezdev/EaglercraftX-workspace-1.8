package net.minecraft.client.gui;

import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.PerfSettings;

public class GuiPerformanceSettings extends GuiScreen {

	private final GuiScreen parent;

	public GuiPerformanceSettings(GuiScreen parent) {
		this.parent = parent;
	}

	public void initGui() {
		this.buttonList.clear();
		for (int i = 0; i < 7; ++i) {
			this.buttonList.add(new GuiButton(i, this.width / 2 - 154 + (i % 2) * 158, 40 + (i / 2) * 24, 150, 20,
					label(i)));
		}
		this.buttonList.add(new GuiButton(10, this.width / 2 - 154, 144, 150, 20, "Max FPS preset"));
		this.buttonList.add(new GuiButton(11, this.width / 2 + 4, 144, 150, 20, "Turn all off"));
		this.buttonList.add(new GuiButton(200, this.width / 2 - 100, this.height - 27, "Done"));
	}

	private static String blocks(int v) {
		return v <= 0 ? "Unlimited" : v + " blocks";
	}

	private static String label(int i) {
		switch (i) {
		case 0:
			return "Entities: " + blocks(PerfSettings.entityDistance);
		case 1:
			return "Chests/Signs: " + blocks(PerfSettings.tileEntityDistance);
		case 2:
			return "Detail LOD: " + (PerfSettings.detailDistance <= 0 ? "Off" : PerfSettings.detailDistance + " blocks");
		case 3:
			return "Animations: " + (PerfSettings.animations == 2 ? "Full" : PerfSettings.animations == 1 ? "Half" : "Off");
		case 4:
			return "Rain/Snow: " + (PerfSettings.rain ? "On" : "Off");
		case 5:
			return "Particle limit: " + PerfSettings.particleCap;
		default:
			return "Chunk builds/frame: " + (PerfSettings.chunkBuilds <= 0 ? "Auto" : "" + PerfSettings.chunkBuilds);
		}
	}

	private static int next(int current, int... values) {
		for (int i = 0; i < values.length; ++i) {
			if (values[i] == current) {
				return values[(i + 1) % values.length];
			}
		}
		return values[0];
	}

	protected void actionPerformed(GuiButton button) {
		switch (button.id) {
		case 0:
			PerfSettings.entityDistance = next(PerfSettings.entityDistance, 0, 96, 64, 48, 32);
			break;
		case 1:
			PerfSettings.tileEntityDistance = next(PerfSettings.tileEntityDistance, 0, 48, 32, 16);
			break;
		case 2:
			PerfSettings.detailDistance = next(PerfSettings.detailDistance, 0, 96, 64, 48, 32);
			break;
		case 3:
			PerfSettings.animations = next(PerfSettings.animations, 2, 1, 0);
			break;
		case 4:
			PerfSettings.rain = !PerfSettings.rain;
			break;
		case 5:
			PerfSettings.particleCap = next(PerfSettings.particleCap, 4000, 2000, 1000, 500);
			break;
		case 6:
			PerfSettings.chunkBuilds = next(PerfSettings.chunkBuilds, 0, 4, 2, 1);
			break;
		case 10:
			maxFps();
			break;
		case 11:
			set(0, 0, 0, 2, true, 4000, 0);
			break;
		case 200:
			PerfSettings.save();
			this.mc.displayGuiScreen(this.parent);
			return;
		default:
			return; // sliders save on release
		}
		PerfSettings.save();
		this.initGui();
	}

	private static void set(int entity, int tile, int detail, int animations, boolean rain, int particles, int chunks) {
		PerfSettings.entityDistance = entity;
		PerfSettings.tileEntityDistance = tile;
		PerfSettings.detailDistance = detail;
		PerfSettings.animations = animations;
		PerfSettings.rain = rain;
		PerfSettings.particleCap = particles;
		PerfSettings.chunkBuilds = chunks;
	}

	private void maxFps() {
		set(48, 32, 48, 0, false, 500, 2);
		GameSettings gs = this.mc.gameSettings;
		gs.fancyGraphics = false;
		gs.ambientOcclusion = 0;
		gs.clouds = 0;
		gs.particleSetting = 2;
		gs.field_181151_V = false; // entity shadows
		gs.fxaa = 2; // off
		gs.saveOptions();
		this.mc.renderGlobal.loadRenderers();
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj, "Performance", this.width / 2, 16, 16777215);
		super.drawScreen(mouseX, mouseY, partialTicks);
	}
}
