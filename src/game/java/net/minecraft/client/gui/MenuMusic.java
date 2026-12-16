package net.minecraft.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.util.ResourceLocation;

public class MenuMusic {
	private static final ResourceLocation EVENT = new ResourceLocation("u1.menu");
	private static final float VOLUME = 0.6F;
	private static final long RECHECK_DELAY = 2000L;

	private static ISound current = null;
	private static boolean suppressed = false;
	private static long lastStart = 0L;

	private static class Track extends MovingSound {
		Track() {
			super(EVENT);
			this.volume = VOLUME;
			this.pitch = 1.0F;
			this.repeat = true;
			this.attenuationType = ISound.AttenuationType.NONE;
			this.xPosF = 0.0F;
			this.yPosF = 0.0F;
			this.zPosF = 0.0F;
		}

		public void update() {
		}

		public float getVolume() {
			if (Minecraft.getMinecraft().theWorld != null) {
				return 0.0F;
			}
			return super.getVolume();
		}
	}

	public static void allow() {
		suppressed = false;
	}

	public static void play(Minecraft mc) {
		if (suppressed || mc == null || mc.theWorld != null) {
			return;
		}
		long now = System.currentTimeMillis();
		if (current != null && now - lastStart < RECHECK_DELAY) {
			return;
		}
		if (current != null && mc.getSoundHandler().isSoundPlaying(current)) {
			return;
		}
		current = new Track();
		mc.getSoundHandler().playSound(current);
		lastStart = now;
	}

	public static void stop(Minecraft mc) {
		suppressed = true;
		if (current != null && mc != null) {
			mc.getSoundHandler().stopSound(current);
		}
		current = null;
	}
}