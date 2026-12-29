package com.supermartijn642.packedup;

import com.supermartijn642.core.registry.RegistrationHandler;
import net.minecraft.world.item.Item;

import java.util.Locale;

/**
 * Created 2/7/2020 by SuperMartijn642
 */
public enum BackpackType {

    BASIC(3, 9),
    IRON(4, 9),
    COPPER(4, 9),
    SILVER(5, 9),
    GOLD(5, 9),
    DIAMOND(7, 9),
    OBSIDIAN(8, 9);

    public static final int MAX_ROWS = 9, MAX_COLUMNS = 13;

    private final int defaultRows, defaultColumns;
    private Item item;

    BackpackType(int defaultRows, int defaultColumns){
        this.defaultRows = defaultRows;
        this.defaultColumns = defaultColumns;
    }

    public String getRegistryName(){
        return this.name().toLowerCase(Locale.ROOT) + "backpack";
    }

    public int getDefaultRows(){
        return this.defaultRows;
    }

    public int getDefaultColumns(){
        return this.defaultColumns;
    }

    public boolean isEnabled(){
        return PackedUpConfig.backpacks.get(this).enabled().get();
    }

    public int getRows(){
        return PackedUpConfig.backpacks.get(this).size().get().rows();
    }

    public int getColumns(){
        return PackedUpConfig.backpacks.get(this).size().get().columns();
    }

    public int getSlots(){
        return PackedUpConfig.backpacks.get(this).size().get().area();
    }

    public Item getItem(){
        if(this.item == null)
            throw new IllegalStateException("Item has not yet been registered!");
        return this.item;
    }

    public void registerItem(RegistrationHandler.Helper<Item> helper){
        this.item = new BackpackItem(this);
        helper.register(this.getRegistryName(), this.item);
    }
}
