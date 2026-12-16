package com.supermartijn642.packedup;

import com.supermartijn642.core.CommonUtils;
import com.supermartijn642.core.TextComponents;
import com.supermartijn642.packedup.extensions.PackedUpPlayer;
import com.supermartijn642.packedup.screen.BackpackContainer;
import com.supermartijn642.packedup.storage.BackpackInventory;
import com.supermartijn642.packedup.storage.BackpackStorageManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Created 2/7/2020 by SuperMartijn642
 */
public class PackedUpCommon {

    public static void openBackpackInventory(ItemStack stack, Player player, int bagSlot){
        openBackpackInventory(stack, player, bagSlot, -1);
    }

    public static void openBackpackInventory(ItemStack stack, Player player, int bagSlot, int parentInventory){
        BackpackType type = ((BackpackItem)stack.getItem()).type;
        Component name = TextComponents.itemStack(stack).get();
        CompoundTag compound = stack.getOrCreateTag();
        if(!compound.contains("packedup:invIndex") || BackpackStorageManager.getInventory(compound.getInt("packedup:invIndex")) == null){
            compound.putInt("packedup:invIndex", BackpackStorageManager.createInventoryIndex(type));
            stack.setTag(compound);
            if(parentInventory >= 0)
                BackpackStorageManager.onInsert(compound.getInt("packedup:invIndex"), parentInventory);
        }
        int inventoryIndex = compound.getInt("packedup:invIndex");
        BackpackInventory inventory = BackpackStorageManager.getInventory(inventoryIndex);
        int columns = type.getColumns();
        int rows = inventory.adjustSize(type.getRows(), columns);
        CommonUtils.openContainer(new BackpackContainer(player, bagSlot, name, inventoryIndex, type, rows, columns, inventory.bagsInThisBag, inventory.bagsThisBagIsIn, inventory.layer));
    }

    public static void onPlayerDeath(Player player){
        if(PackedUpConfig.keepBackpacksOnDeath.get()){
            List<ItemStack> stacksToBeSaved = new ArrayList<>();
            for(int index = 0; index < player.getInventory().getContainerSize(); index++){
                ItemStack stack = player.getInventory().getItem(index);
                if(!stack.isEmpty() && stack.getItem() instanceof BackpackItem){
                    stacksToBeSaved.add(stack.copy());
                    player.getInventory().setItem(index, ItemStack.EMPTY);
                }
            }
            ((PackedUpPlayer)player).packedupSetBackpacks(stacksToBeSaved);
        }
    }

    public static void onPlayerClone(Player newPlayer, Player oldPlayer){
        List<ItemStack> backpacks = ((PackedUpPlayer)oldPlayer).packedupGetBackpacks();
        if(backpacks != null){
            backpacks.forEach(newPlayer.getInventory()::placeItemBackInInventory);
            ((PackedUpPlayer)oldPlayer).packedupSetBackpacks(null);
        }
    }
}
