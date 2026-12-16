package hylex;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.biome.BiomeGenBase;

public final class ModRules {

	private static boolean loaded;
	private static final List<Rule> RULES = new ArrayList<Rule>();

	private ModRules() {
	}

	static void ensure() {
		if (!loaded) {
			loaded = true;
			GeneratedRules.registerAll();
		}
	}

	public static final class Action {
		final String verb;
		final ModItems.Spec spec;
		final String text;

		Action(String verb, ModItems.Spec spec, String text) {
			this.verb = verb;
			this.spec = spec;
			this.text = text;
		}
	}

	static final class Trigger {
		String kind, entity;
		ModItems.Spec spec;
	}

	public static final class Rule {
		final String id;
		final boolean structure;
		final String[] biomes; 
		final String structureId;
		ModItems.Spec[] requires = new ModItems.Spec[0];
		boolean any;
		String where = "inventory";
		String deny = "You cannot enter here without the right items.";
		Action[] enter, leave;
		boolean once;
		Trigger[] removeOn = new Trigger[0];
		boolean near;
		int radius = 64;
		String removeMessage = "";

		Rule(String id, boolean structure, String target) {
			this.id = id;
			this.structure = structure;
			this.structureId = structure ? target : null;
			this.biomes = structure ? null : new String[] { target };
		}

		public Rule requires(String[] specs, boolean any, String where, String message) {
			List<ModItems.Spec> l = new ArrayList<ModItems.Spec>();
			for (String s : specs) {
				ModItems.Spec sp = ModItems.parse(s);
				if (sp != null) {
					l.add(sp);
				}
			}
			this.requires = l.toArray(new ModItems.Spec[0]);
			this.any = any;
			this.where = where;
			if (message != null && !message.isEmpty()) {
				this.deny = message;
			}
			return this;
		}

		public Rule onEnter(String[] actions) {
			this.enter = parseActions(actions);
			return this;
		}

		public Rule onLeave(String[] actions) {
			this.leave = parseActions(actions);
			return this;
		}

		public Rule oncePerPlayer(boolean once) {
			this.once = once;
			return this;
		}

		/** triggers: death, equip:<item>, use:<item>, kill:<entity>. scope: inside or near (within radius blocks). */
		public Rule removeOn(String[] triggers, String scope, int radius, String message) {
			List<Trigger> l = new ArrayList<Trigger>();
			for (String t : triggers) {
				Trigger tr = new Trigger();
				int c = t.indexOf(':');
				tr.kind = c < 0 ? t : t.substring(0, c);
				String arg = c < 0 ? "" : t.substring(c + 1);
				if (tr.kind.equals("kill")) {
					tr.entity = ModBiomes.norm(arg);
				} else if (tr.kind.equals("equip") || tr.kind.equals("use")) {
					tr.spec = ModItems.parse(arg);
					if (tr.spec == null) {
						continue;
					}
				} else if (!tr.kind.equals("death")) {
					System.out.println("[Hylex] rule '" + this.id + "': unknown removeOn '" + t + "', ignored");
					continue;
				}
				l.add(tr);
			}
			this.removeOn = l.toArray(new Trigger[0]);
			this.near = "near".equals(scope);
			this.radius = Math.max(1, radius);
			this.removeMessage = message == null ? "" : message;
			return this;
		}

		public boolean passes(EntityPlayer p) {
			if (this.requires.length == 0) {
				return true;
			}
			for (ModItems.Spec s : this.requires) {
				boolean has = ModItems.count(p, s, this.where) >= s.count;
				if (this.any && has) {
					return true;
				}
				if (!this.any && !has) {
					return false;
				}
			}
			return !this.any;
		}

		public String denyMessage() {
			return this.deny;
		}
	}

	public static Rule structure(String ruleId, String structureId) {
		Rule r = new Rule(ruleId, true, structureId);
		RULES.add(r);
		return r;
	}

