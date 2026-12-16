package hylex;

import net.minecraft.block.Block;

public final class ModDimension {

	public final String name;
	public final int id;
	public final String displayName;

	public String generator = "overworld";
	public String[] biomes = new String[0];
	public float[] weights = new float[0];
	public int biomeScale = 6;
	public boolean mapFeatures;

	public boolean noSky;
	public boolean surface = true;
	public boolean skyColored = true;
	public boolean sunriseColors = true;
	public boolean waterVaporizes;
	public boolean showFog;
	public float cloudHeight = 128.0F;
	public float ambientLight;
	public float timeAngle = -1.0F;
	public int fogColor = -1;
	public int skyColor = -1;
	public double voidFog = 0.03125D;

	public boolean canRespawn;
	public double coordScale = 1.0D;
	public int platformY = 72;

	public String portalFrame = "glowstone";
	public String portalBlock = "";
	public String[] igniters = new String[0];
	public int returnDim;
	public int portalMinWidth = 2;
	public int portalMinHeight = 3;

	public ModDimensionHooks hooks = new ModDimensionHooks();

	Block frameCache, portalCache;
	boolean frameLooked, portalLooked;

	public ModDimension(String name, int id, String displayName) {
		this.name = name;
		this.id = id;
		this.displayName = displayName;
	}
}