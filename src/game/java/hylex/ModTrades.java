package hylex;

import java.util.ArrayList;
import java.util.List;

import net.lax1dude.eaglercraft.v1_8.EaglercraftRandom;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.item.ItemStack;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;

public final class ModTrades {

	public static class Populate extends ModEvent {
		public final EntityVillager villager;
		public final MerchantRecipeList trades;
		public final int profession, career, level;

		public Populate(EntityVillager villager, MerchantRecipeList trades, int profession, int career, int level) {
			this.villager = villager;
			this.trades = trades;
			this.profession = profession;
			this.career = career;
			this.level = level;
		}
	}

	private static final class Trade {
		String buy, buy2, sell;
		int profession, career, level, uses;
		float chance;
	}

	private static final List<Trade> TRADES = new ArrayList<Trade>();
	private static final EaglercraftRandom RAND = new EaglercraftRandom();
	private static boolean loaded;

	private ModTrades() {
	}

	public static void add(int profession, int career, int level, String buy, String buy2, String sell, int uses,
			float chance) {
		Trade t = new Trade();
		t.profession = profession;
		t.career = career;
		t.level = level;
		t.buy = buy;
		t.buy2 = buy2;
		t.sell = sell;
		t.uses = uses;
		t.chance = chance;
		TRADES.add(t);
	}

	public static void apply(EntityVillager villager, MerchantRecipeList list, int profession, int career, int level) {
		if (!loaded) {
			loaded = true;
			GeneratedTrades.registerAll();
		}
		for (Trade t : TRADES) {
			if (t.profession != profession || t.level != level || (t.career != 0 && t.career != career)
					|| RAND.nextFloat() >= t.chance) {
				continue;
			}
			ItemStack buy = ModStacks.parse(t.buy, 0);
			ItemStack buy2 = t.buy2.isEmpty() ? null : ModStacks.parse(t.buy2, 0);
			ItemStack sell = ModStacks.parse(t.sell, 0);
			if (buy != null && sell != null) {
				list.add(new MerchantRecipe(buy, buy2, sell, 0, t.uses));
			}
		}
		ModBus.post(new Populate(villager, list, profession, career, level));
	}
}
