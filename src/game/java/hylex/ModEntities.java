package hylex;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import net.lax1dude.eaglercraft.v1_8.minecraft.EntityConstructor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.network.play.server.S0EPacketSpawnObject;

public final class ModEntities {

	public static final int SPAWN_TYPE = 100;

	public static final class Type {
		public final int id, range, frequency;
		public final boolean velocity;

		Type(int id, int range, int frequency, boolean velocity) {
			this.id = id;
			this.range = range;
			this.frequency = frequency;
			this.velocity = velocity;
		}
	}

	private static final Map<Class<?>, Type> TYPES = new HashMap<Class<?>, Type>();

	private ModEntities() {
	}

	public static void register(String name, int numId, Class<? extends Entity> type,
			EntityConstructor<? extends Entity> constructor, int range, int frequency, boolean velocity) {
		if (!TYPES.containsKey(type)) {
			EntityList.registerModEntity(type, constructor, name, numId);
			TYPES.put(type, new Type(numId, range, frequency, velocity));
		}
	}

	public static void renderer(Class<? extends Entity> type, Function<RenderManager, Render<? extends Entity>> factory) {
		RenderManager manager = Minecraft.getMinecraft().getRenderManager();
		manager.registerModRenderer(type, factory.apply(manager));
	}

	public static Type typeOf(Entity entity) {
		return TYPES.get(entity.getClass());
	}

	public static void spawnOnClient(WorldClient world, S0EPacketSpawnObject packet) {
		Entity e = EntityList.createEntityByID(packet.func_149009_m(), world);
		if (e == null) {
			return;
		}
		e.serverPosX = packet.getX();
		e.serverPosY = packet.getY();
		e.serverPosZ = packet.getZ();
		e.setPositionAndRotation(packet.getX() / 32.0D, packet.getY() / 32.0D, packet.getZ() / 32.0D,
				packet.getYaw() * 360 / 256.0F, packet.getPitch() * 360 / 256.0F);
		e.setEntityId(packet.getEntityID());
		world.addEntityToWorld(packet.getEntityID(), e);
		e.setVelocity(packet.getSpeedX() / 8000.0D, packet.getSpeedY() / 8000.0D, packet.getSpeedZ() / 8000.0D);
	}
}
