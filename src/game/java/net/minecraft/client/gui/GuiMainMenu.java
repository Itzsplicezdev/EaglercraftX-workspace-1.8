package net.minecraft.client.gui;

import static net.lax1dude.eaglercraft.v1_8.opengl.RealOpenGLEnums.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Date;

import net.lax1dude.eaglercraft.v1_8.EagRuntime;
import net.lax1dude.eaglercraft.v1_8.EagUtils;
import net.lax1dude.eaglercraft.v1_8.EaglerInputStream;
import net.lax1dude.eaglercraft.v1_8.EaglercraftRandom;
import net.lax1dude.eaglercraft.v1_8.EaglercraftVersion;
import net.lax1dude.eaglercraft.v1_8.Mouse;

import net.lax1dude.eaglercraft.v1_8.crypto.SHA1Digest;
import net.lax1dude.eaglercraft.v1_8.internal.EnumCursorType;
import net.lax1dude.eaglercraft.v1_8.log4j.LogManager;
import net.lax1dude.eaglercraft.v1_8.log4j.Logger;
import net.lax1dude.eaglercraft.v1_8.opengl.EaglercraftGPU;
import net.lax1dude.eaglercraft.v1_8.opengl.GlStateManager;
import net.lax1dude.eaglercraft.v1_8.opengl.WorldRenderer;
import net.lax1dude.eaglercraft.v1_8.profile.EaglerProfile;
import net.lax1dude.eaglercraft.v1_8.profile.GuiScreenEditProfile;
import net.lax1dude.eaglercraft.v1_8.sp.SingleplayerServerController;
import net.lax1dude.eaglercraft.v1_8.sp.gui.GuiScreenDemoPlayWorldSelection;
import net.lax1dude.eaglercraft.v1_8.sp.gui.GuiScreenIntegratedServerBusy;
import net.lax1dude.eaglercraft.v1_8.sp.gui.GuiScreenIntegratedServerStartup;
import net.lax1dude.eaglercraft.v1_8.update.GuiUpdateCheckerOverlay;
import net.lax1dude.eaglercraft.v1_8.update.GuiUpdateVersionSlot;
import net.lax1dude.eaglercraft.v1_8.update.UpdateCertificate;
import net.lax1dude.eaglercraft.v1_8.update.UpdateService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.storage.ISaveFormat;

/**+
 * This portion of EaglercraftX contains deobfuscated Minecraft 1.8 source code.
 * 
 * Minecraft 1.8.8 bytecode is (c) 2015 Mojang AB. "Do not distribute!"
 * Mod Coder Pack v9.18 deobfuscation configs are (c) Copyright by the MCP Team
 * 
 * EaglercraftX 1.8 patch files (c) 2022-2025 lax1dude, ayunami2000. All Rights Reserved.
 * 
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED.
 * IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT,
 * INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT
 * NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR
 * PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY,
 * WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 * 
 */
public class GuiMainMenu extends GuiScreen implements GuiYesNoCallback {
	private static final Logger logger = LogManager.getLogger();
	private static final EaglercraftRandom RANDOM = new EaglercraftRandom();

	private static final int ID_OPTIONS = 0;
	private static final int ID_SINGLEPLAYER = 1;
	private static final int ID_MULTIPLAYER = 2;
	private static final int ID_MODS = 3;
	private static final int ID_PLAYER = 4;
	private static final int ID_LANGUAGE = 5;
	private static final int ID_DEMO_PLAY = 11;
	private static final int ID_DEMO_RESET = 12;
	private static final int ID_FORK = 14;
	private static final int ID_DOWNLOAD = 15;
	private static final int ID_MARKETPLACE = 16;

	private static final int ACCENT_RGB = 0xFFFFFF;
	private static final int ACCENT_ARGB = 0xFFFFFFFF;

	private static final int BIG_W = 90;
	private static final int BIG_H = 52;
	private static final int BIG_GAP = 8;
	private static final int SMALL_W = 72;
	private static final int SMALL_H = 16;
	private static final int SMALL_GAP = 6;

	private static final String BUILD_NAME = "u2";
	private static final String BUILD_AUTHOR = "Itzsplicez";

	private static final int PARTICLE_COUNT = 90;

	private static long menuOpenTime = System.currentTimeMillis();

	private float updateCounter;
	private boolean isDefault;
	private static final int lendef = 5987;
	private static final byte[] sha1def = new byte[] { -107, 77, 108, 49, 11, -100, -8, -119, -1, -100, -85, -55, 18,
			-69, -107, 113, -93, -101, -79, 32 };
	private GuiButton buttonResetDemo;
	private int panoramaTimer;
	private static DynamicTexture viewportTexture = null;
	private boolean field_175375_v = true;
	private static final ResourceLocation minecraftTitleTextures = new ResourceLocation(
			"textures/gui/title/minecraft.png");
	private static final ResourceLocation minecraftTitleBlurFlag = new ResourceLocation(
			"textures/gui/title/background/enable_blur.txt");
	private static final ResourceLocation eaglerGuiTextures = new ResourceLocation("eagler:gui/eagler_gui.png");
	private static final ResourceLocation mainOverlayTexture = new ResourceLocation(
			"textures/gui/title/background/main.png");
	private static final ResourceLocation pfpTexture = new ResourceLocation(
			"textures/gui/title/background/pfp.png");
	private static final ResourceLocation[] titlePanoramaPaths = new ResourceLocation[] {
			new ResourceLocation("textures/gui/title/background/panorama_0.png"),
			new ResourceLocation("textures/gui/title/background/panorama_1.png"),
			new ResourceLocation("textures/gui/title/background/panorama_2.png"),
			new ResourceLocation("textures/gui/title/background/panorama_3.png"),
			new ResourceLocation("textures/gui/title/background/panorama_4.png"),
			new ResourceLocation("textures/gui/title/background/panorama_5.png") };
	private static ResourceLocation backgroundTexture = null;
	private GuiUpdateCheckerOverlay updateCheckerOverlay;
	private GuiButton downloadOfflineButton;
	private boolean enableBlur = true;
	private boolean shouldReload = false;

