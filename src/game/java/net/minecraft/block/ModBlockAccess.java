package net.minecraft.block;

import net.minecraft.block.Block;

public final class ModBlockAccess {

	private ModBlockAccess() {
	}

	public static void hardness(Block b, float v) {
		b.setHardness(v);
	}

	public static void resistance(Block b, float v) {
		b.setResistance(v);
	}

	public static void sound(Block b, Block.SoundType s) {
		b.setStepSound(s);
	}

	public static void bounds(Block b, float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
		b.setBlockBounds(minX, minY, minZ, maxX, maxY, maxZ);
	}

	public static void light(Block b, float v) {
		b.setLightLevel(v);
	}

	public static void opacity(Block b, int v) {
		b.setLightOpacity(v);
	}

	public static void slipperiness(Block b, float v) {
		b.slipperiness = v;
	}
}
