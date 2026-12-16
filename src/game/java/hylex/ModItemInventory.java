package hylex;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

public class ModItemInventory extends InventoryBasic {

	private static final String KEY = "HylexItems";

	private final EntityPlayer player;
	private final ItemStack original;
	private final Item item;
	private final int slot;
	private boolean loading = true;

	public ModItemInventory(ItemStack stack, String title, int size) {
		this(null, stack, title, size);
	}

	public ModItemInventory(EntityPlayer player, ItemStack stack, String title, int size) {
		super(title, true, size);
		this.player = player;
		this.original = stack;
		this.item = stack.getItem();
		int found = -1;
		if (player != null) {
			ItemStack[] main = player.inventory.mainInventory;
			for (int i = 0; i < main.length; ++i) {
				if (main[i] == stack) {
					found = i;
					break;
				}
			}
		}
		this.slot = found;
		NBTTagCompound tag = stack.getTagCompound();
		if (tag != null && tag.hasKey(KEY, 9)) {
			NBTTagList list = tag.getTagList(KEY, 10);
			for (int i = 0; i < list.tagCount(); ++i) {
				NBTTagCompound entry = list.getCompoundTagAt(i);
				int index = entry.getByte("Slot") & 255;
				if (index < size) {
					this.setInventorySlotContents(index, ItemStack.loadItemStackFromNBT(entry));
				}
			}
		}
		this.loading = false;
	}

	private ItemStack target() {
		if (this.player == null) {
			return this.original;
		}
		ItemStack[] main = this.player.inventory.mainInventory;
		if (this.slot >= 0 && main[this.slot] != null && main[this.slot].getItem() == this.item) {
			return main[this.slot];
		}
		for (int i = 0; i < main.length; ++i) {
			if (main[i] != null && main[i].getItem() == this.item) {
				return main[i];
			}
		}
		return this.original;
	}

	private void save() {
		if (this.loading) {
			return;
		}
		NBTTagList list = new NBTTagList();
		for (int i = 0; i < this.getSizeInventory(); ++i) {
			ItemStack content = this.getStackInSlot(i);
			if (content != null) {
				NBTTagCompound entry = new NBTTagCompound();
				entry.setByte("Slot", (byte) i);
				content.writeToNBT(entry);
				list.appendTag(entry);
			}
		}
		ItemStack target = this.target();
		NBTTagCompound tag = target.getTagCompound();
		if (tag == null) {
			tag = new NBTTagCompound();
			target.setTagCompound(tag);
		}
		tag.setTag(KEY, list);
	}

	@Override
	public void markDirty() {
		super.markDirty();
		this.save();
	}

	@Override
	public void closeInventory(EntityPlayer closing) {
		super.closeInventory(closing);
		this.save();
	}
}