	private int logoY = 0;
	private int panelX0 = 0;
	private int panelY0 = 0;
	private int panelX1 = 0;
	private int panelY1 = 0;

	private final float[] particleX = new float[PARTICLE_COUNT];
	private final float[] particleY = new float[PARTICLE_COUNT];
	private final float[] particleSpeed = new float[PARTICLE_COUNT];
	private final float[] particlePhase = new float[PARTICLE_COUNT];
	private final int[] particleSize = new int[PARTICLE_COUNT];

	private static GuiMainMenu instance = null;

	private static class MenuButton extends GuiButton {
		private float anim = 0.0F;
		private final int index;
		private final boolean big;
		private final String sub;

		public MenuButton(int id, int x, int y, int w, int h, String text, String sub, int index, boolean big) {
			super(id, x, y, w, h, text);
			this.index = index;
			this.big = big;
			this.sub = sub;
		}

		public void drawButton(Minecraft mc, int mouseX, int mouseY) {
			if (!this.visible) {
				return;
			}
			this.hovered = mouseX >= this.xPosition && mouseY >= this.yPosition
					&& mouseX < this.xPosition + this.width && mouseY < this.yPosition + this.height;

			float target = (this.hovered && this.enabled) ? 1.0F : 0.0F;
			this.anim += (target - this.anim) * 0.22F;
			if (Math.abs(target - this.anim) < 0.01F) {
				this.anim = target;
			}

			float rise = (float) (System.currentTimeMillis() - menuOpenTime - 250L - this.index * 80L) / 450.0F;
			rise = Math.max(0.0F, Math.min(1.0F, rise));
			float inv = 1.0F - rise;
			float ease = 1.0F - inv * inv * inv;
			int fade = (int) (ease * 255.0F);
			if (fade <= 4) {
				return;
			}

			int x0 = this.xPosition;
			int y0 = this.yPosition + (int) (inv * 18.0F);
			int x1 = x0 + this.width;
			int y1 = y0 + this.height;

			int baseA = (int) (ease * (this.big ? 0x78 : 0x5A));
			drawRect(x0, y0, x1, y1, baseA << 24);
			int glowA = (int) (this.anim * ease * 0x34);
			if (glowA > 0) {
				drawRect(x0, y0, x1, y1, (glowA << 24) | ACCENT_RGB);
			}
			drawRect(x0, y0, x1, y0 + 1, ((int) (ease * 0x40) << 24) | 0xFFFFFF);
			int half = (int) (this.anim * (this.width / 2));
			if (half > 0) {
				int mid = x0 + this.width / 2;
				drawRect(mid - half, y1 - 2, mid + half, y1, (fade << 24) | ACCENT_RGB);
			}

			int rgb;
			if (!this.enabled) {
				rgb = 0x606060;
			} else if (this.hovered) {
				rgb = 0xFFFFFF;
			} else {
				rgb = 0xC8C8C8;
			}

			if (this.big) {
				GlStateManager.pushMatrix();
				GlStateManager.translate((float) (x0 + 8), (float) (y0 + 7), 0.0F);
				GlStateManager.scale(0.75F, 0.75F, 0.75F);
				String num = "0" + (this.index + 1);
				mc.fontRendererObj.drawStringWithShadow(num, 0, 0,
						(fade << 24) | (this.enabled ? ACCENT_RGB : 0x606060));
				GlStateManager.popMatrix();

				int tx = x0 + 8 + (int) (this.anim * 3.0F);
				mc.fontRendererObj.drawStringWithShadow(this.displayString, tx, y0 + 26, (fade << 24) | rgb);
				if (this.sub != null) {
					GlStateManager.pushMatrix();
					GlStateManager.translate((float) tx, (float) (y0 + 38), 0.0F);
					GlStateManager.scale(0.75F, 0.75F, 0.75F);
					mc.fontRendererObj.drawStringWithShadow(this.sub, 0, 0,
							((int) (fade * 0.7F) << 24) | 0x9A9A9A);
					GlStateManager.popMatrix();
				}
			} else {
				int tw = mc.fontRendererObj.getStringWidth(this.displayString);
				int tx = x0 + (this.width - tw) / 2;
				int ty = y0 + (this.height - 8) / 2;
				mc.fontRendererObj.drawStringWithShadow(this.displayString, tx, ty, (fade << 24) | rgb);
			}

			if (this.hovered && this.enabled) {
				Mouse.showCursor(EnumCursorType.HAND);
			}
		}
	}

