package com.supermartijn642.packedup.storage;

import com.google.common.collect.Lists;
import com.supermartijn642.packedup.BackpackItem;
import com.supermartijn642.packedup.PackedUp;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.inventory.ItemStackHelper;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.util.NonNullList;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;

/**
 * Created 2/8/2020 by SuperMartijn642
 */
public class BackpackInventory {

    private final boolean remote;
    private final ArrayList<ItemStack> stacks = new ArrayList<>();

    private final int inventoryIndex;
    public Set<Integer> bagsInThisBag = new HashSet<>();
    public Set<Integer> bagsDirectlyInThisBag = new HashSet<>();
    public Set<Integer> bagsThisBagIsIn = new HashSet<>();
    public Set<Integer> bagsThisBagIsDirectlyIn = new HashSet<>();
    public int layer;
    private boolean readFailed;
    private boolean dirty;

    public BackpackInventory(boolean remote, int inventoryIndex, int slots, Set<Integer> bagsInThisBag, Set<Integer> bagsThisBagIsIn, int layer){
        this.remote = remote;
        this.inventoryIndex = inventoryIndex;
        for(int a = 0; a < slots; a++)
            this.stacks.add(ItemStack.EMPTY);
        this.bagsInThisBag.addAll(bagsInThisBag);
        this.bagsThisBagIsIn.addAll(bagsThisBagIsIn);
        this.layer = layer;
    }

    public BackpackInventory(boolean remote, int inventoryIndex, int slots){
        this.remote = remote;
        this.inventoryIndex = inventoryIndex;
        for(int a = 0; a < slots; a++)
            this.stacks.add(ItemStack.EMPTY);
    }

    public BackpackInventory(boolean remote, int inventoryIndex){
        this.remote = remote;
        this.inventoryIndex = inventoryIndex;
    }

    public int getInventoryIndex(){
        return this.inventoryIndex;
    }

    public ItemStack getStackInSlot(int slot){
        return this.stacks.get(slot);
    }

    public ItemStack extractItem(int slot, int amount){
        this.readFailed = false;
        this.markDirty();
        ItemStack stack = this.stacks.get(slot);
        int count = Math.min(amount, stack.getCount());
        ItemStack result = stack.copy();
        stack.shrink(count);

        if(!this.remote)
            this.checkExtractedBags();
        result.setCount(count);
        return result;
    }

    public boolean isItemValid(ItemStack stack){
        if(stack.getItem() instanceof BackpackItem && !this.isBagAllowed(stack))
            return false;

        if(stack.getItem() instanceof BlockItem && ((BlockItem)stack.getItem()).getBlock() instanceof ShulkerBoxBlock && stack.hasTag()){
            CompoundNBT compound = stack.getTag().getCompound("BlockEntityTag");
            if(compound.contains("Items", 9)){
                NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
                ItemStackHelper.loadAllItems(compound, items);
                for(ItemStack stack1 : items)
                    if(stack1.getItem() instanceof BackpackItem)
                        return false;
            }
        }
        return true;
    }

    private static boolean canStack(ItemStack stack1, ItemStack stack2){
        return stack1.isEmpty() || stack2.isEmpty() || (stack1.getItem() == stack2.getItem() && stack1.getDamageValue() == stack2.getDamageValue() && ItemStack.isSameIgnoreDurability(stack1, stack2));
    }

