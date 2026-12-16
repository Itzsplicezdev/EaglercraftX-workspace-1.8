
package hylex;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntitySpawnPlacementRegistry;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntityCaveSpider;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntityGuardian;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.monster.EntitySilverfish;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.entity.monster.EntityWitch;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityMooshroom;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntityRabbit;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.world.biome.BiomeGenBase;

public final class ModMobs {

    private ModMobs() {
    }

    public static class MobConfig {
        public String name = "Mob";
        public String dropItem = "";
        public int dropMin = 1;
        public int dropMax = 2;
        public double health = 55.0D;
        public double damage = 8.0D;
        public double speed = 0.25D;
    }

    private static final Map<String, MobConfig> CONFIGS = new HashMap<String, MobConfig>();

    public static void setConfig(String type, MobConfig config) {
        CONFIGS.put(type, config);
    }

    public static MobConfig config(String type) {
        MobConfig c = CONFIGS.get(type);
        return c != null ? c : new MobConfig();
    }

    private static String norm(String s) {
        return ModBiomes.norm(s);
    }

    private static boolean wants(BiomeGenBase biome, String[] wanted) {
        return ModBiomes.matches(biome, wanted);
    }

    public static EnumCreatureType typeOf(String s) {
        if ("monster".equals(s)) {
            return EnumCreatureType.MONSTER;
        } else if ("water".equals(s) || "underwater".equals(s)) {
            return EnumCreatureType.WATER_CREATURE;
        } else if ("ambient".equals(s)) {
            return EnumCreatureType.AMBIENT;
        }
        return EnumCreatureType.CREATURE;
    }

    private static final Set<Class<?>> WATER_MOBS = new HashSet<Class<?>>();

    public static EntityLiving.SpawnPlacementType placement(Class<? extends EntityLiving> cls) {
        if (WATER_MOBS.contains(cls)) {
            return EntityLiving.SpawnPlacementType.IN_WATER;
        }
        return EntitySpawnPlacementRegistry.getPlacementForEntity(cls);
    }

    private static void addTo(BiomeGenBase biome, Class<? extends EntityLiving> entity,
            EnumCreatureType type, int weight, int minGroup, int maxGroup) {

        List<BiomeGenBase.SpawnListEntry> list = biome.getSpawnableList(type);

        for (BiomeGenBase.SpawnListEntry e : list) {
            if (e.entityClass == entity) {
                return;
            }
        }

        list.add(new BiomeGenBase.SpawnListEntry(entity, weight, minGroup, maxGroup));
    }

    public static void addSpawn(Class<? extends EntityLiving> entity, EnumCreatureType type, int weight,
            int minGroup, int maxGroup, String[] biomes) {

        if (type == EnumCreatureType.WATER_CREATURE) {
            WATER_MOBS.add(entity);
        }

        BiomeGenBase[] all = BiomeGenBase.getBiomeGenArray();

        for (int i = 0; i < all.length; ++i) {
            BiomeGenBase biome = all[i];

            if (biome != null && wants(biome, biomes)) {
                addTo(biome, entity, type, weight, minGroup, maxGroup);
            }
        }
    }

    public static void addSpawn(Class<? extends EntityLiving> entity, int weight, int minGroup, int maxGroup,
            String[] biomes) {
        addSpawn(entity, EnumCreatureType.CREATURE, weight, minGroup, maxGroup, biomes);
    }

    public static void addSpawnTo(BiomeGenBase biome, Class<? extends EntityLiving> entity,
            EnumCreatureType type, int weight, int minGroup, int maxGroup) {

        if (entity == null) {
            return;
        }

        if (type == EnumCreatureType.WATER_CREATURE) {
            WATER_MOBS.add(entity);
        }

        addTo(biome, entity, type, weight, minGroup, maxGroup);
    }

    public static void clearSpawns(BiomeGenBase biome, String type) {
        if ("all".equals(type)) {
            biome.getSpawnableList(EnumCreatureType.MONSTER).clear();
            biome.getSpawnableList(EnumCreatureType.CREATURE).clear();
            biome.getSpawnableList(EnumCreatureType.WATER_CREATURE).clear();
            biome.getSpawnableList(EnumCreatureType.AMBIENT).clear();
        } else {
            biome.getSpawnableList(typeOf(type)).clear();
        }
    }


    private static final Map<String, Class<? extends EntityLiving>> VANILLA =
            new HashMap<String, Class<? extends EntityLiving>>();

    static {
        VANILLA.put("zombie", EntityZombie.class);
        VANILLA.put("skeleton", EntitySkeleton.class);
        VANILLA.put("creeper", EntityCreeper.class);
        VANILLA.put("spider", EntitySpider.class);
        VANILLA.put("cavespider", EntityCaveSpider.class);
        VANILLA.put("enderman", EntityEnderman.class);
        VANILLA.put("witch", EntityWitch.class);
        VANILLA.put("slime", EntitySlime.class);
        VANILLA.put("ghast", EntityGhast.class);
        VANILLA.put("pigzombie", EntityPigZombie.class);
        VANILLA.put("blaze", EntityBlaze.class);
        VANILLA.put("magmacube", EntityMagmaCube.class);
        VANILLA.put("silverfish", EntitySilverfish.class);
        VANILLA.put("guardian", EntityGuardian.class);
        VANILLA.put("cow", EntityCow.class);
        VANILLA.put("pig", EntityPig.class);
        VANILLA.put("sheep", EntitySheep.class);
        VANILLA.put("chicken", EntityChicken.class);
        VANILLA.put("rabbit", EntityRabbit.class);
        VANILLA.put("horse", EntityHorse.class);
        VANILLA.put("wolf", EntityWolf.class);
        VANILLA.put("ocelot", EntityOcelot.class);
        VANILLA.put("squid", EntitySquid.class);
        VANILLA.put("bat", EntityBat.class);
        VANILLA.put("mooshroom", EntityMooshroom.class);
    }

    public static Class<? extends EntityLiving> vanilla(String name) {
        Class<? extends EntityLiving> c = VANILLA.get(norm(name));

        if (c == null) {
            System.out.println("[Hylex debug thingy] unknown vanilla mob '" + name
                    + "' in a spawns list, ignored");
        }

        return c;
    }
}