	public GuiMainMenu() {
		instance = this;
		MenuMusic.allow();
		menuOpenTime = System.currentTimeMillis();
		updateCheckerOverlay = new GuiUpdateCheckerOverlay(false, this);

		this.updateCounter = RANDOM.nextFloat();

		for (int i = 0; i < PARTICLE_COUNT; ++i) {
			this.particleX[i] = RANDOM.nextFloat();
			this.particleY[i] = RANDOM.nextFloat();
			this.particleSpeed[i] = 0.0008F + RANDOM.nextFloat() * 0.0022F;
			this.particlePhase[i] = RANDOM.nextFloat() * 6.2831F;
			this.particleSize[i] = RANDOM.nextInt(4) == 0 ? 2 : 1;
		}

		reloadResourceFlags();
	}

	private void reloadResourceFlags() {
		if (Minecraft.getMinecraft().isDemo()) {
			this.isDefault = false;
		} else {
			if (!EagRuntime.getConfiguration().isEnableMinceraft()) {
				this.isDefault = false;
			} else {
				try {
					byte[] bytes = EaglerInputStream.inputStreamToBytesQuiet(Minecraft.getMinecraft()
							.getResourceManager().getResource(minecraftTitleTextures).getInputStream());
					if (bytes != null && bytes.length == lendef) {
						SHA1Digest sha1 = new SHA1Digest();
						byte[] sha1out = new byte[20];
						sha1.update(bytes, 0, bytes.length);
						sha1.doFinal(sha1out, 0);
						this.isDefault = Arrays.equals(sha1out, sha1def);
					} else {
						this.isDefault = false;
					}
				} catch (IOException e) {
					this.isDefault = false;
				}
			}
		}

		this.enableBlur = true;

		try {
			byte[] bytes = EaglerInputStream.inputStreamToBytesQuiet(
					Minecraft.getMinecraft().getResourceManager().getResource(minecraftTitleBlurFlag).getInputStream());
			if (bytes != null) {
				String[] blurCfg = EagUtils.linesArray(new String(bytes, StandardCharsets.UTF_8));
				for (int i = 0; i < blurCfg.length; ++i) {
					String s = blurCfg[i];
					if (s.startsWith("enable_blur=")) {
						s = s.substring(12).trim();
						this.enableBlur = s.equals("1") || s.equals("true");
						break;
					}
				}
			}
		} catch (IOException e) {
			;
		}
	}

	public static void doResourceReloadHack() {
		if (instance != null) {
			instance.shouldReload = true;
		}
	}

	public void updateScreen() {
		MenuMusic.play(this.mc);
		++this.panoramaTimer;
		for (int i = 0; i < PARTICLE_COUNT; ++i) {
			this.particleY[i] -= this.particleSpeed[i];
			if (this.particleY[i] < -0.02F) {
				this.particleY[i] = 1.02F;
				this.particleX[i] = RANDOM.nextFloat();
			}
		}
		if (downloadOfflineButton != null) {
			downloadOfflineButton.enabled = !UpdateService.shouldDisableDownloadButton();
		}
		if (shouldReload) {
			reloadResourceFlags();
			shouldReload = false;
		}
	}

	public boolean doesGuiPauseGame() {
		return false;
	}

	protected void keyTyped(char parChar1, int parInt1) {
	}

