package com.supermartijn642.packedup;

import com.supermartijn642.core.CommonUtils;
import com.supermartijn642.packedup.preview.PackedUpPreviews;
import com.supermartijn642.papyrus.api.*;
import com.supermartijn642.papyrus.api.builder.ConfigBuilder;
import com.supermartijn642.papyrus.api.builder.OldValues;
import com.supermartijn642.papyrus.api.condition.Condition;
import com.supermartijn642.papyrus.api.type.ValueTypes;
import com.supermartijn642.papyrus.api.value.Size;
import net.minecraft.world.item.Items;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Created 3/9/2020 by SuperMartijn642
 */
public class PackedUpConfig {

    private static final int UNLIMITED_LAYERS = -1;
    private static final Message UNLIMITED_LAYERS_DESCRIPTION = Message.translatable("config.packedup.general.maxBagInBagLayer.any_level", "Backpacks in backpacks, as deep as you like");
    // Descriptions of 'maxBagInBagLayer', starting at 1
    private static final Message[] LAYER_DESCRIPTIONS = {
        Message.translatable("config.packedup.general.maxBagInBagLayer.level_1", "A backpack in a backpack"),
        Message.translatable("config.packedup.general.maxBagInBagLayer.level_2", "A backpack in a backpack in a backpack"),
        Message.translatable("config.packedup.general.maxBagInBagLayer.level_3", "A backpack in a backpack in a backpack in a backpack"),
        Message.translatable("config.packedup.general.maxBagInBagLayer.level_4", "A backpack in a backpack in a backpack in a backpack in a backpack"),
        Message.translatable("config.packedup.general.maxBagInBagLayer.level_5", "A backpack in a backpack in a backpack in a backpack in a backpack in a backpack")
    };

    public static final Map<BackpackType,BackpackValues> backpacks = new EnumMap<>(BackpackType.class);

    public static final ConfigValue<Boolean> allowBagInBag;
    public static final ConfigValue<Integer> maxBagInBagLayer;
    public static final ConfigValue<Boolean> keepBackpacksOnDeath;
    public static final ConfigValue<Boolean> canBackpacksBurn;

    static{
        ConfigBuilder builder = Papyrus.builder("packedup", ConfigSide.COMMON);

        // Previews only exist on the client, use lambdas for them as method references would load their class on servers too
        builder.push("backpacks").table().perWorld().icon(BackpackType.BASIC::getItem).preview(context -> PackedUpPreviews.backpack(context, null));
        for(BackpackType type : BackpackType.values())
            backpacks.put(type, createBackpackValues(builder, type));
        builder.pop();

        builder.push("general").perWorld().icon(() -> Items.CHEST).preview(context -> PackedUpPreviews.nestedBackpacks(context));
        String oldAllowBagInBag = "General.allowBagInBag", oldMaxLayer = "General.maxBagInBagLayer";
        allowBagInBag = builder.booleanValue("allowBagInBag")
            .comment("Can backpacks be put inside other backpacks?")
            .defaultValue(true)
            .live()
            .preview(context -> PackedUpPreviews.nestedBackpacks(context))
            // The deepest level could be 0 in version 1.1.3 and older, which also turned this off
            .migrateFromKeys(List.of(oldAllowBagInBag, oldMaxLayer), old -> old.get(oldAllowBagInBag, ValueTypes.booleanType(), true) && old.get(oldMaxLayer, ValueTypes.intType(), UNLIMITED_LAYERS) != 0);
        maxBagInBagLayer = builder.intValue("maxBagInBagLayer")
            .range(1, 5)
            .specialValue(UNLIMITED_LAYERS, Message.translatable("config.packedup.general.maxBagInBagLayer.unlimited", "No limit"))
            .comment("How many layers deep can you place backpacks inside backpacks?")
            .description(layer -> layer == UNLIMITED_LAYERS ? UNLIMITED_LAYERS_DESCRIPTION : LAYER_DESCRIPTIONS[layer - 1])
            .defaultValue(UNLIMITED_LAYERS)
            .live()
            .condition(Condition.value(allowBagInBag))
            .preview(context -> PackedUpPreviews.nestedBackpacks(context))
            .migrateFrom(oldMaxLayer, ValueTypes.intType(), layer -> layer < 1 ? UNLIMITED_LAYERS : layer);
        keepBackpacksOnDeath = builder.booleanValue("keepBackpacksOnDeath")
            .comment("Should the backpack remain in the player's inventory if they die?")
            .defaultValue(false)
            .live()
            .preview(context -> PackedUpPreviews.death(context))
            .migrateFrom("General.keepBackpacksOnDeath");
        canBackpacksBurn = builder.booleanValue("canBackpacksBurn")
            .comment("Should backpacks be destroyed by lava and fire?")
            .defaultValue(true)
            .live()
            .preview(context -> PackedUpPreviews.lava(context))
            .migrateFrom("General.canBackpacksBurn");
        builder.pop();

        builder.build();
    }

    private static BackpackValues createBackpackValues(ConfigBuilder builder, BackpackType type){
        String name = type.name().toLowerCase(Locale.ROOT);
        String oldCategory = "Backpacks." + type.name().charAt(0) + name.substring(1);
        Size defaultSize = new Size(type.getDefaultRows(), type.getDefaultColumns());
        // Version 1.1.3 and older had separate values for the rows and columns
        String oldRows = oldCategory + "." + name + "Rows", oldColumns = oldCategory + "." + name + "Columns";

        builder.push(name).icon(type::getItem).preview(context -> PackedUpPreviews.backpack(context, type));
        ConfigValue<Boolean> enabled = builder.booleanValue("enabled")
            .comment("Enable the " + name + " backpack?")
            .defaultValue(true)
            .live()
            .reloadAction(ReloadAction.DATAPACKS)
            .onChange((oldValue, newValue) -> {
                if(CommonUtils.getEnvironmentSide().isClient())
                    PackedUpClient.refreshCreativeTabs();
            })
            .preview(context -> PackedUpPreviews.backpack(context, type))
            .migrateFrom(oldCategory + "." + name + "Enable");
        ConfigValue<Size> size = builder.sizeValue("size", BackpackType.MAX_ROWS, BackpackType.MAX_COLUMNS)
            .comment("How many rows and columns does the " + name + " backpack have?")
            .defaultValue(defaultSize)
            .live()
            .preview(context -> PackedUpPreviews.backpack(context, type))
            .migrateFromKeys(List.of(oldRows, oldColumns), old -> new Size(
                oldNumber(old, oldRows, defaultSize.rows(), BackpackType.MAX_ROWS),
                oldNumber(old, oldColumns, defaultSize.columns(), BackpackType.MAX_COLUMNS)
            ));
        builder.pop();
        return new BackpackValues(enabled, size);
    }

    // A missing or impossible number of rows or columns becomes the default one
    private static int oldNumber(OldValues old, String key, int defaultValue, int max){
        return old.get(key, ValueTypes.intType()).filter(value -> value >= 1 && value <= max).orElse(defaultValue);
    }

    public record BackpackValues(ConfigValue<Boolean> enabled, ConfigValue<Size> size) {
    }
}
