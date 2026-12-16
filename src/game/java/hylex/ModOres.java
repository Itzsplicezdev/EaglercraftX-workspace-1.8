
package hylex;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.common.base.Predicate;

import net.lax1dude.eaglercraft.v1_8.EaglercraftRandom;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenMinable;

public final class ModOres {

    public static final class Ore {
        final String id, blockName, dimension;
        final int veinSize, count, minY, maxY;
        final boolean triangle;
        final float chance;
        final String[] replace;
        final long salt;
        WorldGenMinable gen;
        boolean failed;

        public Ore(String id, String blockName, int veinSize, int count, int minY, int maxY, boolean triangle,
                float chance, String[] replace, String dimension) {
            this.id = id;
            this.blockName = blockName;
            this.veinSize = veinSize;
            this.count = count;
            this.minY = minY;
            this.maxY = maxY;
            this.triangle = triangle;
            this.chance = chance;
            this.replace = replace;
            this.dimension = dimension;
            this.salt = (long) id.hashCode() * 2654435761L;
        }

        boolean prepare() {
            if (this.gen != null) {
                return true;
            }
            if (this.failed) {
                return false;
            }
            Block ore = block(this.blockName);
            if (ore == null) {
                this.failed = true;
                System.out.println("[Hylex] ore '" + this.id + "': unknown block '" + this.blockName + "', skipped");
                return false;
            }
            List<Block> list = new ArrayList<Block>();
            for (int i = 0; i < this.replace.length; ++i) {
                Block r = block(this.replace[i]);
                if (r == null) {
                    System.out.println("[Hylex] ore '" + this.id + "': unknown replace block '" + this.replace[i] + "', ignored");
                } else {
                    list.add(r);
                }
            }
            if (list.isEmpty()) {
                this.failed = true;
                System.out.println("[Hylex] ore '" + this.id + "': nothing valid to replace, skipped");
                return false;
            }
            final Block[] targets = list.toArray(new Block[0]);
            this.gen = new WorldGenMinable(ore.getDefaultState(), this.veinSize, new Predicate<IBlockState>() {
                public boolean apply(IBlockState state) {
                    Block b = state.getBlock();
                    for (int i = 0; i < targets.length; ++i) {
                        if (targets[i] == b) {
                            return true;
                        }
                    }
                    return false;
                }
            });
            return true;
        }
    }

    private static final List<Ore> ORES = new ArrayList<Ore>();
    private static final Map<String, Integer> DIMS = new HashMap<String, Integer>();
    private static boolean loaded;

    static {
        DIMS.put("overworld", Integer.valueOf(0));
        DIMS.put("nether", Integer.valueOf(1));
        DIMS.put("end", Integer.valueOf(2));
    }

    private ModOres() {
    }

    public static void add(Ore ore) {
        ORES.add(ore);
    }

    public static void registerDimension(String name, int dim) {
        DIMS.put(name, Integer.valueOf(dim));
    }

    private static void ensure() {
        if (!loaded) {
            loaded = true;
            GeneratedOres.registerAll();
        }
    }

    private static int dimOf(String name) {
        Integer d = DIMS.get(name);
        if (d != null) {
            return d.intValue();
        }
        try {
            return Integer.parseInt(name);
        } catch (NumberFormatException e) {
            return Integer.MIN_VALUE;
        }
    }

    public static boolean has(int dim) {
        ensure();
        for (int i = 0; i < ORES.size(); ++i) {
            if (dimOf(ORES.get(i).dimension) == dim) {
                return true;
            }
        }
        return false;
    }

    private static Block block(String name) {
        Block b = GeneratedBlocks.byId(name);
        if (b == null) {
            b = Block.getBlockFromName(name);
        }
        return b == null || b == Blocks.air ? null : b;
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    public static void populate(World world, int dim, int cx, int cz) {
        ensure();
        if (ORES.isEmpty()) {
            return;
        }
        long seed = world.getSeed();
        boolean newAlgo = !world.getWorldInfo().isOldEaglercraftRandom();
        BlockPos origin = new BlockPos(cx * 16, 0, cz * 16);
        for (int i = 0; i < ORES.size(); ++i) {
            Ore o = ORES.get(i);
            if (o.failed || dimOf(o.dimension) != dim || !o.prepare()) {
                continue;
            }
            EaglercraftRandom rand = new EaglercraftRandom(
                    mix(seed ^ mix(o.salt + (long) cx * 341873128712L + (long) cz * 132897987541L)), newAlgo);
            if (o.chance < 1.0F && rand.nextFloat() >= o.chance) {
                continue;
            }
            for (int n = 0; n < o.count; ++n) {
                int x = rand.nextInt(16);
                int z = rand.nextInt(16);
                int y;
                if (o.triangle) {
                    int spread = Math.max(1, (o.maxY - o.minY) / 2);
                    y = rand.nextInt(spread) + rand.nextInt(spread) + o.minY;
                } else {
                    y = rand.nextInt(o.maxY - o.minY) + o.minY;
                }
                o.gen.generate(world, rand, origin.add(x, y, z));
            }
        }
    }
}
