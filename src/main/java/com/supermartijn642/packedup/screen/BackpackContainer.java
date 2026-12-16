package com.supermartijn642.packedup.screen;

import com.supermartijn642.core.gui.BaseContainer;
import com.supermartijn642.packedup.BackpackItem;
import com.supermartijn642.packedup.BackpackType;
import com.supermartijn642.packedup.PackedUp;
import com.supermartijn642.packedup.PackedUpCommon;
import com.supermartijn642.packedup.storage.BackpackInventory;
import com.supermartijn642.packedup.storage.BackpackStorageManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.container.ClickType;
import net.minecraft.inventory.container.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;

import java.util.Set;

/**
 * Created 2/7/2020 by SuperMartijn642
 */
public class BackpackContainer extends BaseContainer {

    public final BackpackType type;
    public final int rows, columns;
    public final int bagSlot;
    public final ITextComponent bagName;
    public final BackpackInventory inventory;

    public BackpackContainer(PlayerEntity player, int bagSlot, ITextComponent bagName, int inventoryIndex, BackpackType type, int rows, int columns, Set<Integer> bagsInThisBag, Set<Integer> bagsThisBagIsIn, int layer){
        super(PackedUp.container, player);
        this.bagSlot = bagSlot;
        this.bagName = bagName;
        this.type = type;
        this.rows = rows;
        this.columns = columns;

        this.inventory = player.level.isClientSide ?
            new BackpackInventory(true, inventoryIndex, rows * columns, bagsInThisBag, bagsThisBagIsIn, layer) :
            BackpackStorageManager.getInventory(inventoryIndex);

        this.addSlots();
    }

    @Override
    protected void addSlots(PlayerEntity player){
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
                    this.addSlot(new Slot(this.player.inventory, row * 9 + column + 9, x + 18 * column, y + 18 * row) {
                        @Override
                        public boolean mayPickup(PlayerEntity player){
                            return false;
                        }
                    });
                else
                    this.addSlot(new Slot(this.player.inventory, row * 9 + column + 9, x + 18 * column, y + 18 * row));
            }
        }

        // hot bar
        for(int column = 0; column < 9; column++){
            if(this.bagSlot == column)
                this.addSlot(new Slot(this.player.inventory, column, x + 18 * column, y + 58) {
                    @Override
                    public boolean mayPickup(PlayerEntity player){
                        return false;
                    }
                });
            else
                this.addSlot(new Slot(this.player.inventory, column, x + 18 * column, y + 58));
        }
    }

    @Override
    public ItemStack quickMoveStack(PlayerEntity player, int index){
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
    public ItemStack clicked(int index, int dragType, ClickType clickType, PlayerEntity player){
        if(clickType == ClickType.SWAP && dragType == this.bagSlot)
            return ItemStack.EMPTY;
        if(clickType == ClickType.PICKUP && dragType == 1 && index >= 0){
            ItemStack stack = this.getSlot(index).getItem();
            if(stack.getItem() instanceof BackpackItem){
                int playerSlot = index - this.rows * this.columns;
                if(playerSlot >= 0)
                    playerSlot += playerSlot < 27 ? 9 : -27;
                if(!player.level.isClientSide)
                    PackedUpCommon.openBackpackInventory(stack, player, playerSlot < 0 ? this.bagSlot : playerSlot, playerSlot < 0 ? this.inventory.getInventoryIndex() : -1);
                return ItemStack.EMPTY;
            }
        }
        return super.clicked(index, dragType, clickType, player);
    }

    @Override
    public void removed(PlayerEntity player){
        super.removed(player);
        // Other mods may change stacks without notifying the slot
        if(!player.level.isClientSide)
            this.inventory.markDirty();
    }
}
