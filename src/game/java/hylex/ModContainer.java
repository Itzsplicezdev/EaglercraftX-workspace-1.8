package hylex;

import java.util.Arrays;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

public class ModContainer extends Container {

	private final ModGui gui;
	private final IInventory inv;
	private final EntityPlayer player;
	private final boolean temp;
	private final int[] data = new int[8];
	private final int[] sent = new int[8];
	private int customSlots;

	public ModContainer(ModGui gui, InventoryPlayer playerInv, IInventory inv, EntityPlayer player, boolean temp) {
		this.gui = gui;
		this.inv = inv;
		this.player = player;
		this.temp = temp;
		Arrays.fill(this.sent, Integer.MIN_VALUE);
		inv.openInventory(player);
		gui.addSlots(this);
		this.customSlots = this.inventorySlots.size();
		int y = gui.playerInvY();
		for (int row = 0; row < 3; ++row) {
			for (int col = 0; col < 9; ++col) {
				this.addSlotToContainer(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, y + row * 18));
			}
		}
		for (int col = 0; col < 9; ++col) {
			this.addSlotToContainer(new Slot(playerInv, col, 8 + col * 18, y + 58));
		}
		gui.onOpen(this, player);
	}

	public Slot addSlot(Slot slot) {
		return this.addSlotToContainer(slot);
	}

	public IInventory inventory() {
		return this.inv;
	}

	public EntityPlayer player() {
		return this.player;
	}

	public ModGui gui() {
		return this.gui;
	}

	public int getData(int index) {
		return this.data[index];
	}

	public void setData(int index, int value) {
		this.data[index] = value;
	}

	@Override
	public void detectAndSendChanges() {
		super.detectAndSendChanges();
		if (this.player.worldObj.isRemote) {
			return;
		}
		this.gui.onTick(this, this.player);
		for (int i = 0; i < this.data.length; ++i) {
			if (this.data[i] != this.sent[i]) {
				for (int j = 0; j < this.crafters.size(); ++j) {
					((ICrafting) this.crafters.get(j)).sendProgressBarUpdate(this, i, this.data[i]);
				}
				this.sent[i] = this.data[i];
			}
		}
	}

	@Override
	public void updateProgressBar(int id, int value) {
		if (id >= 0 && id < this.data.length) {
			this.data[id] = value;
		}
	}

	@Override
	public boolean enchantItem(EntityPlayer playerIn, int id) {
		this.gui.onButton(this, playerIn, id);
		return true;
	}

	@Override
	public boolean canInteractWith(EntityPlayer playerIn) {
		return this.gui.canUse(this, playerIn);
	}

	@Override
	public ItemStack transferStackInSlot(EntityPlayer playerIn, int index) {
		ItemStack result = null;
		Slot slot = (Slot) this.inventorySlots.get(index);
		if (slot != null && slot.getHasStack()) {
			ItemStack stack = slot.getStack();
			result = stack.copy();
			if (index < this.customSlots) {
				if (!this.mergeItemStack(stack, this.customSlots, this.inventorySlots.size(), true)) {
					return null;
				}
			} else if (!this.mergeItemStack(stack, 0, this.customSlots, false)) {
				return null;
			}
			if (stack.stackSize == 0) {
				slot.putStack((ItemStack) null);
			} else {
				slot.onSlotChanged();
			}
		}
		return result;
	}

	@Override
	public void onContainerClosed(EntityPlayer playerIn) {
		super.onContainerClosed(playerIn);
		this.gui.onClose(this, playerIn);
		if (!playerIn.worldObj.isRemote && this.temp) {
			for (int i = 0; i < this.inv.getSizeInventory(); ++i) {
				ItemStack stack = this.inv.getStackInSlot(i);
				if (stack != null) {
					this.inv.setInventorySlotContents(i, (ItemStack) null);
					ModItems.give(playerIn, stack);
				}
			}
		}
		this.inv.closeInventory(playerIn);
	}
}
