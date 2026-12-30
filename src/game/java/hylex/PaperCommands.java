package hylex;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerWorkbench;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.IInteractionObject;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;

public final class PaperCommands {

	private interface PlayerCommand {
		void run(EntityPlayerMP player, String[] args);
	}

	private static final Map<String, NBTTagCompound> BACK = new HashMap<String, NBTTagCompound>();
	private static final Map<String, String> TPA = new HashMap<String, String>();
	private static final Map<String, Long> TPA_TIME = new HashMap<String, Long>();
	private static MinecraftServer server;

	private PaperCommands() {
	}

	private static void msg(ICommandSender to, String text) {
		to.addChatMessage(new ChatComponentText(text.replace('&', '\u00a7')));
	}

	private static void player(String names, int level, final PlayerCommand command) {
		for (String name : names.split(" ")) {
			ModCommands.register(name, level, new ModCommands.Executor() {
				public void run(ICommandSender sender, String[] args) {
					if (sender instanceof EntityPlayerMP) {
						command.run((EntityPlayerMP) sender, args);
					} else {
						msg(sender, "&cOnly players can use this command.");
					}
				}
			});
		}
	}

	private static void any(String names, int level, ModCommands.Executor executor) {
		for (String name : names.split(" ")) {
			ModCommands.register(name, level, executor);
		}
	}


	private static NBTTagCompound child(NBTTagCompound parent, String key) {
		if (!parent.hasKey(key, 10)) {
			parent.setTag(key, new NBTTagCompound());
		}
		return parent.getCompoundTag(key);
	}

	private static NBTTagCompound data() {
		return ModData.world(server.worldServers[0], "paper");
	}

	private static NBTTagCompound location(EntityPlayerMP p) {
		NBTTagCompound t = new NBTTagCompound();
		t.setInteger("dim", p.dimension);
		t.setDouble("x", p.posX);
		t.setDouble("y", p.posY);
		t.setDouble("z", p.posZ);
		t.setFloat("yaw", p.rotationYaw);
		t.setFloat("pitch", p.rotationPitch);
		return t;
	}

	public static void remember(EntityPlayerMP p) {
		BACK.put(p.getName(), location(p));
	}

	private static boolean teleport(EntityPlayerMP p, NBTTagCompound to) {
		int dim = to.getInteger("dim");
		if (p.dimension != dim && p.dimension == 1) {
			msg(p, "&cLeave the End through its portal first.");
			return false;
		}
		remember(p);
		p.mountEntity(null);
		if (p.dimension != dim) {
			p.travelToDimension(dim);
		}
		p.playerNetServerHandler.setPlayerLocation(to.getDouble("x"), to.getDouble("y"), to.getDouble("z"),
				to.getFloat("yaw"), to.getFloat("pitch"));
		return true;
	}

	private static EntityPlayerMP find(EntityPlayerMP sender, String name) {
		EntityPlayerMP p = server.getConfigurationManager().getPlayerByUsername(name);
		if (p == null) {
			msg(sender, "&cPlayer not found.");
		}
		return p;
	}

	private static String arg(String[] args, int i, String fallback) {
		return args.length > i ? args[i].toLowerCase() : fallback;
	}

	private static String list(NBTTagCompound t) {
		StringBuilder sb = new StringBuilder();
		for (Object key : t.getKeySet()) {
			sb.append(sb.length() > 0 ? ", " : "").append(key);
		}
		return sb.length() == 0 ? "none" : sb.toString();
	}

	private static void gamemode(EntityPlayerMP p, WorldSettings.GameType type) {
		p.setGameType(type);
		msg(p, "&6Set game mode &c" + type.getName() + "&6.");
	}

	private static double mspt() {
		long total = 0;
		int n = 0;
		for (long t : server.tickTimeArray) {
			if (t > 0) {
				total += t;
				++n;
			}
		}
		return n == 0 ? 0.0D : total / (double) n / 1.0E6D;
	}

	private static String round(double d) {
		return String.valueOf(Math.round(d * 10.0D) / 10.0D);
	}

	private static void plugins(ICommandSender s) {
		StringBuilder sb = new StringBuilder();
		for (PaperPlugin p : PaperPlugins.all()) {
			sb.append(sb.length() > 0 ? "&f, " : "").append(p.isEnabled() ? "&a" : "&c").append(p.name);
		}
		msg(s, "Plugins (" + PaperPlugins.all().size() + "): " + sb);
	}

