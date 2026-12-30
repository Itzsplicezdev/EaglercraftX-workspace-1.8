package hylex;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandHandler;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;

public final class ModCommands {

	public interface Executor {
		void run(ICommandSender sender, String[] args);
	}

	private static final class Command extends CommandBase {
		private final String name;
		private final int level;
		private final Executor executor;

		Command(String name, int level, Executor executor) {
			this.name = name;
			this.level = level;
			this.executor = executor;
		}

		@Override
		public String getCommandName() {
			return this.name;
		}

		@Override
		public String getCommandUsage(ICommandSender sender) {
			return "/" + this.name;
		}

		@Override
		public int getRequiredPermissionLevel() {
			return this.level;
		}

		@Override
		public boolean canCommandSenderUseCommand(ICommandSender sender) {
			return this.level <= 0 || super.canCommandSenderUseCommand(sender);
		}

		@Override
		public void processCommand(ICommandSender sender, String[] args) {
			this.executor.run(sender, args);
		}
	}

	private static final List<Command> COMMANDS = new ArrayList<Command>();

	private ModCommands() {
	}

	public static void register(String name, int permissionLevel, Executor executor) {
		for (int i = COMMANDS.size() - 1; i >= 0; --i) {
			if (COMMANDS.get(i).name.equals(name)) {
				COMMANDS.remove(i);
			}
		}
		COMMANDS.add(new Command(name, permissionLevel, executor));
	}

	public static void install(MinecraftServer server) {
		CommandHandler handler = (CommandHandler) server.getCommandManager();
		for (Command c : COMMANDS) {
			handler.registerCommand(c);
		}
	}
}
