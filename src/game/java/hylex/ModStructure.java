package hylex;

import net.minecraft.block.Block;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockLog;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

public final class ModStructure {

	static final int GROUND = 0, SKY = 1, WATER = 2, SEAFLOOR = 3;

	final String id;
	final int w, h, l;
	private final String[] paletteNames;
	private final String[] segments;

	int dim;
	String[] biomes = { "all" };
	float chance = 0.02F;
	int placement = GROUND;
	int offsetY;
	boolean rotate = true;
	boolean carveAir;
	String foundationName = "";
	int minY = 100, maxY = 160;
	final int salt;

	private short[] cells;
	private IBlockState[] states; 
	private String[] chestKind, chestId;
	private IBlockState foundation;
	private boolean resolved;

	public ModStructure(String id, int w, int h, int l, String[] palette, String[] segments) {
		this.id = id;
		this.w = w;
		this.h = h;
		this.l = l;
		this.paletteNames = palette;
		this.segments = segments;
		this.salt = id.hashCode() * 0x9E3779B1;
	}

	public String getId() {
		return this.id;
	}

	public int getHeight() {
		return this.h;
	}

	public ModStructure config(int dim, String[] biomes, float chance, String placement, int offsetY, boolean rotate,
			boolean carveAir, String foundation, int minY, int maxY) {
		this.dim = dim;
		this.biomes = biomes;
		this.chance = Math.max(0.0F, Math.min(1.0F, chance));
		this.placement = "sky".equals(placement) ? SKY
				: ("water".equals(placement) ? WATER : ("seafloor".equals(placement) ? SEAFLOOR : GROUND));
		this.offsetY = offsetY;
		this.rotate = rotate;
		this.carveAir = carveAir;
		this.foundationName = foundation == null ? "" : foundation;
		this.minY = minY;
		this.maxY = Math.max(minY, maxY);
		return this;
	}

