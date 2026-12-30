package hylex;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ModBus {

	public static final int HIGH = 100, NORMAL = 0, LOW = -100;

	private static final class Entry {
		final ModHandler<ModEvent> handler;
		final int priority;

		Entry(ModHandler<ModEvent> handler, int priority) {
			this.handler = handler;
			this.priority = priority;
		}
	}

	private static final Map<Class<?>, List<Entry>> HANDLERS = new HashMap<Class<?>, List<Entry>>();

	private ModBus() {
	}

	public static <T extends ModEvent> void on(Class<T> type, ModHandler<T> handler) {
		on(type, NORMAL, handler);
	}

	@SuppressWarnings("unchecked")
	public static <T extends ModEvent> void on(Class<T> type, int priority, ModHandler<T> handler) {
		List<Entry> list = HANDLERS.get(type);
		if (list == null) {
			list = new ArrayList<Entry>();
			HANDLERS.put(type, list);
		}
		int i = 0;
		while (i < list.size() && list.get(i).priority >= priority) {
			++i;
		}
		list.add(i, new Entry((ModHandler<ModEvent>) handler, priority));
	}

	public static <T extends ModEvent> void off(Class<T> type, ModHandler<T> handler) {
		List<Entry> list = HANDLERS.get(type);
		if (list != null) {
			for (int i = list.size() - 1; i >= 0; --i) {
				if ((Object) list.get(i).handler == (Object) handler) {
					list.remove(i);
				}
			}
		}
	}

	public static boolean has(Class<? extends ModEvent> type) {
		List<Entry> list = HANDLERS.get(type);
		return list != null && !list.isEmpty();
	}

	public static <T extends ModEvent> T post(T event) {
		List<Entry> list = HANDLERS.get(event.getClass());
		if (list != null) {
			Entry[] copy = list.toArray(new Entry[0]);
			for (int i = 0; i < copy.length && !event.isCancelled(); ++i) {
				try {
					copy[i].handler.handle(event);
				} catch (Throwable t) {
					System.out.println("[Hylex] event handler failed: " + t);
					t.printStackTrace();
				}
			}
		}
		return event;
	}
}