	public void initGui() {
		if (viewportTexture == null) {
			viewportTexture = new DynamicTexture(256, 256);
			backgroundTexture = this.mc.getTextureManager().getDynamicTextureLocation("background", viewportTexture);
		}
		this.updateCheckerOverlay.setResolution(mc, width, height);

		boolean demo = this.mc.isDemo();

		boolean showFork = !demo && EaglercraftVersion.mainMenuEnableGithubButton;
		boolean showDownload = !demo && !showFork && EagRuntime.getConfiguration().isEnableDownloadOfflineButton()
				&& (EagRuntime.getConfiguration().getDownloadOfflineButtonLink() != null
						|| (!EagRuntime.isOfflineDownloadURL() && UpdateService.supported()
								&& UpdateService.getClientSignatureData() != null));

		int cx = this.width / 2;
		this.logoY = Math.max(24, this.height / 8);

		int bigCount = demo ? 2 : 4;
		int smallCount = 3 + (showFork || showDownload ? 1 : 0);

		int bigTotal = bigCount * BIG_W + (bigCount - 1) * BIG_GAP;
		int smallTotal = smallCount * SMALL_W + (smallCount - 1) * SMALL_GAP;

		int bigY = this.logoY + 84;
		int smallY = bigY + BIG_H + 10;

		int idx = 0;
		int bx = cx - bigTotal / 2;

		if (demo) {
			this.buttonList.add(new MenuButton(ID_DEMO_PLAY, bx, bigY, BIG_W, BIG_H, I18n.format("menu.playdemo"),
					"Try it for free", idx++, true));
			bx += BIG_W + BIG_GAP;
			this.buttonList.add(this.buttonResetDemo = new MenuButton(ID_DEMO_RESET, bx, bigY, BIG_W, BIG_H,
					I18n.format("menu.resetdemo"), "Wipe the world", idx++, true));
			this.buttonResetDemo.enabled = this.mc.gameSettings.hasCreatedDemoWorld;
		} else {
			this.buttonList.add(new MenuButton(ID_SINGLEPLAYER, bx, bigY, BIG_W, BIG_H, "Singleplayer",
					"Play offline", idx++, true));
			bx += BIG_W + BIG_GAP;
			this.buttonList.add(new MenuButton(ID_MARKETPLACE, bx, bigY, BIG_W, BIG_H, "Marketplace",
					"Get mods", idx++, true));
			bx += BIG_W + BIG_GAP;
			this.buttonList.add(new MenuButton(ID_MULTIPLAYER, bx, bigY, BIG_W, BIG_H, "Multiplayer",
					"Join servers", idx++, true));
			bx += BIG_W + BIG_GAP;
			this.buttonList.add(new MenuButton(ID_MODS, bx, bigY, BIG_W, BIG_H, "Mods", "Extra content", idx++,
					true));
		}

		int sx = cx - smallTotal / 2;
		this.buttonList.add(new MenuButton(ID_OPTIONS, sx, smallY, SMALL_W, SMALL_H, "Options", null, idx++, false));
		sx += SMALL_W + SMALL_GAP;
		this.buttonList.add(new MenuButton(ID_PLAYER, sx, smallY, SMALL_W, SMALL_H, "Player", null, idx++, false));
		sx += SMALL_W + SMALL_GAP;
		this.buttonList.add(
				new MenuButton(ID_LANGUAGE, sx, smallY, SMALL_W, SMALL_H, "Language", null, idx++, false));
		sx += SMALL_W + SMALL_GAP;

		this.downloadOfflineButton = null;
		if (showFork) {
			this.buttonList.add(new MenuButton(ID_FORK, sx, smallY, SMALL_W, SMALL_H,
					I18n.format("menu.forkOnGitlab"), null, idx++, false));
		} else if (showDownload) {
			this.buttonList.add(this.downloadOfflineButton = new MenuButton(ID_DOWNLOAD, sx, smallY, SMALL_W,
					SMALL_H, I18n.format("update.downloadOffline"), null, idx++, false));
			this.downloadOfflineButton.enabled = !UpdateService.shouldDisableDownloadButton();
		}

		int panelW = Math.max(bigTotal, smallTotal) + 24;
		this.panelX0 = cx - panelW / 2;
		this.panelX1 = cx + panelW / 2;
		this.panelY0 = bigY - 12;
		this.panelY1 = smallY + SMALL_H + 12;

		this.mc.func_181537_a(false);
	}

	protected void actionPerformed(GuiButton parGuiButton) {
		if (parGuiButton.id == ID_OPTIONS) {
			this.mc.displayGuiScreen(new GuiOptions(this, this.mc.gameSettings));
		}

		if (parGuiButton.id == ID_LANGUAGE) {
			this.mc.displayGuiScreen(new GuiLanguage(this, this.mc.gameSettings, this.mc.getLanguageManager()));
		}

		if (parGuiButton.id == ID_SINGLEPLAYER) {
			this.mc.displayGuiScreen(new GuiScreenIntegratedServerStartup(this));
		}

		if (parGuiButton.id == ID_MULTIPLAYER) {
			this.mc.displayGuiScreen(new GuiMultiplayer(this));
		}

		if (parGuiButton.id == ID_MODS) {
			this.mc.displayGuiScreen(new GuiMods(this));
		}

		if (parGuiButton.id == ID_PLAYER) {
			this.mc.displayGuiScreen(new GuiScreenEditProfile(this));
		}

		if (parGuiButton.id == ID_FORK) {
			EagRuntime.openLink(EaglercraftVersion.projectForkURL);
		}

		if (parGuiButton.id == ID_MARKETPLACE) {
			EagRuntime.openLink("https://hylex.space");
		}

		if (parGuiButton.id == ID_DEMO_PLAY) {
			this.mc.displayGuiScreen(new GuiScreenDemoPlayWorldSelection(this));
		}

		if (parGuiButton.id == ID_DEMO_RESET) {
			GuiYesNo guiyesno = GuiSelectWorld.func_152129_a(this, "Demo World", 12);
			this.mc.displayGuiScreen(guiyesno);
		}

		if (parGuiButton.id == ID_DOWNLOAD) {
			if (EagRuntime.getConfiguration().isEnableDownloadOfflineButton()) {
				String link = EagRuntime.getConfiguration().getDownloadOfflineButtonLink();
				if (link != null) {
					EagRuntime.openLink(link);
				} else {
					UpdateService.quine();
				}
			}
		}
	}

	public void confirmClicked(boolean flag, int i) {
		if (flag && i == 12) {
			this.mc.gameSettings.hasCreatedDemoWorld = false;
			this.mc.gameSettings.saveOptions();
			ISaveFormat isaveformat = this.mc.getSaveLoader();
			isaveformat.deleteWorldDirectory("Demo World");
			this.mc.displayGuiScreen(new GuiScreenIntegratedServerBusy(this, "singleplayer.busy.deleting",
					"singleplayer.failed.deleting", SingleplayerServerController::isReady));
		} else {
			this.mc.displayGuiScreen(this);
		}
	}