	private static IBlockState parse(String entry) {
		if (entry.equals("?")) {
			return null;
		}
		int c = entry.lastIndexOf(':');
		String name = c < 0 ? entry : entry.substring(0, c);
		int meta = 0;
		if (c >= 0) {
			try {
				meta = Integer.parseInt(entry.substring(c + 1));
			} catch (NumberFormatException e) {
				name = entry; 
			}
		}
		Block b = ModBiome.lookup(name);
		if (b == null || (b == Blocks.air && !name.endsWith("air"))) {
			System.out.println("[Hylex] structure block '" + entry + "' does not exist, leaving that spot untouched");
			return null;
		}
		try {
			return b.getStateFromMeta(meta);
		} catch (RuntimeException e) {
			return b.getDefaultState();
		}
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	private static IBlockState chest(String facing) {
		IBlockState s = Blocks.chest.getDefaultState();
		try {
			return s.withProperty(BlockChest.FACING, EnumFacing.valueOf(facing.toUpperCase()));
		} catch (RuntimeException e) {
			return s;
		}
	}

	private void resolve() {
		if (this.resolved) {
			return;
		}
		this.resolved = true;
		ModRules.ensure(); 
		this.cells = StructureCodec.decode(this.segments, this.w * this.h * this.l);
		this.states = new IBlockState[this.paletteNames.length];
		this.chestKind = new String[this.paletteNames.length];
		this.chestId = new String[this.paletteNames.length];
		for (int i = 0; i < this.states.length; ++i) {
			String e = this.paletteNames[i];
			if (e.startsWith("@")) {
				String[] p = e.substring(1).split(":");
				this.chestKind[i] = p[0];
				this.chestId[i] = p.length > 1 ? p[1] : "";
				this.states[i] = chest(p.length > 2 ? p[2] : "north");
				continue;
			}
			IBlockState s = parse(e);
			if (s != null && s.getBlock() == Blocks.air && !this.carveAir) {
				s = null;
			}
			this.states[i] = s;
		}
		if (!this.foundationName.isEmpty()) {
			Block f = ModBiome.lookup(this.foundationName);
			this.foundation = f == null ? null : f.getDefaultState();
		}
	}

	int sizeX(int rot) {
		return (rot & 1) == 0 ? this.w : this.l;
	}

	int sizeZ(int rot) {
		return (rot & 1) == 0 ? this.l : this.w;
	}

	private int rx(int rot, int lx, int lz) {
		return rot == 1 ? this.l - 1 - lz : (rot == 2 ? this.w - 1 - lx : (rot == 3 ? lz : lx));
	}

	private int rz(int rot, int lx, int lz) {
		return rot == 1 ? lx : (rot == 2 ? this.l - 1 - lz : (rot == 3 ? this.w - 1 - lx : lz));
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	static IBlockState rotateState(IBlockState state, int rot) {
		if (rot == 0) {
			return state;
		}
		for (Object key : state.getProperties().keySet()) {
			IProperty p = (IProperty) key;
			Comparable v = state.getValue(p);
			Comparable nv = null;
			if (v instanceof EnumFacing) {
				EnumFacing f = (EnumFacing) v;
				if (f.getAxis().isHorizontal()) {
					for (int i = 0; i < rot; ++i) {
						f = f.rotateY();
					}
					nv = f;
				}
			} else if ((rot & 1) == 1) {
				if (v == BlockLog.EnumAxis.X) {
					nv = BlockLog.EnumAxis.Z;
				} else if (v == BlockLog.EnumAxis.Z) {
					nv = BlockLog.EnumAxis.X;
				} else if (v == EnumFacing.Axis.X) {
					nv = EnumFacing.Axis.Z;
				} else if (v == EnumFacing.Axis.Z) {
					nv = EnumFacing.Axis.X;
				}
			}
			if (nv != null && p.getAllowedValues().contains(nv)) {
				state = state.withProperty(p, nv);
			}
		}
		return state;
	}

	void paste(World world, int rot, int minX, int y0, int minZ, int wx0, int wz0, int wx1, int wz1) {
		this.resolve();
		for (int lz = 0; lz < this.l; ++lz) {
			for (int lx = 0; lx < this.w; ++lx) {
				int wx = minX + this.rx(rot, lx, lz), wz = minZ + this.rz(rot, lx, lz);
				if (wx < wx0 || wx > wx1 || wz < wz0 || wz > wz1) {
					continue;
				}
				if (this.foundation != null) {
					IBlockState first = this.states[this.cells[lz * this.w + lx]];
					if (first != null && first.getBlock() != Blocks.air) {
						this.fillFoundation(world, wx, y0 - 1, wz);
					}
				}
				for (int ly = 0; ly < this.h; ++ly) {
					int y = y0 + ly;
					if (y < 0 || y > 255) {
						continue;
					}
					int pi = this.cells[(ly * this.l + lz) * this.w + lx];
					IBlockState s = this.states[pi];
					if (s != null) {
						BlockPos pos = new BlockPos(wx, y, wz);
						world.setBlockState(pos, rotateState(s, rot), 2);
						if (this.chestKind[pi] != null) {
							ModLoot.fillChest(world, pos, this.chestKind[pi].equals("fixed"), this.chestId[pi]);
						}
					}
				}
			}
		}
	}


	void erase(World world, int rot, int minX, int y0, int minZ) {
		this.resolve();
		IBlockState air = Blocks.air.getDefaultState();
		for (int lz = 0; lz < this.l; ++lz) {
			for (int lx = 0; lx < this.w; ++lx) {
				int wx = minX + this.rx(rot, lx, lz), wz = minZ + this.rz(rot, lx, lz);
				for (int ly = 0; ly < this.h; ++ly) {
					int y = y0 + ly;
					int pi = this.cells[(ly * this.l + lz) * this.w + lx];
					if (y < 0 || y > 255 || this.states[pi] == null || this.states[pi].getBlock() == Blocks.air) {
						continue;
					}
					BlockPos pos = new BlockPos(wx, y, wz);
					if (!world.isBlockLoaded(pos)) {
						continue;
					}
					if (this.chestKind[pi] != null) {
						TileEntity te = world.getTileEntity(pos);
						if (te instanceof IInventory) {
							((IInventory) te).clear();
						}
					}
					world.setBlockState(pos, air, 2);
				}
			}
		}
	}

	private void fillFoundation(World world, int x, int top, int z) {
		for (int y = top; y > 0 && y > top - 24; --y) {
			BlockPos p = new BlockPos(x, y, z);
			Block b = world.getBlockState(p).getBlock();
			if (b.getMaterial().isSolid() && !b.getMaterial().isReplaceable()) {
				return;
			}
			world.setBlockState(p, this.foundation, 2);
		}
	}
}