	private static void restart(ICommandSender s, PaperPlugin p) {
		PaperPlugins.disable(p);
		msg(s, PaperPlugins.enable(p) ? "&aReloaded " + p.name : "&cFailed to reload " + p.name);
	}

	private static void reload(ICommandSender s) {
		for (PaperPlugin p : PaperPlugins.all()) {
			if (p.isEnabled()) {
				restart(s, p);
			}
		}
		msg(s, "&aReload complete.");
	}

	private static void version(ICommandSender s) {
		msg(s, "This server is running Paper version git-Paper-445 (MC: 1.8.8) (Implementing API version 1.8.8-R0.1-SNAPSHOT)");
	}

	private static void saving(boolean on) {
		for (WorldServer w : server.worldServers) {
			if (w != null) {
				w.disableLevelSaving = !on;
			}
		}
	}

	private static void shutdown(String reason) {
		server.getConfigurationManager().saveAllPlayerData();
		server.saveAllWorlds(false);
		String owner = server.getServerOwner();
		EntityPlayerMP host = null;
		for (String name : server.getAllUsernames()) {
			EntityPlayerMP p = server.getConfigurationManager().getPlayerByUsername(name);
			if (p == null) {
				continue;
			}
			if (name.equalsIgnoreCase(owner)) {
				host = p;
			} else {
				p.playerNetServerHandler.kickPlayerFromServer(reason);
			}
		}
		if (host != null) {
			host.playerNetServerHandler.kickPlayerFromServer(reason);
		}
		server.initiateShutdown();
	}

