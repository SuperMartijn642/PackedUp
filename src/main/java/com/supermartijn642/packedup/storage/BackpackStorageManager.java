package com.supermartijn642.packedup.storage;

import com.supermartijn642.packedup.BackpackItem;
import com.supermartijn642.packedup.BackpackType;
import com.supermartijn642.packedup.PackedUpConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.File;
import java.util.*;
import java.util.function.Supplier;

/**
 * Created 2/7/2020 by SuperMartijn642
 */
@Mod.EventBusSubscriber
public class BackpackStorageManager {

    private static File directory;
    private static long lastSaveTimestamp = 0;
    private static final HashMap<Integer,BackpackInventory> inventories = new HashMap<>();
    private static int inventoryIndex = 0;

    public static final Supplier<Integer> maxLayers = () -> PackedUpConfig.allowBagInBag.get() ? PackedUpConfig.maxBagInBagLayer.get() : 0;

    @SubscribeEvent
    public static void onLevelSave(WorldEvent.Save event){
        if(event.getWorld().isClientSide() || !(event.getWorld() instanceof Level) || (((Level)event.getWorld()).dimension() != Level.OVERWORLD && System.currentTimeMillis() - lastSaveTimestamp < 30000))
            return;
        save();
    }

    @SubscribeEvent
    public static void onLevelLoad(WorldEvent.Load event){
        if(event.getWorld().isClientSide() || !(event.getWorld() instanceof Level) || ((Level)event.getWorld()).dimension() != Level.OVERWORLD)
            return;
        ServerLevel world = (ServerLevel)event.getWorld();
        directory = new File(world.getServer().getWorldPath(LevelResource.ROOT).toFile(), "packedup/backpacks");
        load();
    }

    public static BackpackInventory getInventory(int index){
        BackpackInventory inventory = inventories.get(index);
        if(inventory == null){
            File file = new File(directory, "inventory" + index + ".nbt");
            if(file.exists()){
                inventory = new BackpackInventory(false, index);
                inventory.load(file);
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
        directory.mkdirs();
        inventory.save(new File(directory, "inventory" + index + ".nbt"));
        return index;
    }

    public static void save(){
        boolean createdDirectory = false;
        for(Map.Entry<Integer,BackpackInventory> entry : inventories.entrySet()){
            BackpackInventory inventory = entry.getValue();
            if(!inventory.isDirty())
                continue;
            if(!createdDirectory){
                directory.mkdirs();
                createdDirectory = true;
            }
            inventory.save(new File(directory, "inventory" + entry.getKey() + ".nbt"));
        }
        lastSaveTimestamp = System.currentTimeMillis();
    }

    public static void load(){
        File[] files = directory.listFiles();
        inventories.clear();
        if(files == null)
            files = new File[0];
        int highest = -1;
        Map<Integer,List<Set<Integer>>> storedBags = new HashMap<>();
        Map<Integer,Integer> storedLayers = new HashMap<>();
        for(File file : files){
            String name = file.getName();
            if(!name.startsWith("inventory") || !name.endsWith(".nbt"))
                continue;
            int index;
            try{
                index = Integer.parseInt(name.substring("inventory".length(), name.length() - ".nbt".length()));
            }catch(NumberFormatException e){continue;}
            if(index > highest)
                highest = index;

            // for validation
            BackpackInventory inventory = new BackpackInventory(false, index);
            inventory.load(file);
            // Keep the stored relations to check whether they changed
            storedBags.put(index, List.of(inventory.bagsThisBagIsIn, inventory.bagsThisBagIsDirectlyIn, inventory.bagsInThisBag, inventory.bagsDirectlyInThisBag));
            storedLayers.put(index, inventory.layer);
            inventory.bagsThisBagIsIn = new HashSet<>();
            inventory.bagsThisBagIsDirectlyIn = new HashSet<>();
            inventory.bagsInThisBag = new HashSet<>();
            inventory.bagsDirectlyInThisBag = new HashSet<>();
            inventory.layer = 0;
            inventories.put(index, inventory);
        }

        inventoryIndex = highest + 1;

        // validation
        for(Map.Entry<Integer,BackpackInventory> entry : inventories.entrySet()){
            BackpackInventory inventory = entry.getValue();
            for(ItemStack stack : inventory.getStacks()){
                if(stack.getItem() instanceof BackpackItem && stack.getOrCreateTag().contains("packedup:invIndex")){
                    int index = stack.getTag().getInt("packedup:invIndex");
                    if(!inventories.containsKey(index)){
                        stack.getTag().remove("packedup:invIndex");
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

        save();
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
