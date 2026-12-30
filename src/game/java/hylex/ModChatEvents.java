package hylex;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.IChatComponent;

public final class ModChatEvents {

	public static class Chat extends ModEvent {
		public final EntityPlayerMP player;
		public String message;

		public Chat(EntityPlayerMP player, String message) {
			this.player = player;
			this.message = message;
		}

		@Override
		public boolean cancellable() {
			return true;
		}
	}

	public static class Received extends ModEvent {
		public IChatComponent message;
		public final byte type;

		public Received(IChatComponent message, byte type) {
			this.message = message;
			this.type = type;
		}

		@Override
		public boolean cancellable() {
			return true;
		}
	}

	private ModChatEvents() {
	}

	public static String send(EntityPlayerMP player, String message) {
		if (!ModBus.has(Chat.class)) {
			return message;
		}
		Chat e = ModBus.post(new Chat(player, message));
		return e.isCancelled() ? null : e.message;
	}

	public static IChatComponent received(IChatComponent message, byte type) {
		if (!ModBus.has(Received.class)) {
			return message;
		}
		Received e = ModBus.post(new Received(message, type));
		return e.isCancelled() ? null : e.message;
	}
}
