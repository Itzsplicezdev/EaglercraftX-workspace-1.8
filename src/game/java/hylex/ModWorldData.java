package hylex;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

public class ModWorldData extends WorldSavedData {
	public static final String NAME = "hylex_world";

	private final Set<String> removed = new HashSet<String>();
	private final Set<String> claims = new HashSet<String>();

	private static final Map<World, ModWorldData> CACHE = new HashMap<World, ModWorldData>();

	public ModWorldData(String name) {
		super(name);
	}

	public static ModWorldData get(World world) {
		ModWorldData d = CACHE.get(world);
		if (d == null) {
			try {
				d = (ModWorldData) world.loadItemData(ModWorldData.class, NAME);
			} catch (Throwable t) {
				System.out.println("[Hylex] could not load saved structure state, starting empty: " + t);
			}
			if (d == null) {
				d = new ModWorldData(NAME);
				world.setItemData(NAME, d);
			}
			if (CACHE.size() >= 8) {
				CACHE.clear();
			}
			CACHE.put(world, d);
		}
		return d;
	}

	public boolean isRemoved(String key) {
		return this.removed.contains(key);
	}

	public void markRemoved(String key) {
		if (this.removed.add(key)) {
			this.markDirty();
		}
	}

	public boolean claim(String player, String what) {
		boolean first = this.claims.add(player + "|" + what);
		if (first) {
			this.markDirty();
		}
		return first;
	}

	@Override
	public void readFromNBT(NBTTagCompound nbt) {
		NBTTagList a = nbt.getTagList("removed", 8);
		for (int i = 0; i < a.tagCount(); ++i) {
			this.removed.add(a.getStringTagAt(i));
		}
		NBTTagList b = nbt.getTagList("claims", 8);
		for (int i = 0; i < b.tagCount(); ++i) {
			this.claims.add(b.getStringTagAt(i));
		}
	}

	@Override
	public void writeToNBT(NBTTagCompound nbt) {
		NBTTagList a = new NBTTagList();
		for (String s : this.removed) {
			a.appendTag(new NBTTagString(s));
		}
		nbt.setTag("removed", a);
		NBTTagList b = new NBTTagList();
		for (String s : this.claims) {
			b.appendTag(new NBTTagString(s));
		}
		nbt.setTag("claims", b);
	}
}