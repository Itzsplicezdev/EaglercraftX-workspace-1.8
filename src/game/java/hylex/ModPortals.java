package hylex;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.BlockPortal;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;


public final class ModPortals {

	private static final Map<Entity, long[]> STATE = new HashMap<Entity, long[]>();

	private ModPortals() {
	}


	private static Block lookup(String name) {
		if (name == null || name.isEmpty()) {
			return null;
		}
		Block b = GeneratedBlocks.byId(name);
		return b != null ? b : Block.getBlockFromName(name);
	}

	static Block frameBlock(ModDimension d) {
		if (!d.frameLooked) {
			d.frameLooked = true;
			d.frameCache = lookup(d.portalFrame);
		}
		return d.frameCache;
	}

	static Block portalBlock(ModDimension d) {
		if (!d.portalLooked) {
			d.portalLooked = true;
			d.portalCache = lookup(d.portalBlock);
		}
		return d.portalCache;
	}

	public static ModDimension forPortalBlock(Block block) {
		for (int dim = 3; dim <= 127; ++dim) {
			ModDimension d = ModDimensions.get(dim);
			if (d != null && portalBlock(d) == block) {
				return d;
			}
		}
		return null;
	}

	private static boolean isEmpty(World w, BlockPos p, Block portal) {
		Block b = w.getBlockState(p).getBlock();
		return b.getMaterial() == Material.air || b == Blocks.fire || b == portal;
	}


	public static final class Frame {
		public final EnumFacing.Axis axis;
		public final BlockPos origin;
		public final int width, height;

		Frame(EnumFacing.Axis axis, BlockPos origin, int width, int height) {
			this.axis = axis;
			this.origin = origin;
			this.width = width;
			this.height = height;
		}

		public BlockPos cell(int i, int j) {
			return this.axis == EnumFacing.Axis.X ? this.origin.add(i, j, 0) : this.origin.add(0, j, i);
		}
	}

	public static Frame detect(World w, BlockPos start, ModDimension d, EnumFacing.Axis axis) {
		Block frame = frameBlock(d);
		Block portal = portalBlock(d);
		if (frame == null || portal == null || !isEmpty(w, start, portal)) {
			return null;
		}
		EnumFacing neg = axis == EnumFacing.Axis.X ? EnumFacing.WEST : EnumFacing.NORTH;
		EnumFacing pos = axis == EnumFacing.Axis.X ? EnumFacing.EAST : EnumFacing.SOUTH;
		BlockPos p = start;
		for (int g = 0; g < 22 && isEmpty(w, p.down(), portal); ++g) {
			p = p.down();
		}
		if (w.getBlockState(p.down()).getBlock() != frame) {
			return null;
		}
		int left = 0;
		while (left < 22) {
			BlockPos n = p.offset(neg, left + 1);
			if (!(isEmpty(w, n, portal) && w.getBlockState(n.down()).getBlock() == frame)) {
				break;
			}
			++left;
		}
		if (w.getBlockState(p.offset(neg, left + 1)).getBlock() != frame) {
			return null;
		}
		int right = 0;
		while (right < 22) {
			BlockPos n = p.offset(pos, right + 1);
			if (!(isEmpty(w, n, portal) && w.getBlockState(n.down()).getBlock() == frame)) {
				break;
			}
			++right;
		}
		if (w.getBlockState(p.offset(pos, right + 1)).getBlock() != frame) {
			return null;
		}
		int width = left + right + 1;
		if (width < d.portalMinWidth || width > 21) {
			return null;
		}
		BlockPos origin = p.offset(neg, left);
		int height = 0;
		for (; height < 22; ++height) {
			boolean ok = w.getBlockState(origin.offset(neg).up(height)).getBlock() == frame
					&& w.getBlockState(origin.offset(pos, width).up(height)).getBlock() == frame;
			for (int i = 0; ok && i < width; ++i) {
				ok = isEmpty(w, origin.offset(pos, i).up(height), portal);
			}
			if (!ok) {
				break;
			}
		}
		if (height < d.portalMinHeight || height > 21) {
			return null;
		}
		for (int i = 0; i < width; ++i) {
			if (w.getBlockState(origin.offset(pos, i).up(height)).getBlock() != frame) {
				return null;
			}
		}
		return new Frame(axis, origin, width, height);
	}

	public static Frame detectAny(World w, BlockPos start, ModDimension d) {
		Frame f = detect(w, start, d, EnumFacing.Axis.X);
		return f != null ? f : detect(w, start, d, EnumFacing.Axis.Z);
	}