	private void drawPanorama(int parInt1, int parInt2, float parFloat1) {
		Tessellator tessellator = Tessellator.getInstance();
		WorldRenderer worldrenderer = tessellator.getWorldRenderer();
		GlStateManager.matrixMode(GL_PROJECTION);
		GlStateManager.pushMatrix();
		GlStateManager.loadIdentity();
		if (enableBlur) {
			GlStateManager.gluPerspective(120.0F, 1.0F, 0.05F, 10.0F);
		} else {
			GlStateManager.gluPerspective(85.0F, (float) width / (float) height, 0.05F, 10.0F);
		}
		GlStateManager.matrixMode(GL_MODELVIEW);
		GlStateManager.pushMatrix();
		GlStateManager.loadIdentity();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.rotate(180.0F, 1.0F, 0.0F, 0.0F);
		if (enableBlur) {
			GlStateManager.rotate(90.0F, 0.0F, 0.0F, 1.0F);
		}
		GlStateManager.enableBlend();
		GlStateManager.disableAlpha();
		GlStateManager.disableCull();
		GlStateManager.depthMask(false);
		GlStateManager.tryBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, 1, 0);
		byte b0 = enableBlur ? (byte) 8 : (byte) 1;

		for (int i = 0; i < b0 * b0; ++i) {
			GlStateManager.pushMatrix();
			float f = ((float) (i % b0) / (float) b0 - 0.5F) / 64.0F;
			float f1 = ((float) (i / b0) / (float) b0 - 0.5F) / 64.0F;
			float f2 = 0.0F;
			GlStateManager.translate(f, f1, f2);
			GlStateManager.rotate(MathHelper.sin(((float) this.panoramaTimer + parFloat1) / 400.0F) * 25.0F + 20.0F,
					1.0F, 0.0F, 0.0F);
			GlStateManager.rotate(-((float) this.panoramaTimer + parFloat1) * 0.1F, 0.0F, 1.0F, 0.0F);

			for (int j = 0; j < 6; ++j) {
				GlStateManager.pushMatrix();
				if (j == 1) {
					GlStateManager.rotate(90.0F, 0.0F, 1.0F, 0.0F);
				}

				if (j == 2) {
					GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
				}

				if (j == 3) {
					GlStateManager.rotate(-90.0F, 0.0F, 1.0F, 0.0F);
				}

				if (j == 4) {
					GlStateManager.rotate(90.0F, 1.0F, 0.0F, 0.0F);
				}

				if (j == 5) {
					GlStateManager.rotate(-90.0F, 1.0F, 0.0F, 0.0F);
				}

				this.mc.getTextureManager().bindTexture(titlePanoramaPaths[j]);
				worldrenderer.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
				int k = 255 / (i + 1);
				float f3 = 0.0F;
				worldrenderer.pos(-1.0D, -1.0D, 1.0D).tex(0.0D, 0.0D).color(255, 255, 255, k).endVertex();
				worldrenderer.pos(1.0D, -1.0D, 1.0D).tex(1.0D, 0.0D).color(255, 255, 255, k).endVertex();
				worldrenderer.pos(1.0D, 1.0D, 1.0D).tex(1.0D, 1.0D).color(255, 255, 255, k).endVertex();
				worldrenderer.pos(-1.0D, 1.0D, 1.0D).tex(0.0D, 1.0D).color(255, 255, 255, k).endVertex();
				tessellator.draw();
				GlStateManager.popMatrix();
			}

			GlStateManager.popMatrix();
			GlStateManager.colorMask(true, true, true, false);
		}

