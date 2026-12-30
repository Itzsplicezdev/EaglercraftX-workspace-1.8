package hylex;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.WorldServer;

public final class PaperAccess {

	private static MinecraftServer server;

	private PaperAccess() {
	}

	private static NBTTagCompound data() {
		return ModData.world(server.worldServers[0], "paper_access");
	}

	private static NBTTagCompound section(String key) {
		NBTTagCompound root = data();
		if (!root.hasKey(key, 10)) {
			root.setTag(key, new NBTTagCompound());
		}
		return root.getCompoundTag(key);
	}

	private static boolean has(String list, String name) {
		return section(list).hasKey(name.toLowerCase());
	}

	private static void add(String list, String name, String value) {
		section(list).setString(name.toLowerCase(), value);
	}

	private static boolean remove(String list, String name) {
		boolean had = has(list, name);
		section(list).removeTag(name.toLowerCase());
		return had;
	}

	public static boolean isOp(EntityPlayerMP p) {
		return server != null && (isOwner(p.getName()) || has("ops", p.getName()));
	}

	private static boolean isOwner(String name) {
		String owner = server.getServerOwner();
		return owner != null && owner.equalsIgnoreCase(name);
	}

	private static void msg(ICommandSender to, String text) {
		to.addChatMessage(new ChatComponentText(text.replace('&', '\u00a7')));
	}

	private static String names(String list) {
		StringBuilder sb = new StringBuilder();
		for (Object key : section(list).getKeySet()) {
			sb.append(sb.length() > 0 ? ", " : "").append(key);
		}
		return sb.length() == 0 ? "none" : sb.toString();
	}

	public static void tick(MinecraftServer s) {
		server = s;
		if (s.worldServers == null || s.worldServers[0] == null) {
			return;
		}
		List<EntityPlayerMP> online = new ArrayList<EntityPlayerMP>();
		for (WorldServer w : s.worldServers) {
			if (w != null) {
				for (EntityPlayer p : w.playerEntities) {
					if (p instanceof EntityPlayerMP) {
						online.add((EntityPlayerMP) p);
					}
				}
			}
		}
		if (online.isEmpty()) {
			return;
		}
		for (EntityPlayerMP p : online) {
			if (isOwner(p.getName()) && !"owner".equals(section("ops").getString(p.getName().toLowerCase()))) {
				add("ops", p.getName(), "owner");
				msg(p, "&7You are now a server operator.");
			}
		}
		boolean whitelist = data().getBoolean("whitelistOn");
		for (EntityPlayerMP p : online) {
			if (isOp(p)) {
				continue;
			}
			if (has("bans", p.getName())) {
				p.playerNetServerHandler.kickPlayerFromServer("You are banned from this server.\nReason: " + section("bans").getString(p.getName().toLowerCase()));
			} else if (whitelist && !has("whitelist", p.getName())) {
				p.playerNetServerHandler.kickPlayerFromServer("You are not white-listed on this server!");
			}
		}
	}

	private static void command(String name, final int minArgs, final String usage, final ModCommands.Executor run) {
		ModCommands.register(name, 3, new ModCommands.Executor() {
			public void run(ICommandSender sender, String[] args) {
				if (args.length < minArgs) {
					msg(sender, "&cUsage: " + usage);
				} else {
					run.run(sender, args);
				}
			}
		});
	}


	private static final String RANK = "r_";

	private static net.minecraft.scoreboard.ScorePlayerTeam findRank(net.minecraft.scoreboard.Scoreboard board, String typed) {
		String wanted = plain(typed);
		for (net.minecraft.scoreboard.ScorePlayerTeam team : board.getTeams()) {
			String id = team.getRegisteredName();
			if (id.startsWith(RANK) && (id.substring(RANK.length()).equalsIgnoreCase(wanted)
					|| plain(team.getColorPrefix()).equalsIgnoreCase(wanted))) {
				return team;
			}
		}
		return null;
	}

	private static String plain(String s) {
		return s.replaceAll("[&\u00a7][0-9a-fk-orA-FK-OR]", "").trim();
	}

	private static void raw(ICommandSender to, String text) {
		to.addChatMessage(new ChatComponentText(text));
	}

