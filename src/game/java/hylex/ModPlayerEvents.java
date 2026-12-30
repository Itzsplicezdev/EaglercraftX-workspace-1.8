package hylex;

import net.minecraft.entity.player.EntityPlayerMP;

public final class ModPlayerEvents {

	private ModPlayerEvents() {
	}

	public static class Join extends ModEvent {
		public final EntityPlayerMP player;

		public Join(EntityPlayerMP player) {
			this.player = player;
		}
	}

	public static class Leave extends ModEvent {
		public final EntityPlayerMP player;

		public Leave(EntityPlayerMP player) {
			this.player = player;
		}
	}

	public static class Respawn extends ModEvent {
		public final EntityPlayerMP oldPlayer, player;
		public final boolean fromEnd;

		public Respawn(EntityPlayerMP oldPlayer, EntityPlayerMP player, boolean fromEnd) {
			this.oldPlayer = oldPlayer;
			this.player = player;
			this.fromEnd = fromEnd;
		}
	}

	public static class ChangeDimension extends ModEvent {
		public final EntityPlayerMP player;
		public final int from, to;

		public ChangeDimension(EntityPlayerMP player, int from, int to) {
			this.player = player;
			this.from = from;
			this.to = to;
		}
	}

	public static void join(EntityPlayerMP player) {
		ModBus.post(new Join(player));
	}

	public static void leave(EntityPlayerMP player) {
		ModBus.post(new Leave(player));
	}

	public static void respawn(EntityPlayerMP oldPlayer, EntityPlayerMP player, boolean fromEnd) {
		ModBus.post(new Respawn(oldPlayer, player, fromEnd));
	}
}