		worldrenderer.setTranslation(0.0D, 0.0D, 0.0D);
		GlStateManager.colorMask(true, true, true, true);
		GlStateManager.matrixMode(GL_PROJECTION);
		GlStateManager.popMatrix();
		GlStateManager.matrixMode(GL_MODELVIEW);
		GlStateManager.popMatrix();
		GlStateManager.depthMask(true);
		GlStateManager.enableCull();
		GlStateManager.enableDepth();
	}

	private void rotateAndBlurSkybox(float parFloat1) {
		this.mc.getTextureManager().bindTexture(backgroundTexture);
		EaglercraftGPU.glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
		EaglercraftGPU.glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
		EaglercraftGPU.glCopyTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, 0, 0, 256, 256);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, 1, 0);
		GlStateManager.colorMask(true, true, true, false);
		Tessellator tessellator = Tessellator.getInstance();
		WorldRenderer worldrenderer = tessellator.getWorldRenderer();
		worldrenderer.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
		GlStateManager.disableAlpha();
		byte b0 = 3;

		for (int i = 0; i < b0; ++i) {
			float f = 1.0F / (float) (i + 1);
			int j = this.width;
			int k = this.height;
			float f1 = (float) (i - b0 / 2) / 256.0F;
			worldrenderer.pos((double) j, (double) k, (double) this.zLevel).tex((double) (0.0F + f1), 1.0D)
					.color(1.0F, 1.0F, 1.0F, f).endVertex();
			worldrenderer.pos((double) j, 0.0D, (double) this.zLevel).tex((double) (1.0F + f1), 1.0D)
					.color(1.0F, 1.0F, 1.0F, f).endVertex();
			worldrenderer.pos(0.0D, 0.0D, (double) this.zLevel).tex((double) (1.0F + f1), 0.0D)
					.color(1.0F, 1.0F, 1.0F, f).endVertex();
			worldrenderer.pos(0.0D, (double) k, (double) this.zLevel).tex((double) (0.0F + f1), 0.0D)
					.color(1.0F, 1.0F, 1.0F, f).endVertex();
		}

		tessellator.draw();
		GlStateManager.enableAlpha();
		GlStateManager.colorMask(true, true, true, true);
	}

	private void renderSkybox(int parInt1, int parInt2, float parFloat1) {
		GlStateManager.viewport(0, 0, 256, 256);
		this.drawPanorama(parInt1, parInt2, parFloat1);
		this.rotateAndBlurSkybox(parFloat1);
		this.rotateAndBlurSkybox(parFloat1);
		this.rotateAndBlurSkybox(parFloat1);
		this.rotateAndBlurSkybox(parFloat1);
		this.rotateAndBlurSkybox(parFloat1);
		this.rotateAndBlurSkybox(parFloat1);
		this.rotateAndBlurSkybox(parFloat1);
		GlStateManager.viewport(0, 0, this.mc.displayWidth, this.mc.displayHeight);
		float f = this.width > this.height ? 120.0F / (float) this.width : 120.0F / (float) this.height;
		float f1 = (float) this.height * f / 256.0F;
		float f2 = (float) this.width * f / 256.0F;
		int i = this.width;
		int j = this.height;
		Tessellator tessellator = Tessellator.getInstance();
		WorldRenderer worldrenderer = tessellator.getWorldRenderer();
		worldrenderer.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
		worldrenderer.pos(0.0D, (double) j, (double) this.zLevel).tex((double) (0.5F - f1), (double) (0.5F + f2))
				.color(1.0F, 1.0F, 1.0F, 1.0F).endVertex();
		worldrenderer.pos((double) i, (double) j, (double) this.zLevel).tex((double) (0.5F - f1), (double) (0.5F - f2))
				.color(1.0F, 1.0F, 1.0F, 1.0F).endVertex();
		worldrenderer.pos((double) i, 0.0D, (double) this.zLevel).tex((double) (0.5F + f1), (double) (0.5F - f2))
				.color(1.0F, 1.0F, 1.0F, 1.0F).endVertex();
		worldrenderer.pos(0.0D, 0.0D, (double) this.zLevel).tex((double) (0.5F + f1), (double) (0.5F + f2))
				.color(1.0F, 1.0F, 1.0F, 1.0F).endVertex();
		tessellator.draw();
	}

	private void drawMainOverlay() {
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, 1, 0);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		this.mc.getTextureManager().bindTexture(mainOverlayTexture);
		Gui.drawModalRectWithCustomSizedTexture(0, 0, 0.0F, 0.0F, this.width, this.height, (float) this.width,
				(float) this.height);
		GlStateManager.disableBlend();
	}

	private void drawSmallString(String text, int x, int y, int color) {
		GlStateManager.pushMatrix();
		GlStateManager.translate((float) x, (float) y, 0.0F);
		GlStateManager.scale(0.75F, 0.75F, 0.75F);
		this.fontRendererObj.drawStringWithShadow(text, 0, 0, color);
		GlStateManager.popMatrix();
	}

	private int smallWidth(String text) {
		return this.fontRendererObj.getStringWidth(text) * 3 / 4;
	}

	private void drawPfp(int x, int y, int size) {
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, 1, 0);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		this.mc.getTextureManager().bindTexture(pfpTexture);
		Gui.drawModalRectWithCustomSizedTexture(x, y, 0.0F, 0.0F, size, size, (float) size, (float) size);
		GlStateManager.disableBlend();
	}

	private void drawEmbers() {
		long now = System.currentTimeMillis();
		for (int i = 0; i < PARTICLE_COUNT; ++i) {
			float sway = MathHelper.sin((float) (now % 100000L) / 900.0F + this.particlePhase[i]) * 6.0F;
			int px = (int) (this.particleX[i] * this.width + sway);
			int py = (int) (this.particleY[i] * this.height);
			float twinkle = (MathHelper.sin((float) (now % 100000L) / 450.0F + i * 1.7F) + 1.0F) * 0.5F;
			int a = 20 + (int) (twinkle * 90.0F);
			int s = this.particleSize[i];
			drawRect(px, py, px + s, py + s, (a << 24) | ACCENT_RGB);
		}
	}

	private void drawAtmosphere() {
		long now = System.currentTimeMillis();
		int scanY = (int) ((now / 25L) % (long) (this.height + 40)) - 20;
		this.drawGradientRect(0, scanY - 10, this.width, scanY, 0x00FFFFFF, 0x10FFFFFF);
		drawRect(0, scanY, this.width, scanY + 1, 0x18FFFFFF);
		this.drawGradientRect(0, scanY + 1, this.width, scanY + 11, 0x10FFFFFF, 0x00FFFFFF);

		this.drawGradientRect(0, 0, this.width, 40, 0xA0000000, 0x00000000);
		this.drawGradientRect(0, this.height - 70, this.width, this.height, 0x00000000, 0xA0000000);
	}

	private void bracket(int x, int y, int dx, int dy, int len, int color) {
		drawRect(Math.min(x, x + dx * len), y, Math.max(x, x + dx * len), y + 1, color);
		drawRect(x, Math.min(y, y + dy * len), x + 1, Math.max(y, y + dy * len), color);
	}

	private void drawDockPanel() {
		long now = System.currentTimeMillis();
		float open = (float) (now - menuOpenTime - 100L) / 500.0F;
		open = Math.max(0.0F, Math.min(1.0F, open));
		float ease = 1.0F - (1.0F - open) * (1.0F - open);

		int pa = (int) (ease * 0x70);
		drawRect(this.panelX0, this.panelY0, this.panelX1, this.panelY1, pa << 24);
		this.drawGradientRect(this.panelX0, this.panelY0, this.panelX1, this.panelY0 + 14,
				((int) (ease * 0x20) << 24) | 0xFFFFFF, 0x00FFFFFF);

		float pulse = (MathHelper.sin((float) (now % 100000L) / 650.0F) + 1.0F) * 0.5F;
		int ba = (int) (ease * (0x90 + (int) (pulse * 0x6F)));
		int c = (ba << 24) | ACCENT_RGB;
		int len = 10;
		bracket(this.panelX0, this.panelY0, 1, 1, len, c);
		bracket(this.panelX1 - 1, this.panelY0, -1, 1, len, c);
		bracket(this.panelX0, this.panelY1 - 1, 1, -1, len, c);
		bracket(this.panelX1 - 1, this.panelY1 - 1, -1, -1, len, c);
	}

	private void drawProfileChip() {
		long now = System.currentTimeMillis();
		float pulse = (MathHelper.sin((float) (now % 100000L) / 700.0F) + 1.0F) * 0.5F;

		int x = 6;
		int y = 6;
		int pfp = 18;

		String name = EaglerProfile.getName();
		if (name == null || name.isEmpty()) {
			name = "Player";
		}
		int maxName = 80;
		while (name.length() > 1 && this.fontRendererObj.getStringWidth(name) > maxName) {
			name = name.substring(0, name.length() - 1);
		}
		int w = pfp + 10 + Math.max(this.fontRendererObj.getStringWidth(name), smallWidth("online")) + 20;
		int h = pfp + 6;

		drawRect(x, y, x + w, y + h, 0x88000000);
		drawRect(x, y + h - 1, x + w, y + h, 0x55FFFFFF);
		drawRect(x + 3, y + 3, x + 3 + pfp, y + 3 + pfp, ACCENT_ARGB);
		drawPfp(x + 4, y + 4, pfp - 2);

		this.fontRendererObj.drawStringWithShadow(name, x + pfp + 8, y + 3, 0xFFFFFFFF);
		drawSmallString("online", x + pfp + 8, y + 13, 0xFF9A9A9A);

		int da = 0x60 + (int) (pulse * 0x9F);
		int dx = x + w - 10;
		int dy = y + h / 2 - 2;
		drawRect(dx - 1, dy - 1, dx + 5, dy + 5, 0x33FFFFFF);
		drawRect(dx, dy, dx + 4, dy + 4, (da << 24) | 0xFFFFFF);
	}

	private void drawTagline(int cx, int ty) {
		String left = BUILD_NAME;
		String mid = "  \u00B7  ";
		String right = "made by " + BUILD_AUTHOR;
		int wl = this.fontRendererObj.getStringWidth(left);
		int wm = this.fontRendererObj.getStringWidth(mid);
		int wr = this.fontRendererObj.getStringWidth(right);
		int total = wl + wm + wr;
		int tx = cx - total / 2;

		drawRect(tx - 54, ty + 4, tx - 8, ty + 5, 0x55FFFFFF);
		drawRect(tx + total + 8, ty + 4, tx + total + 54, ty + 5, 0x55FFFFFF);

		this.fontRendererObj.drawStringWithShadow(left, tx, ty, ACCENT_ARGB);
		this.fontRendererObj.drawStringWithShadow(mid, tx + wl, ty, 0xFF606060);
		this.fontRendererObj.drawStringWithShadow(right, tx + wl + wm, ty, 0xFFB4B4B4);
	}

	public void drawScreen(int i, int j, float f) {
		GlStateManager.disableAlpha();
		if (enableBlur) {
			this.renderSkybox(i, j, f);
		} else {
			this.drawPanorama(i, j, f);
		}
		GlStateManager.enableAlpha();

		this.drawMainOverlay();

		if (enableBlur) {
			this.drawGradientRect(0, 0, this.width, this.height, -2130706433, 16777215);
			this.drawGradientRect(0, 0, this.width, this.height, 0, Integer.MIN_VALUE);
		}

		this.drawAtmosphere();
		this.drawEmbers();
		this.drawDockPanel();

		int cx = this.width / 2;
		short short1 = 274;
		int k = cx - short1 / 2;

		this.mc.getTextureManager().bindTexture(minecraftTitleTextures);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		boolean minc = (double) this.updateCounter < 1.0E-4D;
		if (this.isDefault) {
			minc = !minc;
		}
		if (minc) {
			this.drawTexturedModalRect(k + 0, logoY + 0, 0, 0, 99, 44);
			this.drawTexturedModalRect(k + 99, logoY + 0, 129, 0, 27, 44);
			this.drawTexturedModalRect(k + 99 + 26, logoY + 0, 126, 0, 3, 44);
			this.drawTexturedModalRect(k + 99 + 26 + 3, logoY + 0, 99, 0, 26, 44);
			this.drawTexturedModalRect(k + 154, logoY + 0, 0, 45, 155, 44);
		} else {
			this.drawTexturedModalRect(k + 0, logoY + 0, 0, 0, 155, 44);
			this.drawTexturedModalRect(k + 155, logoY + 0, 0, 45, 155, 44);
		}

		this.drawTagline(cx, logoY + 52);
		this.drawProfileChip();

		int textX = 4;
		String s = EaglercraftVersion.mainMenuStringA;
		if (this.mc.isDemo()) {
			s += " Demo";
		}
		this.drawString(this.fontRendererObj, s, textX, this.height - 20, -1);
		s = EaglercraftVersion.mainMenuStringB;
		this.drawString(this.fontRendererObj, s, textX, this.height - 10, -1);

		String s1 = EaglercraftVersion.mainMenuStringC;
		this.drawString(this.fontRendererObj, s1, this.width - this.fontRendererObj.getStringWidth(s1) - 2,
				this.height - 20, -1);
		s1 = EaglercraftVersion.mainMenuStringD;
		if (this.mc.isDemo()) {
			s1 = "Copyright Mojang AB. Do not distribute!";
		}
		this.drawString(this.fontRendererObj, s1, this.width - this.fontRendererObj.getStringWidth(s1) - 2,
				this.height - 10, -1);

		if (!this.mc.isDemo() && EagRuntime.getConfiguration().isEnableSignatureBadge()) {
			GlStateManager.pushMatrix();
			GlStateManager.scale(0.75f, 0.75f, 0.75f);
			UpdateCertificate cert = UpdateService.getClientCertificate();
			GlStateManager.scale(0.66667f, 0.66667f, 0.66667f);
			if (cert != null) {
				s1 = I18n.format("update.digitallySigned",
						GuiUpdateVersionSlot.dateFmt.format(new Date(cert.sigTimestamp)));
			} else {
				s1 = I18n.format("update.signatureInvalid");
			}
			int www = this.fontRendererObj.getStringWidth(s1) + 14;
			drawRect((this.width * 2 - www) / 2, 0, (this.width * 2 - www) / 2 + www, 12, 0x33000000);
			GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
			this.drawString(this.fontRendererObj, s1, (this.width * 2 - www) / 2 + 12, 2,
					cert != null ? 0xFFFFFFFF : 0xFFFF5555);
			GlStateManager.scale(0.6f, 0.6f, 0.6f);
			mc.getTextureManager().bindTexture(eaglerGuiTextures);
			drawTexturedModalRect((int) ((this.width * 2 - www) / 2 / 0.6f) + 2, 1, cert != null ? 32 : 16, 0, 16,
					16);
			GlStateManager.popMatrix();
		}

		String lbl = "CREDITS.txt";
		int w = fontRendererObj.getStringWidth(lbl) * 3 / 4;

		if (i >= (this.width - w - 4) && i <= this.width && j >= 0 && j <= 9) {
			Mouse.showCursor(EnumCursorType.HAND);
			drawRect((this.width - w - 4), 0, this.width, 10, 0x55FFFFFF);
		} else {
			drawRect((this.width - w - 4), 0, this.width, 10, 0x55000000);
		}

		GlStateManager.pushMatrix();
		GlStateManager.translate((this.width - w - 2), 2.0f, 0.0f);
		GlStateManager.scale(0.75f, 0.75f, 0.75f);
		drawString(fontRendererObj, lbl, 0, 0, 16777215);
		GlStateManager.popMatrix();

		this.updateCheckerOverlay.drawScreen(i, j, f);
		super.drawScreen(i, j, f);

		float fadeIn = (float) (System.currentTimeMillis() - menuOpenTime) / 600.0F;
		if (fadeIn < 1.0F) {
			int fadeAlpha = (int) ((1.0F - fadeIn) * 255.0F);
			drawRect(0, 0, this.width, this.height, fadeAlpha << 24);
		}
	}

	protected void mouseClicked(int par1, int par2, int par3) {
		if (par3 == 0) {
			String lbl = "CREDITS.txt";
			int w = fontRendererObj.getStringWidth(lbl) * 3 / 4;
			if (par1 >= (this.width - w - 4) && par1 <= this.width && par2 >= 0 && par2 <= 10) {
				String resStr = EagRuntime.getResourceString("/assets/eagler/CREDITS.txt");
				if (resStr != null) {
					EagRuntime.openCreditsPopup(resStr);
				}
				mc.getSoundHandler()
						.playSound(PositionedSoundRecord.create(new ResourceLocation("gui.button.press"), 1.0F));
				return;
			}
		}
		this.updateCheckerOverlay.mouseClicked(par1, par2, par3);
		super.mouseClicked(par1, par2, par3);
	}
}