	private static void rankHelp(ICommandSender c) {
		msg(c, "&6--- How to make a rank ---");
		raw(c, "1. /rank create owner &c&lOwner");
		msg(c, "2. &f/rank apply <player> owner");
		msg(c, "&7Other: /rank list, /rank colors (codes), /rank remove <player>, /rank delete <name>");
	}

	private static void rank(ICommandSender c, String[] a) {
		if (a.length == 0 || a[0].equalsIgnoreCase("help")) {
			rankHelp(c);
			return;
		}
		net.minecraft.scoreboard.Scoreboard board = server.worldServers[0].getScoreboard();
		String action = a[0].toLowerCase();
		if (action.equals("colors")) {
			StringBuilder sb = new StringBuilder();
			for (char code : "0123456789abcdef".toCharArray()) {
				sb.append('\u00a7').append(code).append('&').append(code).append(' ');
			}
			raw(c, sb.toString());
			raw(c, "Styles go after the color: &l bold, &o italic, &n underline");
		} else if (action.equals("create") && a.length > 2) {
			String id = a[1].toLowerCase();
			StringBuilder text = new StringBuilder(a[2]);
			for (int i = 3; i < a.length; ++i) {
				text.append(' ').append(a[i]);
			}
			String prefix = text.toString().replaceAll("&([0-9a-fk-orA-FK-OR])", "\u00a7$1") + "\u00a7r ";
			if (!id.matches("[a-z0-9_]{1,14}") || prefix.length() > 16) {
				msg(c, "&cName: up to 14 letters or numbers. Prefix: up to 13 characters, colour codes included.");
				return;
			}
			net.minecraft.scoreboard.ScorePlayerTeam team = board.getTeam(RANK + id);
			if (team == null) {
				team = board.createTeam(RANK + id);
			}
			team.setNamePrefix(prefix);
			msg(c, "&aSaved rank " + id + ": " + prefix);
			msg(c, "&7Now give it to someone: /rank apply <player> " + id);
		} else if (action.equals("delete") && a.length > 1) {
			net.minecraft.scoreboard.ScorePlayerTeam team = findRank(board, a[1]);
			if (team == null) {
				msg(c, "&cNo such rank.");
				return;
			}
			board.removeTeam(team);
			msg(c, "&aRank deleted.");
		} else if (action.equals("apply") && a.length > 2) {
			net.minecraft.scoreboard.ScorePlayerTeam team = findRank(board, a[2]);
			if (team == null) {
				msg(c, "&cNo such rank.");
				return;
			}
			EntityPlayerMP p = server.getConfigurationManager().getPlayerByUsername(a[1]);
			String name = p != null ? p.getName() : a[1];
			board.addPlayerToTeam(name, team.getRegisteredName());
			msg(c, "&aGave " + name + " the rank " + team.getColorPrefix());
		} else if (action.equals("remove") && a.length > 1) {
			EntityPlayerMP p = server.getConfigurationManager().getPlayerByUsername(a[1]);
			String name = p != null ? p.getName() : a[1];
			net.minecraft.scoreboard.ScorePlayerTeam team = board.getPlayersTeam(name);
			if (team == null || !team.getRegisteredName().startsWith(RANK)) {
				msg(c, "&c" + name + " has no rank.");
				return;
			}
			board.removePlayerFromTeams(name);
			msg(c, "&aRemoved the rank from " + name);
		} else if (action.equals("list")) {
			StringBuilder sb = new StringBuilder();
			for (net.minecraft.scoreboard.ScorePlayerTeam team : board.getTeams()) {
				if (team.getRegisteredName().startsWith(RANK)) {
					sb.append(sb.length() > 0 ? ", " : "").append(team.getRegisteredName().substring(RANK.length()))
							.append(" (").append(team.getColorPrefix().trim()).append(")");
				}
			}
			msg(c, "&6Ranks: &f" + (sb.length() == 0 ? "none" : sb.toString()));
		} else {
			rankHelp(c);
		}
	}