	public static void register(MinecraftServer s) {
		server = s;
		BACK.clear();
		TPA.clear();
		TPA_TIME.clear();

		any("version ver about icanhasbukkit bukkit bukkit:version bukkit:ver bukkit:about", 0, new ModCommands.Executor() {
			public void run(ICommandSender c, String[] a) {
				if (a.length > 0) {
					PaperPlugin p = PaperPlugins.get(a[0]);
					msg(c, p == null ? "&cUnknown plugin." : "&a" + p.name + "&f version " + p.version);
				} else {
					version(c);
				}
			}
		});
		any("plugins pl bukkit:plugins bukkit:pl", 0, new ModCommands.Executor() {
			public void run(ICommandSender c, String[] a) {
				plugins(c);
			}
		});
		any("plugin", 2, new ModCommands.Executor() {
			public void run(ICommandSender c, String[] a) {
				String action = arg(a, 0, "");
				PaperPlugin p = a.length > 1 ? PaperPlugins.get(a[1]) : null;
				if (action.equals("list")) {
					plugins(c);
				} else if (p == null) {
					msg(c, "&cUsage: /plugin <list|enable|disable|reload> <name>");
				} else if (action.equals("reload")) {
					restart(c, p);
				} else if (action.equals("enable")) {
					msg(c, PaperPlugins.enable(p) ? "&aEnabled " + p.name : "&cFailed to enable " + p.name);
				} else if (action.equals("disable")) {
					PaperPlugins.disable(p);
					msg(c, "&cDisabled " + p.name);
				} else {
					msg(c, "&cUsage: /plugin <list|enable|disable|reload> <name>");
				}
			}
		});
		any("reload rl bukkit:reload bukkit:rl", 2, new ModCommands.Executor() {
			public void run(ICommandSender c, String[] a) {
				reload(c);
			}
		});
		any("paper", 2, new ModCommands.Executor() {
			public void run(ICommandSender c, String[] a) {
				if (arg(a, 0, "").equals("reload")) {
					reload(c);
				} else if (arg(a, 0, "").equals("version")) {
					version(c);
				} else {
					msg(c, "&6/paper <reload|version>");
				}
			}
		});
		any("tps", 0, new ModCommands.Executor() {
			public void run(ICommandSender c, String[] a) {
				double ms = mspt();
				msg(c, "&6TPS: &a" + round(ms <= 50.0D ? 20.0D : 1000.0D / ms) + " &6(" + round(ms) + " ms per tick)");
			}
		});
		any("timings", 2, new ModCommands.Executor() {
			public void run(ICommandSender c, String[] a) {
				msg(c, "&6Tick time: &a" + round(mspt()) + " ms");
				for (WorldServer w : server.worldServers) {
					if (w != null && !w.playerEntities.isEmpty()) {
						msg(c, "&6Dimension " + w.provider.getDimensionId() + ": &a" + w.loadedEntityList.size()
								+ " entities, " + w.loadedTileEntityList.size() + " tile entities");
					}
				}
			}
		});
		any("save-all", 2, new ModCommands.Executor() {
			public void run(ICommandSender c, String[] a) {
				server.getConfigurationManager().saveAllPlayerData();
				server.saveAllWorlds(false);
				msg(c, "Saved the world");
			}
		});
		any("save-off", 2, new ModCommands.Executor() {
			public void run(ICommandSender c, String[] a) {
				saving(false);
				msg(c, "Turned off world auto-saving");
			}
		});
		any("save-on", 2, new ModCommands.Executor() {
			public void run(ICommandSender c, String[] a) {
				saving(true);
				msg(c, "Turned on world auto-saving");
			}
		});
		any("broadcast bc", 2, new ModCommands.Executor() {
			public void run(ICommandSender c, String[] a) {
				StringBuilder sb = new StringBuilder("&6[&4Broadcast&6] &a");
				for (String word : a) {
					sb.append(word).append(' ');
				}
				server.getConfigurationManager()
						.sendChatMsg(new ChatComponentText(sb.toString().replace('&', '\u00a7')));
			}
		});

		player("gmc", 2, new PlayerCommand() {
			public void run(EntityPlayerMP p, String[] a) {
				gamemode(p, WorldSettings.GameType.CREATIVE);
			}
		});
		player("gms", 2, new PlayerCommand() {
			public void run(EntityPlayerMP p, String[] a) {
				gamemode(p, WorldSettings.GameType.SURVIVAL);
			}
		});
		player("gma", 2, new PlayerCommand() {
			public void run(EntityPlayerMP p, String[] a) {
				gamemode(p, WorldSettings.GameType.ADVENTURE);
			}
		});
		player("gmsp", 2, new PlayerCommand() {
			public void run(EntityPlayerMP p, String[] a) {
				gamemode(p, WorldSettings.GameType.SPECTATOR);
			}
		});
		player("gm", 2, new PlayerCommand() {
			public void run(EntityPlayerMP p, String[] a) {
				String m = arg(a, 0, "");
				if (m.equals("0") || m.startsWith("su") || m.equals("s")) {
					gamemode(p, WorldSettings.GameType.SURVIVAL);
				} else if (m.equals("1") || m.startsWith("c")) {
					gamemode(p, WorldSettings.GameType.CREATIVE);
				} else if (m.equals("2") || m.startsWith("a")) {
					gamemode(p, WorldSettings.GameType.ADVENTURE);
				} else if (m.equals("3") || m.startsWith("sp")) {
					gamemode(p, WorldSettings.GameType.SPECTATOR);
				} else {
					msg(p, "&cUsage: /gm <0|1|2|3>");
				}
			}
		});

		player("heal", 2, new PlayerCommand() {
			public void run(EntityPlayerMP p, String[] a) {
				p.setHealth(p.getMaxHealth());
				p.getFoodStats().addStats(20, 20.0F);
				p.extinguish();
				p.clearActivePotions();
				msg(p, "&6You have been healed.");
			}
		});
		player("feed eat", 2, new PlayerCommand() {
			public void run(EntityPlayerMP p, String[] a) {
				p.getFoodStats().addStats(20, 20.0F);
				msg(p, "&6Your appetite was sated.");
			}
		});
		player("fly", 2, new PlayerCommand() {
			public void run(EntityPlayerMP p, String[] a) {
				p.capabilities.allowFlying = !p.capabilities.allowFlying;
				if (!p.capabilities.allowFlying) {
					p.capabilities.isFlying = false;
				}
				p.sendPlayerAbilities();
				msg(p, "&6Fly mode &c" + (p.capabilities.allowFlying ? "enabled" : "disabled"));
			}
		});
		player("god", 2, new PlayerCommand() {
			public void run(EntityPlayerMP p, String[] a) {
				p.capabilities.disableDamage = !p.capabilities.disableDamage;
				p.sendPlayerAbilities();
				msg(p, "&6God mode &c" + (p.capabilities.disableDamage ? "enabled" : "disabled"));
			}
		});
		player("speed", 2, new PlayerCommand() {
			public void run(EntityPlayerMP p, String[] a) {
				int n;
				try {
					n = Math.max(1, Math.min(10, Integer.parseInt(arg(a, 0, ""))));
				} catch (NumberFormatException e) {
					msg(p, "&cUsage: /speed <1-10>  (1 is normal)");
					return;
				}
				if (p.capabilities.isFlying) {
					p.capabilities.setFlySpeed(0.05F * n);
				} else {
					p.capabilities.setPlayerWalkSpeed(0.1F * n);
				}
				p.sendPlayerAbilities();
				msg(p, "&6Set " + (p.capabilities.isFlying ? "fly" : "walk") + " speed to &c" + n);
			}
		});
		player("repair fix", 2, new PlayerCommand() {
			public void run(EntityPlayerMP p, String[] a) {
				ItemStack held = p.getHeldItem();
				if (held == null || !held.isItemStackDamageable()) {
					msg(p, "&cThat item can't be repaired.");
					return;
				}
				held.setItemDamage(0);
				p.inventoryContainer.detectAndSendChanges();
				msg(p, "&6Item repaired.");
			}
		});
		player("hat", 2, new PlayerCommand() {
			public void run(EntityPlayerMP p, String[] a) {
				ItemStack held = p.getHeldItem();
				if (held == null) {
					msg(p, "&cHold something first.");
					return;
				}
				ItemStack old = p.inventory.armorInventory[3];
				p.inventory.armorInventory[3] = held;
				p.inventory.mainInventory[p.inventory.currentItem] = old;
				p.inventoryContainer.detectAndSendChanges();
				msg(p, "&6Enjoy your new hat!");
			}
		});
		player("enderchest ec", 2, new PlayerCommand() {
			public void run(EntityPlayerMP p, String[] a) {
				p.displayGUIChest(p.getInventoryEnderChest());
			}
		});
		player("workbench wb craft", 2, new PlayerCommand() {
			public void run(EntityPlayerMP p, String[] a) {
				p.displayGui(new IInteractionObject() {
					public String getName() {
						return "container.crafting";
					}

					public boolean hasCustomName() {
						return false;
					}

					public IChatComponent getDisplayName() {
						return new ChatComponentText("Crafting");
					}

					public Container createContainer(InventoryPlayer inv, EntityPlayer who) {
						World w = who.worldObj;
						return new ContainerWorkbench(inv, w, new BlockPos(who)) {
							@Override
							public boolean canInteractWith(EntityPlayer pl) {
								return true;
							}
						};
					}

					public String getGuiID() {
						return "minecraft:crafting_table";
					}
				});
			}
		});
		player("ping", 0, new PlayerCommand() {
			public void run(EntityPlayerMP p, String[] a) {
				msg(p, "Ping: &a" + p.ping + " ms");
			}
		});

		player("spawn", 0, new PlayerCommand() {
			public void run(EntityPlayerMP p, String[] a) {
				WorldServer w = server.worldServers[0];
				NBTTagCompound saved = data();
				if (saved.hasKey("spawn", 10)) {
					teleport(p, saved.getCompoundTag("spawn"));
					return;
				}
				BlockPos sp = w.getTopSolidOrLiquidBlock(w.getSpawnPoint());
				NBTTagCompound t = location(p);
				t.setInteger("dim", 0);
				t.setDouble("x", sp.getX() + 0.5D);
				t.setDouble("y", sp.getY());
				t.setDouble("z", sp.getZ() + 0.5D);
				teleport(p, t);
			}
		});
		player("setspawn", 2, new PlayerCommand() {
			public void run(EntityPlayerMP p, String[] a) {
				if (p.dimension != 0) {
					msg(p, "&cSet the spawn in the overworld.");
					return;
				}
				data().setTag("spawn", location(p));
				server.worldServers[0].setSpawnPoint(new BlockPos(p));
				msg(p, "&6Spawn location set.");
			}
		});
		player("sethome", 0, new PlayerCommand() {
			public void run(EntityPlayerMP p, String[] a) {
				String name = arg(a, 0, "home");
				child(child(data(), "homes"), p.getName()).setTag(name, location(p));
				msg(p, "&6Home &c" + name + "&6 set.");
			}
		});
		player("home", 0, new PlayerCommand() {
			public void run(EntityPlayerMP p, String[] a) {
				NBTTagCompound homes = child(child(data(), "homes"), p.getName());
				String name = arg(a, 0, "home");
				if (homes.hasKey(name, 10)) {
					teleport(p, homes.getCompoundTag(name));
				} else {
					msg(p, "&6Homes: &f" + list(homes));
				}
			}
		});
		player("delhome", 0, new PlayerCommand() {
			public void run(EntityPlayerMP p, String[] a) {
				child(child(data(), "homes"), p.getName()).removeTag(arg(a, 0, "home"));
				msg(p, "&6Home &c" + arg(a, 0, "home") + "&6 removed.");
			}
		});
		player("setwarp", 2, new PlayerCommand() {
			public void run(EntityPlayerMP p, String[] a) {
				if (a.length == 0) {
					msg(p, "&cUsage: /setwarp <name>");
					return;
				}
				child(data(), "warps").setTag(arg(a, 0, ""), location(p));
				msg(p, "&6Warp &c" + arg(a, 0, "") + "&6 set.");
			}
		});
		player("warp", 0, new PlayerCommand() {
			public void run(EntityPlayerMP p, String[] a) {
				NBTTagCompound warps = child(data(), "warps");
				if (a.length > 0 && warps.hasKey(arg(a, 0, ""), 10)) {
					teleport(p, warps.getCompoundTag(arg(a, 0, "")));
				} else {
					msg(p, "&6Warps: &f" + list(warps));
				}
			}
		});
		player("delwarp", 2, new PlayerCommand() {
			public void run(EntityPlayerMP p, String[] a) {
				child(data(), "warps").removeTag(arg(a, 0, ""));
				msg(p, "&6Warp removed.");
			}
		});
		player("back", 0, new PlayerCommand() {
			public void run(EntityPlayerMP p, String[] a) {
				NBTTagCompound last = BACK.get(p.getName());
				if (last == null) {
					msg(p, "&cNowhere to go back to.");
				} else {
					teleport(p, last);
				}
			}
		});
		player("tpa", 0, new PlayerCommand() {
			public void run(EntityPlayerMP p, String[] a) {
				EntityPlayerMP to = a.length > 0 ? find(p, a[0]) : null;
				if (to == null || to == p) {
					msg(p, "&cUsage: /tpa <other player>");
					return;
				}
				TPA.put(to.getName(), p.getName());
				TPA_TIME.put(to.getName(), Long.valueOf(System.currentTimeMillis()));
				msg(to, "&c" + p.getName() + "&6 wants to teleport to you. &a/tpaccept &6or &c/tpdeny");
				msg(p, "&6Request sent.");
			}
		});
		player("tpaccept", 0, new PlayerCommand() {
			public void run(EntityPlayerMP p, String[] a) {
				String from = TPA.remove(p.getName());
				Long when = TPA_TIME.remove(p.getName());
				if (from == null || System.currentTimeMillis() - when.longValue() > 60000L) {
					msg(p, "&cNo pending request.");
					return;
				}
				EntityPlayerMP who = find(p, from);
				if (who != null) {
					teleport(who, location(p));
				}
			}
		});
		player("tpdeny", 0, new PlayerCommand() {
			public void run(EntityPlayerMP p, String[] a) {
				TPA.remove(p.getName());
				TPA_TIME.remove(p.getName());
				msg(p, "&6Request denied.");
			}
		});

		any("spigot", 2, new ModCommands.Executor() {
			public void run(ICommandSender c, String[] a) {
				if (arg(a, 0, "").equals("reload")) {
					reload(c);
				} else {
					msg(c, "&cUsage: /spigot reload");
				}
			}
		});
		any("stop", 4, new ModCommands.Executor() {
			public void run(ICommandSender c, String[] a) {
				msg(c, "Stopping the server");
				shutdown("Server closed");
			}
		});
		any("restart", 4, new ModCommands.Executor() {
			public void run(ICommandSender c, String[] a) {
				shutdown("Server is restarting");
			}
		});
		any("setidletimeout", 3, new ModCommands.Executor() {
			public void run(ICommandSender c, String[] a) {
				try {
					int minutes = Math.max(0, Integer.parseInt(arg(a, 0, "")));
					server.setPlayerIdleTimeout(minutes);
					msg(c, "Successfully set the idle timeout to " + minutes + " minutes.");
				} catch (NumberFormatException e) {
					msg(c, "&cUsage: /setidletimeout <minutes>");
				}
			}
		});

		PaperAccess.register(s);
		PaperPlugins.enableAll(s);
	}
}
