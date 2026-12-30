package hylex;

public class ModEvent {

	private boolean cancelled;

	public boolean cancellable() {
		return false;
	}

	public final void cancel() {
		if (this.cancellable()) {
			this.cancelled = true;
		}
	}

	public final boolean isCancelled() {
		return this.cancelled;
	}
}
