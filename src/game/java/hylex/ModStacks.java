package hylex;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

final class ModStacks {

	static final int ANY = 32767;

	private ModStacks() {
	}

	static ItemStack parse(String spec, int defaultMeta) {
		try {
			String s = spec.trim();
			int count = 1, meta = defaultMeta;
			int colon = s.indexOf(':');
			if (colon >= 0) {
				count = Integer.parseInt(s.substring(colon + 1));
				s = s.substring(0, colon);
			}
			int at = s.indexOf('@');
			if (at >= 0) {
				String m = s.substring(at + 1);
				meta = m.equals("*") ? ANY : Integer.parseInt(m);
				s = s.substring(0, at);
			}
			Item item = ModItems.lookup(s);
			if (item != null && count > 0 && count <= 64) {
				return new ItemStack(item, count, meta);
			}
		} catch (NumberFormatException e) {
		}
		System.out.println("[Hylex] bad item '" + spec + "', entry skipped");
		return null;
	}

	static boolean matches(ItemStack want, ItemStack have) {
		return have != null && have.getItem() == want.getItem()
				&& (want.getMetadata() == ANY || want.getMetadata() == have.getMetadata());
	}
}
