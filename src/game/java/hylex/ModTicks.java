package hylex;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;

public final class ModTicks {

	private ModTicks() {
	}

	public static void serverStart(MinecraftServer server) {
		if (ModBus.has(ModTickEvents.ServerTick.class)) {
			ModBus.post(new ModTickEvents.ServerTick(server, false));
		}
	}

	public static void serverEnd(MinecraftServer server) {
		ModScheduler.tick();
		if (ModBus.has(ModTickEvents.ServerTick.class)) {
			ModBus.post(new ModTickEvents.ServerTick(server, true));
		}
	}

	public static void worldStart(WorldServer world) {
		if (ModBus.has(ModTickEvents.WorldTick.class)) {
			ModBus.post(new ModTickEvents.WorldTick(world, false));
		}
	}

	public static void worldEnd(WorldServer world) {
		if (ModBus.has(ModTickEvents.WorldTick.class)) {
			ModBus.post(new ModTickEvents.WorldTick(world, true));
		}
		if (ModBus.has(ModTickEvents.PlayerTick.class)) {
			for (EntityPlayer p : world.playerEntities.toArray(new EntityPlayer[0])) {
				if (p instanceof EntityPlayerMP) {
					ModBus.post(new ModTickEvents.PlayerTick((EntityPlayerMP) p));
				}
			}
		}
	}

	public static void stop() {
		ModScheduler.clear();
	}
}
