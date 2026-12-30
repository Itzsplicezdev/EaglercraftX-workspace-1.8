package hylex;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;

public final class ModTickEvents {

	private ModTickEvents() {
	}

	public static class ServerTick extends ModEvent {
		public final MinecraftServer server;
		public final boolean end;

		public ServerTick(MinecraftServer server, boolean end) {
			this.server = server;
			this.end = end;
		}
	}

	public static class WorldTick extends ModEvent {
		public final WorldServer world;
		public final boolean end;

		public WorldTick(WorldServer world, boolean end) {
			this.world = world;
			this.end = end;
		}
	}

	public static class PlayerTick extends ModEvent {
		public final EntityPlayerMP player;

		public PlayerTick(EntityPlayerMP player) {
			this.player = player;
		}
	}
}
