package com.supermartijn642.packedup.storage;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import com.supermartijn642.packedup.BackpackItem;
import com.supermartijn642.packedup.BackpackType;
import com.supermartijn642.packedup.PackedUp;
import com.supermartijn642.papyrus.api.value.Size;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;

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

        if(stack.getItem() instanceof BlockItem && ((BlockItem)stack.getItem()).getBlock() instanceof ShulkerBoxBlock && stack.has(DataComponents.CONTAINER)){
            ItemContainerContents container = stack.get(DataComponents.CONTAINER);
            // Check whether the container contains a backpack
            if(container != null){
                for(ItemStackTemplate template : container.nonEmptyItems()){
                    Holder<Item> item = template.item();
                    if(item.isBound() && item.value() instanceof BackpackItem)
                        return false;
                }
            }
        }
        if(stack.has(DataComponents.BUNDLE_CONTENTS)){
            BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
            // Check whether the bundle contains a backpack
            if(bundle != null){
                for(ItemStackTemplate template : bundle.items()){
                    Holder<Item> item = template.item();
                    if(item.isBound() && item.value() instanceof BackpackItem)
                        return false;
                }
            }
        }
        return true;
    }

    private static boolean canStack(ItemStack stack1, ItemStack stack2){
        return ItemStack.isSameItemSameComponents(stack1, stack2);
    }

    public void save(Path path, HolderLookup.Provider provider){
        // Don't overwrite a file which could not be read until the contents change
        if(this.readFailed)
            return;

        CompoundTag compound = new CompoundTag();
        compound.putInt("stacks", this.stacks.size());
        for(int slot = 0; slot < this.stacks.size(); slot++)
            if(!this.stacks.get(slot).isEmpty())
                compound.put("stack" + slot, ItemStack.CODEC.encodeStart(provider.createSerializationContext(NbtOps.INSTANCE), this.stacks.get(slot)).getOrThrow());
        compound.putIntArray("bagsInThisBag", this.bagsInThisBag.stream().mapToInt(Integer::intValue).toArray());
        compound.putIntArray("bagsThisBagIsIn", this.bagsThisBagIsIn.stream().mapToInt(Integer::intValue).toArray());
        compound.putIntArray("bagsDirectlyInThisBag", this.bagsDirectlyInThisBag.stream().mapToInt(Integer::intValue).toArray());
        compound.putIntArray("bagsThisBagIsDirectlyIn", this.bagsThisBagIsDirectlyIn.stream().mapToInt(Integer::intValue).toArray());
        compound.putInt("layer", this.layer);
        // Add the data version the file was written in, so it can be used by DataFixerUpper when loading backpack inventories
        compound.putInt("version", SharedConstants.getCurrentVersion().dataVersion().version());
        // Write to a temporary file first, so the old file stays intact when writing fails
        Path tempPath = path.resolveSibling(path.getFileName() + ".tmp");
        try{
            NbtIo.write(compound, tempPath);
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

    public void load(Path path, HolderLookup.Provider provider){
        CompoundTag compound;
        try{
            compound = NbtIo.read(path);
            if(compound == null)
                throw new IOException("File '" + path + "' does not exist!");
        }catch(Exception e){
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
        // Obtain data version the inventory was written in, if not present, assume Minecraft 1.20.4
        int dataVersion = compound.getIntOr("version", 3700);
        // Write the file again in the current format
        if(dataVersion != SharedConstants.getCurrentVersion().dataVersion().version() || !compound.contains("stacks"))
            this.markDirty();
        this.stacks.clear();
        int size = compound.getInt("stacks").or(() -> compound.getInt("rows").map(i -> i * 9)).or(() -> compound.getInt("slots")).orElse(0); // Do this for compatibility with older versions
        for(int slot = 0; slot < size; slot++){
            ItemStack stack = compound.getCompound("stack" + slot)
                .map(tag -> (CompoundTag)DataFixers.getDataFixer().update(References.ITEM_STACK, new Dynamic<>(provider.createSerializationContext(NbtOps.INSTANCE), tag), dataVersion, SharedConstants.getCurrentVersion().dataVersion().version()).getValue())
                .map(tag -> ItemStack.CODEC.decode(provider.createSerializationContext(NbtOps.INSTANCE), tag))
                .filter(DataResult::isSuccess)
                .map(result -> result.getOrThrow().getFirst())
                .orElse(ItemStack.EMPTY);
            this.stacks.add(stack);
        }
        this.bagsInThisBag.clear();
        Arrays.stream(compound.getIntArray("bagsInThisBag").orElseGet(() -> new int[0])).forEach(this.bagsInThisBag::add);
        this.bagsThisBagIsIn.clear();
        Arrays.stream(compound.getIntArray("bagsThisBagIsIn").orElseGet(() -> new int[0])).forEach(this.bagsThisBagIsIn::add);
        this.bagsDirectlyInThisBag.clear();
        Arrays.stream(compound.getIntArray("bagsDirectlyInThisBag").orElseGet(() -> new int[0])).forEach(this.bagsDirectlyInThisBag::add);
        this.bagsThisBagIsDirectlyIn.clear();
        Arrays.stream(compound.getIntArray("bagsThisBagIsDirectlyIn").orElseGet(() -> new int[0])).forEach(this.bagsThisBagIsDirectlyIn::add);
        this.layer = compound.getIntOr("layer", 0);
    }

    public void setStackInSlot(int slot, ItemStack stack){
        this.readFailed = false;
        this.markDirty();
        this.stacks.set(slot, stack);

        if(!this.remote)
            this.checkExtractedBags();

        if(!this.remote && stack.getItem() instanceof BackpackItem && stack.has(BackpackItem.INVENTORY_ID)){
            //noinspection DataFlowIssue
            int index = stack.get(BackpackItem.INVENTORY_ID);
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
                //noinspection DataFlowIssue
                if(stack.getItem() instanceof BackpackItem && stack.has(BackpackItem.INVENTORY_ID)
                    && stack.get(BackpackItem.INVENTORY_ID) == index){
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

    public Size adjustSize(int rows, int columns){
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

        // Make space for the stacks which didn't fit, only add the rows which are needed at the maximum width
        int usedSlots = this.stacks.size();
        while(usedSlots > slots && this.stacks.get(usedSlots - 1).isEmpty())
            usedSlots--;
        rows = Math.max(rows, (usedSlots + BackpackType.MAX_COLUMNS - 1) / BackpackType.MAX_COLUMNS);
        columns = Math.max(columns, (usedSlots + rows - 1) / rows);

        // Fill up the last row
        while(this.stacks.size() < rows * columns){
            this.stacks.add(ItemStack.EMPTY);
            this.markDirty();
        }
        return new Size(rows, columns);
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

    public static boolean isLayerAllowed(int layer, int maxLayers){
        return maxLayers == -1 || layer < maxLayers;
    }

    private boolean isBagAllowed(ItemStack bag){
        int maxLayers = BackpackStorageManager.maxLayers.get();
        if(!isLayerAllowed(this.layer, maxLayers))
            return false;
        if(!bag.has(BackpackItem.INVENTORY_ID))
            return true;
        //noinspection DataFlowIssue
        int index = bag.get(BackpackItem.INVENTORY_ID);
        if(index == this.inventoryIndex || this.bagsThisBagIsIn.contains(index))
            return false;
        // Account for the bags inside the inserted bag
        return maxLayers == -1 || this.remote || this.layer + 1 + BackpackStorageManager.getDepth(index, maxLayers) <= maxLayers;
    }
}
