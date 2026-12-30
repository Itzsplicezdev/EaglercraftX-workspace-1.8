package hylex;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.entity.EntityList;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.stats.Achievement;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

public final class ModAchievements {

	private static final class Def {
		String id, name, description, icon, parent, trigger;
		int x, y;
	}

	private static final class ModAchievement extends Achievement {
		private final String name, description;

		ModAchievement(Def d, Item icon, Achievement parent) {
			super("achievement.hylex." + d.id, "hylex." + d.id, d.x, d.y, icon, parent);
			this.name = d.name;
			this.description = d.description;
		}

		@Override
		public IChatComponent getStatName() {
			IChatComponent c = new ChatComponentText(this.name);
			c.getChatStyle().setColor(EnumChatFormatting.GREEN);
			return c;
		}

		@Override
		public String getDescription() {
			return this.description;
		}
	}

	private static final Map<String, Def> DEFS = new LinkedHashMap<String, Def>();
	private static final Map<String, Achievement> MADE = new LinkedHashMap<String, Achievement>();
	private static boolean done;

	private ModAchievements() {
	}

	public static void add(String id, String name, String description, String icon, int x, int y, String parent,
			String trigger) {
		Def d = new Def();
		d.id = id;
		d.name = name;
		d.description = description;
		d.icon = icon;
		d.x = x;
		d.y = y;
		d.parent = parent;
		d.trigger = trigger;
		DEFS.put(id, d);
	}

	public static void registerAll() {
		if (done) {
			return;
		}
		done = true;
		GeneratedAchievements.registerAll();
		for (Def d : DEFS.values()) {
			make(d, 0);
		}
		ModBus.on(ModItemEvents.Pickup.class, ModBus.LOW, e -> {
			for (Def d : DEFS.values()) {
				if (d.trigger.startsWith("pickup:")) {
					Item item = ModItems.lookup(d.trigger.substring(7));
					if (item != null && e.stack.getItem() == item) {
						grant(e.player, d.id);
					}
				}
			}
		});
		ModBus.on(ModBusEvents.EntityDeath.class, ModBus.LOW, e -> {
			if (!(e.source.getEntity() instanceof EntityPlayer)) {
				return;
			}
			String mob = String.valueOf(EntityList.getEntityString(e.entity)).toLowerCase().replace("hylex_", "");
			for (Def d : DEFS.values()) {
				if (d.trigger.equals("kill:" + mob)) {
					grant((EntityPlayer) e.source.getEntity(), d.id);
				}
			}
		});
	}

	private static Achievement make(Def d, int depth) {
		Achievement a = MADE.get(d.id);
		if (a == null && depth < 32) {
			Achievement parent = null;
			if (!d.parent.isEmpty() && DEFS.containsKey(d.parent)) {
				parent = make(DEFS.get(d.parent), depth + 1);
			}
			Item icon = ModItems.lookup(d.icon);
			a = new ModAchievement(d, icon != null ? icon : Items.book, parent);
			if (parent == null) {
				a.initIndependentStat();
			}
			a.registerStat();
			MADE.put(d.id, a);
		}
		return a;
	}

	public static void grant(EntityPlayer player, String id) {
		Achievement a = MADE.get(id);
		if (a != null) {
			player.triggerAchievement(a);
		}
	}
}
