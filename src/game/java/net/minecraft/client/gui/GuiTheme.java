package net.minecraft.client.gui;

import static net.lax1dude.eaglercraft.v1_8.opengl.RealOpenGLEnums.*;

import java.util.HashMap;
import java.util.Map;

import net.lax1dude.eaglercraft.v1_8.Mouse;
import net.lax1dude.eaglercraft.v1_8.internal.EnumCursorType;
import net.lax1dude.eaglercraft.v1_8.opengl.GlStateManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

public class GuiTheme {
	public static final int WHITE = 0xFFFFFFFF;
	public static final int LIGHT = 0xFFB4B4B4;
	public static final int MUTED = 0xFF9A9A9A;
	public static final int DIM = 0xFF606060;

	private static final ResourceLocation BACKGROUND = new ResourceLocation("textures/gui/title/background/main.png");
	private static final int PARTICLES = 40;
	private static final float[] PX = new float[PARTICLES];
	private static final float[] PY = new float[PARTICLES];
	private static final float[] PSPEED = new float[PARTICLES];
	private static final int[] PSIZE = new int[PARTICLES];
	private static final long START = System.currentTimeMillis();

	private static GuiScreen lastScreen = null;
	private static long openTime = 0L;
	private static final Map<GuiButton, Float> anims = new HashMap<GuiButton, Float>();

	static {
		for (int i = 0; i < PARTICLES; ++i) {
			PX[i] = frac(i * 0.618034F);
			PY[i] = frac(i * 2.7852F);
			PSPEED[i] = 0.012F + (i % 5) * 0.006F;
			PSIZE[i] = i % 3 == 0 ? 2 : 1;
		}
	}

	private static float frac(float v) {
		return v - (float) Math.floor(v);
	}

	public static boolean isThemed(GuiButton b) {
		Class<?> c = b.getClass();
		return c == GuiButton.class || c == GuiOptionSlider.class || c == GuiOptionButton.class
				|| c == GuiListButton.class || b instanceof GuiCustomizeSkin.ButtonPart;
	}

	public static void drawAny(GuiButton b, Minecraft mc, int mouseX, int mouseY) {
		if (mc.theWorld == null && isThemed(b)) {
			drawButton(b, mc, mouseX, mouseY);
		} else {
			b.drawButton(mc, mouseX, mouseY);
		}
	}

	public static void drawBackground(GuiScreen s) {
		long now = System.currentTimeMillis();
		if (s != lastScreen) {
			lastScreen = s;
			openTime = now;
			anims.clear();
		}
		int w = s.width;
		int h = s.height;

		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, 1, 0);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		s.mc.getTextureManager().bindTexture(BACKGROUND);
		Gui.drawModalRectWithCustomSizedTexture(0, 0, 0.0F, 0.0F, w, h, (float) w, (float) h);
		GlStateManager.disableBlend();

		Gui.drawRect(0, 0, w, h, 0xC0000000);

		for (int k = 0; k < 10; ++k) {
			int a = (10 - k) * 6;
			Gui.drawRect(0, h - (k + 1) * 5, w, h - k * 5, a << 24);
			Gui.drawRect(0, k * 5, w, (k + 1) * 5, a << 24);
		}

		float t = (float) (now - START) / 1000.0F;
		for (int i = 0; i < PARTICLES; ++i) {
			float y = frac(PY[i] - t * PSPEED[i]);
			float x = frac(PX[i] + MathHelper.sin(t * 0.4F + i) * 0.01F);
			float twinkle = (MathHelper.sin(t * 1.6F + i * 1.7F) + 1.0F) * 0.5F;
			int a = 25 + (int) (twinkle * 70.0F);
			int px = (int) (x * w);
			int py = (int) (y * h);
			Gui.drawRect(px, py, px + PSIZE[i], py + PSIZE[i], (a << 24) | 0xFFFFFF);
		}

		Gui.drawRect(0, 0, w, 2, 0x66FFFFFF);
		int span = w + 120;
		int sx = (int) ((now / 6L) % span) - 60;
		int x1 = Math.max(0, sx);
		int x2 = Math.min(w, sx + 60);
		if (x2 > x1) {
			Gui.drawRect(x1, 0, x2, 2, WHITE);
		}
	}

	public static void drawFade(GuiScreen s) {
		if (s != lastScreen) {
			return;
		}
		float f = (float) (System.currentTimeMillis() - openTime) / 350.0F;
		if (f < 1.0F) {
			Gui.drawRect(0, 0, s.width, s.height, ((int) ((1.0F - f) * 255.0F)) << 24);
		}
	}

	public static void drawTitle(GuiScreen s, String title, int cx, int y) {
		int w = s.fontRendererObj.getStringWidth(title);
		s.fontRendererObj.drawStringWithShadow(title, cx - w / 2, y, WHITE);
		Gui.drawRect(cx - w / 2 - 16, y + 4, cx - w / 2 - 6, y + 5, 0x66FFFFFF);
		Gui.drawRect(cx + w / 2 + 6, y + 4, cx + w / 2 + 16, y + 5, 0x66FFFFFF);
	}

	public static void drawPanel(int l, int t, int r, int b) {
		Gui.drawRect(l, t, r, b, 0x88000000);
		Gui.drawRect(l, t, r, t + 1, 0x55FFFFFF);
		Gui.drawRect(l, t, l + 2, b, WHITE);
	}

	public static void drawButton(GuiButton b, Minecraft mc, int mouseX, int mouseY) {
		if (!b.visible) {
			return;
		}
		int x = b.xPosition;
		int y = b.yPosition;
		int w = b.width;
		int h = b.height;

		b.hovered = mouseX >= x && mouseY >= y && mouseX < x + w && mouseY < y + h;

		Float cur = anims.get(b);
		float a = cur == null ? 0.0F : cur.floatValue();
		float target = (b.hovered && b.enabled) ? 1.0F : 0.0F;
		a += (target - a) * 0.25F;
		if (Math.abs(target - a) < 0.01F) {
			a = target;
		}
		anims.put(b, Float.valueOf(a));

		Gui.drawRect(x, y, x + w, y + h, 0x77000000);
		Gui.drawRect(x, y, x + w, y + 1, 0x33FFFFFF);
		Gui.drawRect(x, y + h - 1, x + w, y + h, 0x33FFFFFF);

		int fill = (int) (a * 0x30);
		if (fill > 0) {
			Gui.drawRect(x, y, x + w, y + h, (fill << 24) | 0xFFFFFF);
		}
		int bar = (int) (a * 255.0F);
		if (bar > 0) {
			Gui.drawRect(x, y, x + 2, y + h, (bar << 24) | 0xFFFFFF);
		}

		if (b instanceof GuiOptionSlider) {
			float sv = ((GuiOptionSlider) b).sliderValue;
			Gui.drawRect(x + 2, y + h - 3, x + 2 + (int) (sv * (w - 4)), y + h - 1, 0xAAFFFFFF);
		}

		int color;
		if (!b.enabled) {
			color = DIM;
		} else if (b.hovered) {
			color = WHITE;
		} else {
			color = LIGHT;
		}
		int tw = mc.fontRendererObj.getStringWidth(b.displayString);
		mc.fontRendererObj.drawStringWithShadow(b.displayString, x + (w - tw) / 2 + (int) (a * 1.0F), y + (h - 8) / 2,
				color);

		b.mouseDragged(mc, mouseX, mouseY);

		if (b.hovered && b.enabled) {
			Mouse.showCursor(EnumCursorType.HAND);
		}
	}
}