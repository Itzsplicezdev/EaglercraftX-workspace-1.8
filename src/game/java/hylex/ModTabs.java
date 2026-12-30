package hylex;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Items;
import net.minecraft.item.Item;

public final class ModTabs {

	private static final int FIRST = 12, PER_PAGE = 10;
	private static final Map<String, CreativeTabs> TABS = new HashMap<String, CreativeTabs>();
	private static boolean loaded;
	private static int page;

	private ModTabs() {
	}

	public static void ensure() {
		if (!loaded) {
			loaded = true;
			GeneratedTabs.registerAll();
		}
	}

	public static CreativeTabs register(String id, final String name, final String icon) {
		CreativeTabs tab = TABS.get(id);
		if (tab == null) {
			tab = new CreativeTabs(CreativeTabs.creativeTabArray.length, "hylex." + id) {
				@Override
				public Item getTabIconItem() {
					Item item = icon.isEmpty() ? null : ModItems.lookup(icon);
					return item != null ? item : Items.stick;
				}

				@Override
				public String getTranslatedTabLabel() {
					return name;
				}
			};
			TABS.put(id, tab);
		}
		return tab;
	}

	public static CreativeTabs get(String id) {
		ensure();
		return TABS.get(id);
	}

	private static int pages() {
		int custom = CreativeTabs.creativeTabArray.length - FIRST;
		return 1 + (custom + PER_PAGE - 1) / PER_PAGE;
	}

	public static boolean visible(CreativeTabs tab) {
		int i = tab.getTabIndex();
		if (i == 5 || i == 11) {
			return true;
		}
		return (i < FIRST ? 0 : 1 + (i - FIRST) / PER_PAGE) == page;
	}

	public static void addPageButtons(List<GuiButton> buttons, int left, int top) {
		ensure();
		if (pages() > 1) {
			int y = Math.max(0, top - 50);
			buttons.add(new GuiButton(101, left, y, 20, 20, "<"));
			buttons.add(new GuiButton(102, left + 175, y, 20, 20, ">"));
		}
	}

	public static void pageButton(int id) {
		if (id == 101 || id == 102) {
			page = (page + (id == 102 ? 1 : pages() - 1)) % pages();
		}
	}
}
