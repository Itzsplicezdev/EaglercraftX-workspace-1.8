package hylex;

import java.util.ArrayList;
import java.util.List;

public final class ModScheduler {

	public static final class Task {
		private final Runnable run;
		private final int period;
		private int left;
		private boolean cancelled;

		private Task(Runnable run, int delay, int period) {
			this.run = run;
			this.left = Math.max(1, delay);
			this.period = period;
		}

		public void cancel() {
			this.cancelled = true;
		}

		public boolean isCancelled() {
			return this.cancelled;
		}
	}

	private static final List<Task> TASKS = new ArrayList<Task>();

	private ModScheduler() {
	}

	public static Task later(int delay, Runnable run) {
		Task t = new Task(run, delay, 0);
		TASKS.add(t);
		return t;
	}

	public static Task repeat(int delay, int period, Runnable run) {
		Task t = new Task(run, delay, Math.max(1, period));
		TASKS.add(t);
		return t;
	}

	static void tick() {
		if (TASKS.isEmpty()) {
			return;
		}
		Task[] copy = TASKS.toArray(new Task[0]);
		for (Task t : copy) {
			if (t.cancelled || --t.left > 0) {
				continue;
			}
			try {
				t.run.run();
			} catch (Throwable e) {
				System.out.println("[Hylex] scheduled task failed and was cancelled: " + e);
				e.printStackTrace();
				t.cancelled = true;
			}
			if (t.period == 0) {
				t.cancelled = true;
			} else {
				t.left = t.period;
			}
		}
		for (int i = TASKS.size() - 1; i >= 0; --i) {
			if (TASKS.get(i).cancelled) {
				TASKS.remove(i);
			}
		}
	}

	static void clear() {
		for (Task t : TASKS) {
			t.cancelled = true;
		}
		TASKS.clear();
	}
}
