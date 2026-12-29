package com.supermartijn642.packedup;

import com.supermartijn642.core.CommonUtils;
import com.supermartijn642.core.gui.BaseContainerType;
import com.supermartijn642.core.item.CreativeItemGroup;
import com.supermartijn642.core.network.PacketChannel;
import com.supermartijn642.core.registry.GeneratorRegistrationHandler;
import com.supermartijn642.core.registry.RegistrationHandler;
import com.supermartijn642.core.registry.RegistryEntryAcceptor;
import com.supermartijn642.packedup.compat.Compatibility;
import com.supermartijn642.packedup.generators.*;
import com.supermartijn642.packedup.packets.PacketOpenBag;
import com.supermartijn642.packedup.packets.PacketRename;
import com.supermartijn642.packedup.packets.PacketSetIcon;
import com.supermartijn642.packedup.screen.BackpackContainer;
import com.supermartijn642.packedup.storage.BackpackInventory;
import com.supermartijn642.papyrus.api.Papyrus;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import org.slf4j.Logger;

import java.util.HashSet;
import java.util.Set;

/**
 * Created 2/7/2020 by SuperMartijn642
 */
@Mod("packedup")
public class PackedUp {

    public static final Logger LOGGER = CommonUtils.getLogger("packedup");

    public static final PacketChannel CHANNEL = PacketChannel.create("packedup");

    @RegistryEntryAcceptor(namespace = "packedup", identifier = "container", registry = RegistryEntryAcceptor.Registry.MENU_TYPES)
    public static BaseContainerType<BackpackContainer> container;

    @RegistryEntryAcceptor(namespace = "packedup", identifier = "basicbackpack", registry = RegistryEntryAcceptor.Registry.ITEMS)
    public static BackpackItem basicbackpack;
    @RegistryEntryAcceptor(namespace = "packedup", identifier = "ironbackpack", registry = RegistryEntryAcceptor.Registry.ITEMS)
    public static BackpackItem ironbackpack;
    @RegistryEntryAcceptor(namespace = "packedup", identifier = "copperbackpack", registry = RegistryEntryAcceptor.Registry.ITEMS)
    public static BackpackItem copperbackpack;
    @RegistryEntryAcceptor(namespace = "packedup", identifier = "silverbackpack", registry = RegistryEntryAcceptor.Registry.ITEMS)
    public static BackpackItem silverbackpack;
    @RegistryEntryAcceptor(namespace = "packedup", identifier = "goldbackpack", registry = RegistryEntryAcceptor.Registry.ITEMS)
    public static BackpackItem goldbackpack;
    @RegistryEntryAcceptor(namespace = "packedup", identifier = "diamondbackpack", registry = RegistryEntryAcceptor.Registry.ITEMS)
    public static BackpackItem diamondbackpack;
    @RegistryEntryAcceptor(namespace = "packedup", identifier = "obsidianbackpack", registry = RegistryEntryAcceptor.Registry.ITEMS)
    public static BackpackItem obsidianbackpack;

    public static final CreativeModeTab ITEM_GROUP = CreativeItemGroup.create("packedup", () -> basicbackpack);

    public PackedUp(IEventBus eventBus){
        Papyrus.register(PackedUpConfig.class);
        eventBus.addListener(this::init);
        // Core Lib adds all backpacks to the creative tab, remove the disabled ones after that
        eventBus.addListener(EventPriority.LOWEST, this::removeDisabledBackpacks);

        CHANNEL.registerMessage(PacketRename.class, PacketRename::new, true);
        CHANNEL.registerMessage(PacketOpenBag.class, PacketOpenBag::new, true);
        CHANNEL.registerMessage(PacketSetIcon.class, PacketSetIcon::new, true);

        register();
        if(CommonUtils.getEnvironmentSide().isClient())
            PackedUpClient.register();
        registerGenerators();
    }

    public void init(FMLCommonSetupEvent e){
        Compatibility.init();
    }

    public void removeDisabledBackpacks(BuildCreativeModeTabContentsEvent e){
        if(e.getTab() != ITEM_GROUP)
            return;
        for(BackpackType type : BackpackType.values()){
            if(!type.isEnabled())
                e.remove(new ItemStack(type.getItem()), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        }
    }

    private static void register(){
        RegistrationHandler handler = RegistrationHandler.get("packedup");

        // Backpack items
        for(BackpackType type : BackpackType.values())
            handler.registerItemCallback(type::registerItem);
        // Data components
        handler.registerDataComponentType("inventory_id", BackpackItem.INVENTORY_ID);
        handler.registerDataComponentType("icon", BackpackItem.ICON_ITEM);
        // Container
        handler.registerMenuType("container", () -> BaseContainerType.create(
            (container, data) -> {
                data.writeInt(container.type.ordinal());
                data.writeInt(container.rows);
                data.writeInt(container.columns);
                data.writeInt(container.bagSlot);
                //noinspection deprecation
                ComponentSerialization.STREAM_CODEC.encode(new RegistryFriendlyByteBuf(data, CommonUtils.getRegistryAccess()), container.bagName);
                BackpackInventory inventory = container.inventory;
                data.writeInt(inventory.getInventoryIndex());
                data.writeInt(inventory.bagsInThisBag.size());
                inventory.bagsInThisBag.forEach(data::writeInt);
                data.writeInt(inventory.bagsThisBagIsIn.size());
                inventory.bagsThisBagIsIn.forEach(data::writeInt);
                data.writeInt(inventory.layer);
            },
            (player, data) -> {
                BackpackType type = BackpackType.values()[data.readInt()];
                int rows = data.readInt();
                int columns = data.readInt();
                int bagSlot = data.readInt();
                //noinspection deprecation
                Component bagName = ComponentSerialization.STREAM_CODEC.decode(new RegistryFriendlyByteBuf(data, CommonUtils.getRegistryAccess()));
                int inventoryIndex = data.readInt();
                int size = data.readInt();
                Set<Integer> bagsInThisBag = new HashSet<>(size);
                for(int i = 0; i < size; i++)
                    bagsInThisBag.add(data.readInt());
                size = data.readInt();
                Set<Integer> bagsThisBagIsIn = new HashSet<>(size);
                for(int i = 0; i < size; i++)
                    bagsThisBagIsIn.add(data.readInt());
                int layer = data.readInt();
                return new BackpackContainer(player, bagSlot, bagName, inventoryIndex, type, rows, columns, bagsInThisBag, bagsThisBagIsIn, layer);
            }
        ));
        // Backpack upgrade recipe
        handler.registerRecipeSerializer("upgrade_backpack", BackpackUpgradeRecipe.SERIALIZER);
        // Backpack enabled recipe condition
        handler.registerResourceConditionSerializer("is_backpack_enabled", BackpackRecipeCondition.SERIALIZER);
    }

    private static void registerGenerators(){
        GeneratorRegistrationHandler handler = GeneratorRegistrationHandler.get("packedup");
        // Register all the generators
        handler.addGenerator(PackedUpAdvancementGenerator::new);
        handler.addGenerator(PackedUpAtlasSourceGenerator::new);
        //noinspection Convert2MethodRef
        handler.addGenerator(cache -> new PackedUpItemInfoGenerator(cache));
        handler.addGenerator(PackedUpLanguageGenerator::new);
        handler.addGenerator(PackedUpModelGenerator::new);
        handler.addGenerator(PackedUpRecipeGenerator::new);
        handler.addGenerator(PackedUpTagGenerator::new);
    }
}
