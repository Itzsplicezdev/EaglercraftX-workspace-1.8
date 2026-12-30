package net.minecraft.client.settings;

import net.lax1dude.eaglercraft.v1_8.internal.vfs2.VFile2;
import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntity;

/** Extra performance options. A distance or limit of 0 means unlimited. */
public final class PerfSettings {

	public static int entityDistance = 64;
	public static int tileEntityDistance = 48;
	public static int detailDistance = 64;
	public static int animations = 1;
	public static boolean rain = false;
	public static int particleCap = 1000;
	public static int chunkBuilds = 2;

	/** Set only while a far chunk is being built. */
	public static boolean buildingLowDetail = false;

	static {
		load();
	}

	public static boolean hideEntity(Entity e, Entity viewer) {
		if (entityDistance <= 0 || e == viewer || e instanceof net.minecraft.entity.player.EntityPlayer
				|| e instanceof net.minecraft.entity.boss.EntityDragon
				|| e instanceof net.minecraft.entity.boss.EntityWither) {
			return false;
		}
		return e.getDistanceSqToEntity(viewer) > (double) entityDistance * entityDistance;
	}

	public static double limitTileEntity(TileEntity te) {
		double max = te.getMaxRenderDistanceSquared();
		if (tileEntityDistance <= 0 || te instanceof net.minecraft.tileentity.TileEntityBeacon) {
			return max;
		}
		return Math.min(max, (double) tileEntityDistance * tileEntityDistance);
	}

	private static VFile2 file() {
		return new VFile2("perf_settings.txt");
	}

	private static void load() {
		try {
			VFile2 f = file();
			if (!f.exists()) {
				return;
			}
			for (String line : f.getAllLines()) {
				String[] p = line.split(":");
				if (p.length != 2) {
					continue;
				}
				int v = Integer.parseInt(p[1].trim());
				if (p[0].equals("entity")) entityDistance = v;
				else if (p[0].equals("tile")) tileEntityDistance = v;
				else if (p[0].equals("detail")) detailDistance = v;
				else if (p[0].equals("animations")) animations = v;
				else if (p[0].equals("rain")) rain = v != 0;
				else if (p[0].equals("particles")) particleCap = Math.max(100, v);
				else if (p[0].equals("chunks")) chunkBuilds = v;
			}
		} catch (Throwable t) {
			System.out.println("Could not load performance settings: " + t);
		}
	}

	public static void save() {
		try {
			file().setAllChars("entity:" + entityDistance + "\ntile:" + tileEntityDistance + "\ndetail:" + detailDistance
					+ "\nanimations:" + animations + "\nrain:" + (rain ? 1 : 0) + "\nparticles:" + particleCap
					+ "\nchunks:" + chunkBuilds + "\n");
		} catch (Throwable t) {
			System.out.println("Could not save performance settings: " + t);
		}
	}
}
