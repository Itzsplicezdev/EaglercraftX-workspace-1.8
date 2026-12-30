package hylex;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

public final class ModParticles {

	public interface Factory {
		EntityFX create(World world, double x, double y, double z, double vx, double vy, double vz);
	}

	private static final String PACKET = "hylex:particle";
	private static final Map<String, Factory> TYPES = new HashMap<String, Factory>();

	private ModParticles() {
	}

	public static void register(String id, Factory factory) {
		if (TYPES.isEmpty()) {
			ModNet.onClient(PACKET, d -> spawn(d.getString("id"), d.getDouble("x"), d.getDouble("y"),
					d.getDouble("z"), d.getDouble("vx"), d.getDouble("vy"), d.getDouble("vz")));
		}
		TYPES.put(id, factory);
	}

	public static void spawn(String id, double x, double y, double z, double vx, double vy, double vz) {
		Minecraft mc = Minecraft.getMinecraft();
		Factory f = TYPES.get(id);
		if (f != null && mc.theWorld != null) {
			mc.effectRenderer.addEffect(f.create(mc.theWorld, x, y, z, vx, vy, vz));
		}
	}

	public static void send(World world, String id, double x, double y, double z, double vx, double vy, double vz) {
		NBTTagCompound d = new NBTTagCompound();
		d.setString("id", id);
		d.setDouble("x", x);
		d.setDouble("y", y);
		d.setDouble("z", z);
		d.setDouble("vx", vx);
		d.setDouble("vy", vy);
		d.setDouble("vz", vz);
		ModNet.sendToWorld(world, PACKET, d);
	}
}