	static void register(MinecraftServer s) {
		server = s;
		command("op", 1, "/op <player>", new ModCommands.Executor() {
			public void run(ICommandSender c, String[] a) {
				add("ops", a[0], "op");
				msg(c, "Opped " + a[0]);
				EntityPlayerMP p = server.getConfigurationManager().getPlayerByUsername(a[0]);
				if (p != null) {
					msg(p, "&7You are now a server operator.");
				}
			}
		});
		command("deop", 1, "/deop <player>", new ModCommands.Executor() {
			public void run(ICommandSender c, String[] a) {
				if (isOwner(a[0])) {
					msg(c, "&cThe world owner can't be de-opped.");
				} else if (remove("ops", a[0])) {
					msg(c, "De-opped " + a[0]);
				} else {
					msg(c, "&c" + a[0] + " is not an operator.");
				}
			}
		});
		command("ops", 0, "/ops", new ModCommands.Executor() {
			public void run(ICommandSender c, String[] a) {
				msg(c, "&6Operators: &f" + names("ops"));
			}
		});
		command("ban", 1, "/ban <player> [reason]", new ModCommands.Executor() {
			public void run(ICommandSender c, String[] a) {
				if (isOwner(a[0]) || has("ops", a[0])) {
					msg(c, "&cDe-op that player before banning them.");
					return;
				}
				StringBuilder reason = new StringBuilder();
				for (int i = 1; i < a.length; ++i) {
					reason.append(i > 1 ? " " : "").append(a[i]);
				}
				add("bans", a[0], reason.length() == 0 ? "Banned by an operator." : reason.toString());
				msg(c, "Banned player " + a[0]);
			}
		});
		ModCommands.Executor pardon = new ModCommands.Executor() {
			public void run(ICommandSender c, String[] a) {
				msg(c, remove("bans", a[0]) ? "Unbanned player " + a[0] : "&c" + a[0] + " is not banned.");
			}
		};
		command("pardon", 1, "/pardon <player>", pardon);
		command("unban", 1, "/unban <player>", pardon);
		command("banlist", 0, "/banlist", new ModCommands.Executor() {
			public void run(ICommandSender c, String[] a) {
				msg(c, "&6Banned players: &f" + names("bans"));
			}
		});
		command("kick", 1, "/kick <player> [reason]", new ModCommands.Executor() {
			public void run(ICommandSender c, String[] a) {
				EntityPlayerMP p = server.getConfigurationManager().getPlayerByUsername(a[0]);
				if (p == null) {
					msg(c, "&cPlayer not found.");
					return;
				}
				if (isOwner(p.getName())) {
					msg(c, "&cThe world owner can't be kicked.");
					return;
				}
				StringBuilder reason = new StringBuilder();
				for (int i = 1; i < a.length; ++i) {
					reason.append(i > 1 ? " " : "").append(a[i]);
				}
				p.playerNetServerHandler.kickPlayerFromServer(reason.length() == 0 ? "Kicked by an operator." : reason.toString());
				msg(c, "Kicked " + a[0] + " from the game");
			}
		});
		ModCommands.register("list", 0, new ModCommands.Executor() {
			public void run(ICommandSender c, String[] a) {
				StringBuilder sb = new StringBuilder();
				for (String name : server.getAllUsernames()) {
					sb.append(sb.length() > 0 ? ", " : "").append(name);
				}
				msg(c, "There are " + server.getCurrentPlayerCount() + "/" + server.getMaxPlayers() + " players online:");
				msg(c, sb.toString());
			}
		});
		command("rank", 0, "/rank help", new ModCommands.Executor() {
			public void run(ICommandSender c, String[] a) {
				rank(c, a);
			}
		});
		command("whitelist", 1, "/whitelist <on|off|add|remove|list|reload>", new ModCommands.Executor() {
			public void run(ICommandSender c, String[] a) {
				String action = a[0].toLowerCase();
				if (action.equals("on") || action.equals("off")) {
					data().setBoolean("whitelistOn", action.equals("on"));
					msg(c, "Turned " + action + " the whitelist");
				} else if (action.equals("add") && a.length > 1) {
					add("whitelist", a[1], "yes");
					msg(c, "Added " + a[1] + " to the whitelist");
				} else if (action.equals("remove") && a.length > 1) {
					msg(c, remove("whitelist", a[1]) ? "Removed " + a[1] + " from the whitelist"
							: "&c" + a[1] + " is not whitelisted.");
				} else if (action.equals("reload")) {
					msg(c, "Reloaded the whitelist");
				} else if (action.equals("list")) {
					msg(c, "&6Whitelisted: &f" + names("whitelist"));
				} else {
					msg(c, "&cUsage: /whitelist <on|off|add|remove|list|reload>");
				}
			}
		});
	}
}
