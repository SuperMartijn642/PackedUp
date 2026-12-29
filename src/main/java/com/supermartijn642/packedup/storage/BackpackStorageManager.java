package com.supermartijn642.packedup.storage;

import com.supermartijn642.core.CommonUtils;
import com.supermartijn642.core.util.Holder;
import com.supermartijn642.packedup.BackpackItem;
import com.supermartijn642.packedup.BackpackType;
import com.supermartijn642.packedup.PackedUp;
import com.supermartijn642.packedup.PackedUpConfig;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Created 2/7/2020 by SuperMartijn642
 */
@Mod.EventBusSubscriber
public class BackpackStorageManager {

    private static Path directory;
    private static long lastSaveTimestamp = 0;
    private static final HashMap<Integer,BackpackInventory> inventories = new HashMap<>();
    private static int inventoryIndex = 0;

    public static final Supplier<Integer> maxLayers = () -> getMaxLayers(PackedUpConfig.allowBagInBag.get(), PackedUpConfig.maxBagInBagLayer.get());

    public static int getMaxLayers(boolean allowBagInBag, int maxBagInBagLayer){
        return allowBagInBag ? maxBagInBagLayer : 0;
    }

    @SubscribeEvent
    public static void onLevelSave(LevelEvent.Save event){
        if(event.getLevel().isClientSide() || !(event.getLevel() instanceof Level) || (((Level)event.getLevel()).dimension() != Level.OVERWORLD && System.currentTimeMillis() - lastSaveTimestamp < 30000))
            return;
        save(event.getLevel().registryAccess());
    }

    @SubscribeEvent
    public static void onLevelLoad(LevelEvent.Load event){
        if(event.getLevel().isClientSide() || !(event.getLevel() instanceof Level) || ((Level)event.getLevel()).dimension() != Level.OVERWORLD)
            return;
        ServerLevel level = (ServerLevel)event.getLevel();
        directory = level.getServer().getWorldPath(LevelResource.ROOT).resolve("packedup/backpacks");
        load(level.registryAccess());
    }

    public static BackpackInventory getInventory(int index){
        BackpackInventory inventory = inventories.get(index);
        if(inventory == null){
            Path file = directory.resolve("inventory" + index + ".nbt");
            if(Files.exists(file)){
                inventory = new BackpackInventory(false, index);
                inventory.load(file, CommonUtils.getRegistryAccess());
                inventories.put(index, inventory);
            }
        }
        return inventory;
    }

    public static int createInventoryIndex(BackpackType type){
        int index = inventoryIndex++;
        BackpackInventory inventory = new BackpackInventory(false, index, type.getSlots());
        inventory.markDirty();
        inventories.put(index, inventory);

        // Write the inventory straight away to reserve the index
        try{
            Files.createDirectories(directory);
        }catch(IOException e){
            PackedUp.LOGGER.error("Failed to create backpack inventory directory '" + directory + "'!", e);
            return index;
        }
        inventory.save(directory.resolve("inventory" + index + ".nbt"), CommonUtils.getRegistryAccess());
        return index;
    }

    public static void save(HolderLookup.Provider provider){
        boolean createdDirectory = false;
        for(Map.Entry<Integer,BackpackInventory> entry : inventories.entrySet()){
            BackpackInventory inventory = entry.getValue();
            if(!inventory.isDirty())
                continue;
            if(!createdDirectory){
                try{
                    Files.createDirectories(directory);
                }catch(IOException e){
                    PackedUp.LOGGER.error("Failed to create backpack inventory directory '" + directory + "'!", e);
                    return;
                }
                createdDirectory = true;
            }
            inventory.save(directory.resolve("inventory" + entry.getKey() + ".nbt"), provider);
        }
        lastSaveTimestamp = System.currentTimeMillis();
    }