	private static void fill(World w, Frame f, ModDimension d) {
		IBlockState state = portalBlock(d).getDefaultState().withProperty(BlockPortal.AXIS, f.axis);
		for (int i = 0; i < f.width; ++i) {
			for (int j = 0; j < f.height; ++j) {
				w.setBlockState(f.cell(i, j), state, 2);
			}
		}
	}

	public static boolean intact(World w, BlockPos pos, ModDimension d) {
		Frame f = detectAny(w, pos, d);
		if (f == null) {
			return false;
		}
		Block portal = portalBlock(d);
		for (int i = 0; i < f.width; ++i) {
			for (int j = 0; j < f.height; ++j) {
				if (w.getBlockState(f.cell(i, j)).getBlock() != portal) {
					return false;
				}
			}
		}
		return true;
	}


	private static boolean isIgniter(ItemStack stack, ModDimension d) {
		if (stack == null || d.igniters.length == 0) {
			return false;
		}
		ResourceLocation rl = (ResourceLocation) Item.itemRegistry.getNameForObject(stack.getItem());
		if (rl == null) {
			return false;
		}
		for (int i = 0; i < d.igniters.length; ++i) {
			if (d.igniters[i].equals(rl.getResourcePath()) || d.igniters[i].equals(rl.toString())) {
				return true;
			}
		}
		return false;
	}


	public static boolean tryLight(World w, BlockPos clicked, EnumFacing side, ItemStack stack, EntityPlayer player) {
		Block hit = w.getBlockState(clicked).getBlock();
		for (int dim = 3; dim <= 127; ++dim) {
			ModDimension d = ModDimensions.get(dim);
			if (d == null || portalBlock(d) == null || !isIgniter(stack, d) || frameBlock(d) != hit) {
				continue;
			}
			Frame f = detectAny(w, clicked.offset(side), d);
			if (f == null) {
				continue;
			}
			if (!w.isRemote) {
				fill(w, f, d);
				w.playSoundEffect((double) clicked.getX() + 0.5D, (double) clicked.getY() + 0.5D,
						(double) clicked.getZ() + 0.5D, "fire.ignite", 1.0F, w.rand.nextFloat() * 0.4F + 0.8F);
				d.hooks.onPortalLit(w, f.origin, player);
			}
			return true;
		}
		return false;
	}



	public static void collide(World world, BlockPos pos, Entity entity, ModDimension d) {
		if (world.isRemote || entity.ridingEntity != null || entity.riddenByEntity != null) {
			return;
		}
		if (entity.timeUntilPortal > 0) {
			entity.timeUntilPortal = entity.getPortalCooldown();
			return;
		}
		long now = world.getTotalWorldTime();
		long[] s = STATE.get(entity);
		if (s == null || now - s[1] > 4L) {
			s = new long[] { 0L, now };
			if (STATE.size() > 64) {
				for (Iterator<Map.Entry<Entity, long[]>> it = STATE.entrySet().iterator(); it.hasNext();) {
					if (now - it.next().getValue()[1] > 40L) {
						it.remove();
					}
				}
			}
			STATE.put(entity, s);
		}
		s[1] = now;
		++s[0];
		if (s[0] >= (long) entity.getMaxInPortalTime()) {
			STATE.remove(entity);
			entity.timeUntilPortal = entity.getPortalCooldown();
			int from = world.provider.getDimensionId();
			int to = from == d.id ? d.returnDim : d.id;
			if (d.hooks.allowTravel(entity, from, to)) {
				entity.travelToDimension(to);
			}
		}
	}



	public static void arrive(Entity entity, int fromDim, int toDim, WorldServer dest, ModDimension d, float yaw) {
		ModDimension target = ModDimensions.get(toDim);
		ModDimension hookDef = target != null ? target : d;
		BlockPos custom = hookDef.hooks.arrivalPoint(entity, dest, fromDim);
		if (custom != null) {
			stand(entity, (double) custom.getX() + 0.5D, (double) custom.getY(), (double) custom.getZ() + 0.5D, yaw);
			return;
		}
		if (portalBlock(d) == null || frameBlock(d) == null) {
			BlockPos top = dest.getTopSolidOrLiquidBlock(new BlockPos(entity.posX, 0.0D, entity.posZ));
			stand(entity, entity.posX, (double) top.getY(), entity.posZ, yaw);
			return;
		}
		BlockPos portal = findPortal(dest, entity.posX, entity.posZ, d);
		if (portal == null) {
			portal = build(dest, entity, d, target != null);
		}
		Frame f = detectAny(dest, portal, d);
		double x = (double) portal.getX() + 0.5D, y = (double) portal.getY(), z = (double) portal.getZ() + 0.5D;
		if (f != null) {
			double mid = (double) f.width / 2.0D;
			BlockPos o = f.origin;
			if (f.axis == EnumFacing.Axis.X) {
				x = (double) o.getX() + mid;
				z = (double) o.getZ() + 1.5D;
				if (!dest.isAirBlock(new BlockPos(x, y, z))) {
					z = (double) o.getZ() - 0.5D;
				}
			} else {
				z = (double) o.getZ() + mid;
				x = (double) o.getX() + 1.5D;
				if (!dest.isAirBlock(new BlockPos(x, y, z))) {
					x = (double) o.getX() - 0.5D;
				}
			}
			y = (double) o.getY();
		}
		stand(entity, x, y, z, yaw);
	}

