package hylex;

public interface ModHandler<T extends ModEvent> {
	void handle(T event);
}