    public void save(File file){
        // Don't overwrite a file which could not be read until the contents change
        if(this.readFailed)
            return;

        CompoundNBT compound = new CompoundNBT();
        compound.putInt("stacks", this.stacks.size());
        for(int slot = 0; slot < this.stacks.size(); slot++)
            compound.put("stack" + slot, this.stacks.get(slot).save(new CompoundNBT()));
        compound.putIntArray("bagsInThisBag", Lists.newArrayList(this.bagsInThisBag));
        compound.putIntArray("bagsThisBagIsIn", Lists.newArrayList(this.bagsThisBagIsIn));
        compound.putIntArray("bagsDirectlyInThisBag", Lists.newArrayList(this.bagsDirectlyInThisBag));
        compound.putIntArray("bagsThisBagIsDirectlyIn", Lists.newArrayList(this.bagsThisBagIsDirectlyIn));
        compound.putInt("layer", this.layer);
        // Write to a temporary file first, so the old file stays intact when writing fails
        Path path = file.toPath();
        Path tempPath = path.resolveSibling(path.getFileName() + ".tmp");
        try{
            CompressedStreamTools.write(compound, tempPath.toFile());
            try{
                Files.move(tempPath, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            }catch(AtomicMoveNotSupportedException e){
                Files.move(tempPath, path, StandardCopyOption.REPLACE_EXISTING);
            }
            this.dirty = false;
        }catch(IOException e){
            PackedUp.LOGGER.error("Failed to save backpack inventory file '" + path + "'!", e);
            try{
                Files.deleteIfExists(tempPath);
            }catch(IOException ignore){
            }
        }
    }

    public void load(File file){
        CompoundNBT compound;
        try{
            compound = CompressedStreamTools.read(file);
            if(compound == null)
                throw new IOException("File '" + file + "' does not exist!");
        }catch(Exception e){
            Path path = file.toPath();
            PackedUp.LOGGER.error("Failed to read backpack inventory file '" + path + "', it will not be overwritten until the backpack's contents change!", e);
            this.readFailed = true;
            // Keep a copy of the first damaged file
            Path corruptPath = path.resolveSibling(path.getFileName() + ".corrupt");
            try{
                if(Files.exists(path) && !Files.exists(corruptPath))
                    Files.copy(path, corruptPath);
            }catch(IOException e2){
                PackedUp.LOGGER.error("Failed to copy damaged backpack inventory file '" + path + "' to '" + corruptPath + "'!", e2);
            }
            return;
        }
        // Write the file again in the current format
        if(!compound.contains("stacks"))
            this.markDirty();
        this.stacks.clear();
        int size = compound.contains("stacks") ? compound.getInt("stacks") : compound.contains("rows") ? compound.getInt("rows") * 9 : compound.getInt("slots"); // Do this for compatibility with older versions
        for(int slot = 0; slot < size; slot++)
            this.stacks.add(ItemStack.of(compound.getCompound("stack" + slot)));
        this.bagsInThisBag.clear();
        Arrays.stream(compound.getIntArray("bagsInThisBag")).forEach(this.bagsInThisBag::add);
        this.bagsThisBagIsIn.clear();
        Arrays.stream(compound.getIntArray("bagsThisBagIsIn")).forEach(this.bagsThisBagIsIn::add);
        this.bagsDirectlyInThisBag.clear();
        Arrays.stream(compound.getIntArray("bagsDirectlyInThisBag")).forEach(this.bagsDirectlyInThisBag::add);
        this.bagsThisBagIsDirectlyIn.clear();
        Arrays.stream(compound.getIntArray("bagsThisBagIsDirectlyIn")).forEach(this.bagsThisBagIsDirectlyIn::add);
        this.layer = compound.getInt("layer");
    }

    public void setStackInSlot(int slot, ItemStack stack){
        this.readFailed = false;
        this.markDirty();
        this.stacks.set(slot, stack);

        if(!this.remote)
            this.checkExtractedBags();

        if(!this.remote && stack.getItem() instanceof BackpackItem && stack.getOrCreateTag().contains("packedup:invIndex")){
            int index = stack.getOrCreateTag().getInt("packedup:invIndex");
            if(!this.bagsDirectlyInThisBag.contains(index))
                BackpackStorageManager.onInsert(index, this.inventoryIndex);
        }
    }

    private void checkExtractedBags(){
        if(this.bagsDirectlyInThisBag.isEmpty())
            return;

        List<Integer> extracted = null;
        for(int index : this.bagsDirectlyInThisBag){
            if(BackpackStorageManager.getInventory(index) == null)
                continue;
            boolean contains = false;
            for(ItemStack stack : this.stacks){
                if(stack.getItem() instanceof BackpackItem && stack.getOrCreateTag().contains("packedup:invIndex")
                    && stack.getOrCreateTag().getInt("packedup:invIndex") == index){
                    contains = true;
                    break;
                }
            }
            if(!contains){
                if(extracted == null)
                    extracted = new ArrayList<>();
                extracted.add(index);
            }
        }
        if(extracted != null){
            for(int index : extracted)
                BackpackStorageManager.onExtract(index, this.inventoryIndex);
        }
    }

    public int adjustSize(int rows, int columns){
        int slots = rows * columns;
        while(this.stacks.size() < slots){
            this.stacks.add(ItemStack.EMPTY);
            this.markDirty();
        }

        // Move stacks outside the configured size into empty slots
        int emptySlot = 0;
        for(int slot = slots; slot < this.stacks.size(); slot++){
            ItemStack stack = this.stacks.get(slot);
            if(stack.isEmpty())
                continue;
            while(emptySlot < slot && !this.stacks.get(emptySlot).isEmpty())
                emptySlot++;
            if(emptySlot < slot){
                this.stacks.set(emptySlot, stack);
                this.stacks.set(slot, ItemStack.EMPTY);
                this.markDirty();
            }
        }

        // Add rows for the stacks which didn't fit
        int lastNonEmpty = this.stacks.size() - 1;
        while(lastNonEmpty >= slots && this.stacks.get(lastNonEmpty).isEmpty())
            lastNonEmpty--;
        rows = Math.max(rows, (lastNonEmpty + columns) / columns);

        // Fill up the last row
        while(this.stacks.size() < rows * columns){
            this.stacks.add(ItemStack.EMPTY);
            this.markDirty();
        }
        return rows;
    }

    public List<ItemStack> getStacks(){
        return this.stacks;
    }

    public void markDirty(){
        this.dirty = true;
    }

    public boolean isDirty(){
        return this.dirty;
    }

    private boolean isBagAllowed(ItemStack bag){
        int maxLayers = BackpackStorageManager.maxLayers.get();
        if(maxLayers != -1 && this.layer >= maxLayers)
            return false;
        if(!bag.getOrCreateTag().contains("packedup:invIndex"))
            return true;
        int index = bag.getOrCreateTag().getInt("packedup:invIndex");
        if(index == this.inventoryIndex || this.bagsThisBagIsIn.contains(index))
            return false;
        // Account for the bags inside the inserted bag
        return maxLayers == -1 || this.remote || this.layer + 1 + BackpackStorageManager.getDepth(index, maxLayers) <= maxLayers;
    }
}