	private static void stand(Entity e, double x, double y, double z, float yaw) {
		e.setLocationAndAngles(x, y, z, yaw, e.rotationPitch);
		e.motionX = e.motionY = e.motionZ = 0.0D;
		e.fallDistance = 0.0F;
	}

	private static BlockPos findPortal(WorldServer w, double x, double z, ModDimension d) {
		Block portal = portalBlock(d);
		int cx = MathHelper.floor_double(x), cz = MathHelper.floor_double(z);
		double best = -1.0D;
		BlockPos found = null;
		for (int dx = -16; dx <= 16; ++dx) {
			for (int dz = -16; dz <= 16; ++dz) {
				int top = Math.min(255, w.getHeight(new BlockPos(cx + dx, 0, cz + dz)).getY() + 8);
				for (int y = top; y >= 0; --y) {
					BlockPos p = new BlockPos(cx + dx, y, cz + dz);
					if (w.getBlockState(p).getBlock() == portal) {
						while (w.getBlockState(p.down()).getBlock() == portal) {
							p = p.down();
						}
						double dist = (double) (dx * dx + dz * dz);
						if (best < 0.0D || dist < best) {
							best = dist;
							found = p;
						}
						break;
					}
				}
			}
		}
		return found;
	}

	private static boolean solidGround(WorldServer w, BlockPos below) {
		Material m = w.getBlockState(below).getBlock().getMaterial();
		return m.isSolid() && !m.isLiquid();
	}

	private static BlockPos findSpot(WorldServer w, int cx, int cz) {
		for (int r = 0; r <= 48; r += 3) {
			for (int dx = -r; dx <= r; dx += 3) {
				for (int dz = -r; dz <= r; dz += 3) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
						continue;
					}
					BlockPos top = w.getHeight(new BlockPos(cx + dx, 0, cz + dz));
					if (top.getY() > 4 && top.getY() < 240 && solidGround(w, top.down())) {
						return top;
					}
				}
			}
		}
		return null;
	}

	private static BlockPos build(WorldServer w, Entity entity, ModDimension d, boolean destIsCustom) {
		int cx = MathHelper.floor_double(entity.posX), cz = MathHelper.floor_double(entity.posZ);
		BlockPos spot = findSpot(w, cx, cz);
		if (spot == null) {
			int y = destIsCustom ? d.platformY : Math.max(w.func_181545_F() + 1, 64);
			spot = new BlockPos(cx, y, cz);
			IBlockState floor = d.hooks.platformBlock(w);
			for (int dx = -4; dx <= 5; ++dx) {
				for (int dz = -4; dz <= 4; ++dz) {
					w.setBlockState(spot.add(dx, -1, dz), floor, 2);
				}
			}
		}
		Block frame = frameBlock(d);
		IBlockState portalState = portalBlock(d).getDefaultState().withProperty(BlockPortal.AXIS, EnumFacing.Axis.X);
		IBlockState air = Blocks.air.getDefaultState();
		for (int i = -2; i <= 3; ++i) {
			for (int k = -2; k <= 2; ++k) {
				for (int j = 0; j <= 4; ++j) {
					w.setBlockState(spot.add(i, j, k), air, 2);
				}
				if (k != 0 && !solidGround(w, spot.add(i, -1, k))) {
					w.setBlockState(spot.add(i, -1, k), d.hooks.platformBlock(w), 2);
				}
			}
		}
		for (int i = -1; i <= 2; ++i) {
			for (int j = -1; j <= 3; ++j) {
				boolean edge = i == -1 || i == 2 || j == -1 || j == 3;
				w.setBlockState(spot.add(i, j, 0), edge ? frame.getDefaultState() : portalState, 2);
			}
		}
		d.hooks.onPortalBuilt(w, spot);
		return spot;
	}
}