	public static Rule biome(String ruleId, String biome) {
		Rule r = new Rule(ruleId, false, ModBiomes.norm(biome));
		RULES.add(r);
		return r;
	}

	static List<Rule> forStructure(String id) {
		List<Rule> out = new ArrayList<Rule>();
		for (int i = 0; i < RULES.size(); ++i) {
			Rule r = RULES.get(i);
			if (r.structure && r.structureId.equals(id)) {
				out.add(r);
			}
		}
		return out;
	}

	static List<Rule> forBiome(BiomeGenBase b) {
		List<Rule> out = new ArrayList<Rule>();
		for (int i = 0; i < RULES.size(); ++i) {
			Rule r = RULES.get(i);
			if (!r.structure && ModBiomes.matches(b, r.biomes)) {
				out.add(r);
			}
		}
		return out;
	}


	static Action[] parseActions(String[] raw) {
		List<Action> l = new ArrayList<Action>();
		for (String a : raw) {
			int c = a.indexOf(':');
			String verb = c < 0 ? a : a.substring(0, c).trim().toLowerCase();
			String rest = c < 0 ? "" : a.substring(c + 1);
			if (verb.equals("message")) {
				l.add(new Action(verb, null, rest.trim()));
			} else if (verb.equals("give") || verb.equals("take")) {
				ModItems.Spec s = ModItems.parse(rest);
				if (s != null) {
					l.add(new Action(verb, s, null));
				}
			} else {
				System.out.println("[Hylex] unknown action '" + a + "' (use give:, take: or message:), ignored");
			}
		}
		return l.toArray(new Action[0]);
	}

	public static void tell(EntityPlayerMP p, String text) {
		p.addChatComponentMessage(new ChatComponentText(text.replaceAll("&([0-9a-fk-or])", "\u00a7$1")));
	}

	static void run(EntityPlayerMP p, Action[] actions) {
		if (actions == null) {
			return;
		}
		for (Action a : actions) {
			if (a.verb.equals("message")) {
				tell(p, a.text);
			} else if (a.verb.equals("give")) {
				ModItems.give(p, a.spec.stack(a.spec.count));
			} else {
				ModItems.take(p, a.spec, a.spec.count);
			}
		}
	}


	private static boolean matches(Trigger t, String kind, ItemStack stack, EntityLivingBase victim) {
		if (!t.kind.equals(kind)) {
			return false;
		}
		if (kind.equals("equip") || kind.equals("use")) {
			return t.spec.matches(stack);
		}
		if (kind.equals("kill")) {
			String n = ModBiomes.norm(EntityList.getEntityString(victim) == null ? "" : EntityList.getEntityString(victim));
			return t.entity.equals("any") || n.equals(t.entity) || n.equals("hylex" + t.entity);
		}
		return true;
	}


	static void trigger(EntityPlayerMP p, ModStructures.Instance inside, String kind, ItemStack stack,
			EntityLivingBase victim) {
		Set<String> done = new HashSet<String>();
		for (int i = 0; i < RULES.size(); ++i) {
			Rule r = RULES.get(i);
			if (!r.structure || r.removeOn.length == 0) {
				continue;
			}
			boolean hit = false;
			for (Trigger t : r.removeOn) {
				if (matches(t, kind, stack, victim)) {
					hit = true;
					break;
				}
			}
			if (!hit) {
				continue;
			}
			List<ModStructures.Instance> targets = new ArrayList<ModStructures.Instance>();
			if (r.near) {
				targets.addAll(ModStructures.instancesNear(p.worldObj, p.dimension, p.posX, p.posZ, r.radius, r.structureId));
			} else if (inside != null && inside.getStructureId().equals(r.structureId)) {
				targets.add(inside);
			}
			for (ModStructures.Instance in : targets) {
				if (done.add(in.key)) {
					ModStructures.remove(p.worldObj, in, kind);
					if (!r.removeMessage.isEmpty()) {
						tell(p, r.removeMessage);
					}
				}
			}
		}
	}
}
