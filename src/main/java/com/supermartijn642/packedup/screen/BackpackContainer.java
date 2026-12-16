package com.supermartijn642.packedup.screen;

import com.supermartijn642.core.gui.BaseContainer;
import com.supermartijn642.packedup.BackpackItem;
import com.supermartijn642.packedup.BackpackType;
import com.supermartijn642.packedup.PackedUp;
import com.supermartijn642.packedup.PackedUpCommon;
import com.supermartijn642.packedup.storage.BackpackInventory;
import com.supermartijn642.packedup.storage.BackpackStorageManager;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.Set;

/**
 * Created 2/7/2020 by SuperMartijn642
 */
public class BackpackContainer extends BaseContainer {

    public final BackpackType type;
    public final int rows, columns;
    public final int bagSlot;
    public final Component bagName;
    public final BackpackInventory inventory;

    public BackpackContainer(Player player, int bagSlot, Component bagName, int inventoryIndex, BackpackType type, int rows, int columns, Set<Integer> bagsInThisBag, Set<Integer> bagsThisBagIsIn, int layer){
        super(PackedUp.container, player);
        this.bagSlot = bagSlot;
        this.bagName = bagName;
        this.type = type;
        this.rows = rows;
        this.columns = columns;

        this.inventory = player.level().isClientSide() ?
            new BackpackInventory(true, inventoryIndex, rows * columns, bagsInThisBag, bagsThisBagIsIn, layer) :
            BackpackStorageManager.getInventory(inventoryIndex);

        this.addSlots();
    }

    @Override
    protected void addSlots(Player player){
        // Backpack slots
        int startX = Math.max(0, 9 - this.columns) * 18 / 2 + 8;
        int startY = 17;
        for(int row = 0; row < this.rows; row++){
            for(int column = 0; column < this.columns; column++){
                int x = startX + 18 * column, y = startY + 18 * row, index = row * this.columns + column;
                this.addSlot(new BackpackSlot(this.inventory, index, x, y));
            }
        }

        // Player slots
        startX = Math.max(0, this.columns - 9) * 18 / 2 + 8;
        startY += this.rows * 18 + 13;
        this.addPlayerSlots(startX, startY);
    }

    @Override
    protected void addPlayerSlots(int x, int y){
        // player
        for(int row = 0; row < 3; row++){
            for(int column = 0; column < 9; column++){
                if(this.bagSlot == row * 9 + column + 9)
                    this.addSlot(new Slot(this.player.getInventory(), row * 9 + column + 9, x + 18 * column, y + 18 * row, Slot.Section.INVENTORY) {
                        @Override
                        public boolean mayPickup(Player player){
                            return false;
                        }
                    });
                else
                    this.addSlot(new Slot(this.player.getInventory(), row * 9 + column + 9, x + 18 * column, y + 18 * row, Slot.Section.INVENTORY));
            }
        }

        // hot bar
        for(int column = 0; column < 9; column++){
            if(this.bagSlot == column)
                this.addSlot(new Slot(this.player.getInventory(), column, x + 18 * column, y + 58, Slot.Section.HOTBAR) {
                    @Override
                    public boolean mayPickup(Player player){
                        return false;
                    }
                });
            else
                this.addSlot(new Slot(this.player.getInventory(), column, x + 18 * column, y + 58, Slot.Section.HOTBAR));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index){
        ItemStack returnStack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if(slot.hasItem()){
            ItemStack slotStack = slot.getItem();
            returnStack = slotStack.copy();
            int slots = this.rows * this.columns;
            if(index < slots){
                if(!this.moveItemStackTo(slotStack, slots, this.slots.size(), true))
                    return ItemStack.EMPTY;
            }else if(!this.moveItemStackTo(slotStack, 0, slots, false))
                return ItemStack.EMPTY;

            if(slotStack.isEmpty())
                slot.set(ItemStack.EMPTY);
            else
                slot.setChanged();
        }

        return returnStack;
    }

    @Override
    public void clicked(int slot, int buttonNum, ContainerInput input, Player player){
        if(input == ContainerInput.SWAP && buttonNum == this.bagSlot)
            return;
        // Vanilla's bundle interaction doesn't check whether the backpack may be placed
        if(input == ContainerInput.PICKUP && slot >= 0 && slot < this.rows * this.columns
            && this.getCarried().getItem() instanceof BackpackItem
            && this.getSlot(slot).getItem().has(DataComponents.BUNDLE_CONTENTS))
            return;
        if(input == ContainerInput.PICKUP && buttonNum == 1 && slot >= 0){
            ItemStack stack = this.getSlot(slot).getItem();
            if(stack.getItem() instanceof BackpackItem){
                int playerSlot = slot - this.rows * this.columns;
                if(playerSlot >= 0)
                    playerSlot += playerSlot < 27 ? 9 : -27;
                if(!player.level().isClientSide())
                    PackedUpCommon.openBackpackInventory(stack, player, playerSlot < 0 ? this.bagSlot : playerSlot, playerSlot < 0 ? this.inventory.getInventoryIndex() : -1);
                return;
            }
        }
        super.clicked(slot, buttonNum, input, player);
    }

    @Override
    public void removed(Player player){
        super.removed(player);
        // Other mods may change stacks without notifying the slot
        if(!player.level().isClientSide())
            this.inventory.markDirty();
    }
}