    public static void load(HolderLookup.Provider provider){
        inventories.clear();
        Holder<Integer> highest = new Holder<>(-1);
        Map<Integer,List<Set<Integer>>> storedBags = new HashMap<>();
        Map<Integer,Integer> storedLayers = new HashMap<>();
        if(Files.exists(directory)){
            try(Stream<Path> files = Files.list(directory)){
                files.forEach(file -> {
                    if(!Files.isRegularFile(file))
                        return;
                    String name = file.getFileName().toString();
                    if(!name.startsWith("inventory") || !name.endsWith(".nbt"))
                        return;
                    int index;
                    try{
                        index = Integer.parseInt(name.substring("inventory".length(), name.length() - ".nbt".length()));
                    }catch(NumberFormatException e){
                        return;
                    }
                    if(index > highest.get())
                        highest.set(index);

                    // for validation
                    BackpackInventory inventory = new BackpackInventory(false, index);
                    inventory.load(file, provider);
                    // Keep the stored relations to check whether they changed
                    storedBags.put(index, List.of(inventory.bagsThisBagIsIn, inventory.bagsThisBagIsDirectlyIn, inventory.bagsInThisBag, inventory.bagsDirectlyInThisBag));
                    storedLayers.put(index, inventory.layer);
                    inventory.bagsThisBagIsIn = new HashSet<>();
                    inventory.bagsThisBagIsDirectlyIn = new HashSet<>();
                    inventory.bagsInThisBag = new HashSet<>();
                    inventory.bagsDirectlyInThisBag = new HashSet<>();
                    inventory.layer = 0;
                    inventories.put(index, inventory);
                });
            }catch(IOException e){
                e.printStackTrace();
            }
        }

        inventoryIndex = highest.get() + 1;

        // validation
        for(Map.Entry<Integer,BackpackInventory> entry : inventories.entrySet()){
            BackpackInventory inventory = entry.getValue();
            for(ItemStack stack : inventory.getStacks()){
                if(stack.getItem() instanceof BackpackItem && stack.has(BackpackItem.INVENTORY_ID)){
                    //noinspection DataFlowIssue
                    int index = stack.get(BackpackItem.INVENTORY_ID);
                    if(!inventories.containsKey(index)){
                        stack.remove(BackpackItem.INVENTORY_ID);
                        inventory.markDirty();
                        continue;
                    }
                    inventory.bagsDirectlyInThisBag.add(index);
                    inventories.get(index).bagsThisBagIsDirectlyIn.add(entry.getKey());
                }
            }
        }

        for(Map.Entry<Integer,BackpackInventory> entry : inventories.entrySet()){
            BackpackInventory inventory = entry.getValue();
            inventory.layer = getBagsThisBagIsIn(entry.getKey(), inventory.bagsThisBagIsIn);
            getBagsInThisBag(entry.getKey(), inventory.bagsInThisBag);

            // Only write inventories whose relations changed
            List<Set<Integer>> bags = storedBags.get(entry.getKey());
            if(inventory.layer != storedLayers.get(entry.getKey())
                || !inventory.bagsThisBagIsIn.equals(bags.get(0))
                || !inventory.bagsThisBagIsDirectlyIn.equals(bags.get(1))
                || !inventory.bagsInThisBag.equals(bags.get(2))
                || !inventory.bagsDirectlyInThisBag.equals(bags.get(3)))
                inventory.markDirty();
        }

        save(provider);
        inventories.clear();
    }

    private static Integer getBagsThisBagIsIn(int index, Set<Integer> bags){
        if(getInventory(index) == null)
            return 0;

        int highest = 0;

        for(int id : getInventory(index).bagsThisBagIsDirectlyIn){
            if(!bags.contains(id)){
                bags.add(id);
                highest = Math.max(highest, getBagsThisBagIsIn(id, bags)) + 1;
            }
        }

        return highest;
    }

    private static void getBagsInThisBag(int index, Set<Integer> bags){
        if(getInventory(index) == null)
            return;

        for(int id : getInventory(index).bagsDirectlyInThisBag){
            if(!bags.contains(id)){
                bags.add(id);
                getBagsInThisBag(id, bags);
            }
        }
    }

    public static int getDepth(int index, int limit){
        if(limit <= 0)
            return 0;
        BackpackInventory inventory = getInventory(index);
        if(inventory == null)
            return 0;

        int depth = 0;
        for(int id : inventory.bagsDirectlyInThisBag){
            depth = Math.max(depth, getDepth(id, limit - 1) + 1);
            if(depth >= limit)
                break;
        }
        return depth;
    }

    public static void onInsert(int index, int to){
        BackpackInventory inventory = getInventory(index);
        BackpackInventory parent = getInventory(to);
        if(inventory == null || parent == null)
            return;
        inventory.bagsThisBagIsDirectlyIn.add(to);
        parent.bagsDirectlyInThisBag.add(index);
        inventory.markDirty();
        parent.markDirty();
        updateRelativeBags(index, to);
    }

    public static void onExtract(int index, int from){
        BackpackInventory inventory = getInventory(index);
        BackpackInventory parent = getInventory(from);
        if(inventory == null || parent == null)
            return;
        inventory.bagsThisBagIsDirectlyIn.remove(from);
        parent.bagsDirectlyInThisBag.remove(index);
        inventory.markDirty();
        parent.markDirty();
        updateRelativeBags(index, from);
    }

    private static void updateRelativeBags(int child, int parent){
        BackpackInventory childInventory = getInventory(child);
        BackpackInventory parentInventory = getInventory(parent);
        Set<Integer> bagsBefore = parentInventory.bagsThisBagIsIn;
        bagsBefore.add(parent);
        Set<Integer> bagsAfter = childInventory.bagsInThisBag;
        bagsAfter.add(child);

        for(int id : bagsBefore){
            BackpackInventory inv = getInventory(id);
            if(inv == null)
                continue;
            inv.bagsInThisBag.clear();
            getBagsInThisBag(id, inv.bagsInThisBag);
            inv.markDirty();
        }

        for(int id : bagsAfter){
            BackpackInventory inv = getInventory(id);
            if(inv == null)
                continue;
            inv.bagsThisBagIsIn.clear();
            inv.layer = getBagsThisBagIsIn(id, inv.bagsThisBagIsIn);
            inv.markDirty();
        }
    }
}
