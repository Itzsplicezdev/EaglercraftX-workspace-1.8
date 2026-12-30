package hylex;

import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;

public abstract class PaperPlugin {

	public final String name, version;
	boolean enabled;

	protected PaperPlugin(String name, String version) {
		this.name = name;
		this.version = version;
	}

	public boolean isEnabled() {
		return this.enabled;
	}

	public void onEnable(MinecraftServer server) {
	}

	public void onDisable() {
	}

	protected void command(String command, int permissionLevel, final ModCommands.Executor executor) {
		ModCommands.register(command, permissionLevel, new ModCommands.Executor() {
			public void run(ICommandSender sender, String[] args) {
				if (enabled) {
					executor.run(sender, args);
				} else {
					sender.addChatMessage(new ChatComponentText("\u00a7cPlugin " + name + " is disabled."));
				}
			}
		});
	}
}
