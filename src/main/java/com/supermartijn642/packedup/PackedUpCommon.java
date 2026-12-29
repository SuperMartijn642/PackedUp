package com.supermartijn642.packedup;

import com.mojang.serialization.DataResult;
import com.supermartijn642.core.CommonUtils;
import com.supermartijn642.core.TextComponents;
import com.supermartijn642.packedup.screen.BackpackContainer;
import com.supermartijn642.packedup.storage.BackpackInventory;
import com.supermartijn642.packedup.storage.BackpackStorageManager;
import com.supermartijn642.papyrus.api.value.Size;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.List;

/**
 * Created 2/7/2020 by SuperMartijn642
 */
@EventBusSubscriber
public class PackedUpCommon {

    public static void openBackpackInventory(ItemStack stack, Player player, int bagSlot){
        openBackpackInventory(stack, player, bagSlot, -1);
    }

    public static void openBackpackInventory(ItemStack stack, Player player, int bagSlot, int parentInventory){
        // Check the item nbt for a backpack id from before 1.20.5
        updateOldBackpack(stack);

        BackpackType type = ((BackpackItem)stack.getItem()).type;
        Component name = TextComponents.itemStack(stack).get();
        Integer inventoryIndex = stack.get(BackpackItem.INVENTORY_ID);
        if(inventoryIndex == null || BackpackStorageManager.getInventory(inventoryIndex) == null){
            inventoryIndex = BackpackStorageManager.createInventoryIndex(type);
            stack.set(BackpackItem.INVENTORY_ID, inventoryIndex);
            if(parentInventory >= 0)
                BackpackStorageManager.onInsert(inventoryIndex, parentInventory);
        }
        BackpackInventory inventory = BackpackStorageManager.getInventory(inventoryIndex);
        Size size = inventory.adjustSize(type.getRows(), type.getColumns());
        CommonUtils.openContainer(new BackpackContainer(player, bagSlot, name, inventoryIndex, type, size.rows(), size.columns(), inventory.bagsInThisBag, inventory.bagsThisBagIsIn, inventory.layer));
    }

    @SubscribeEvent
    public static void onPlayerDeath(LivingDropsEvent e){
        if(e.getEntity() instanceof Player && PackedUpConfig.keepBackpacksOnDeath.get() && !e.isCanceled()){
            List<ItemEntity> stacksToBeSaved = e.getDrops().stream()
                .filter(itemEntity -> itemEntity.isAlive() && !itemEntity.getItem().isEmpty() && itemEntity.getItem().getItem() instanceof BackpackItem)
                .toList();

            if(!stacksToBeSaved.isEmpty()){
                stacksToBeSaved.forEach(e.getDrops()::remove);

                ListTag itemData = new ListTag();
                RegistryOps<Tag> ops = e.getEntity().registryAccess().createSerializationContext(NbtOps.INSTANCE);
                stacksToBeSaved.stream().map(ItemEntity::getItem)
                    .map(item -> ItemStack.CODEC.encodeStart(ops, item).getOrThrow())
                    .forEach(itemData::add);

                // NeoForge copies the persisted tag to the new player when respawning
                CompoundTag data = e.getEntity().getPersistentData();
                CompoundTag persistedData = data.getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
                persistedData.put("packedup:backpacks", itemData);
                data.put(Player.PERSISTED_NBT_TAG, persistedData);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone e){
        CompoundTag persistedData = e.getEntity().getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
        ListTag itemData = persistedData.getListOrEmpty("packedup:backpacks");
        if(itemData.isEmpty())
            return;

        // Remove the backpacks so they don't get given again on the next respawn
        persistedData.remove("packedup:backpacks");
        RegistryOps<Tag> ops = e.getEntity().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        itemData.stream()
            .map(tag -> ItemStack.CODEC.decode(ops, tag))
            .filter(DataResult::isSuccess)
            .map(result -> result.getOrThrow().getFirst())
            .forEach(stack -> e.getEntity().getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY));
    }

    /**
     * Upgrades the old pre-1.20.5 nbt data to the new data component
     */
    public static void updateOldBackpack(ItemStack stack){
        // Check the item nbt for a backpack id from before 1.20.6
        if(stack.has(DataComponents.CUSTOM_DATA)){
            CustomData data = stack.get(DataComponents.CUSTOM_DATA);
            if(data != null && data.tag.getInt("packedup:invIndex").isPresent()){
                //noinspection OptionalGetWithoutIsPresent
                stack.set(BackpackItem.INVENTORY_ID, data.copyTag().getInt("packedup:invIndex").get());
                if(data.tag.size() <= 1)
                    stack.remove(DataComponents.CUSTOM_DATA);
                else
                    stack.set(DataComponents.CUSTOM_DATA, data.update(t -> t.remove("packedup:invIndex")));
            }
        }
    }
}
