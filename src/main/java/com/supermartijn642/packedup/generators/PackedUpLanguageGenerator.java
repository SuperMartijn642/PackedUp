package com.supermartijn642.packedup.generators;

import com.supermartijn642.core.generator.LanguageGenerator;
import com.supermartijn642.core.generator.ResourceCache;
import com.supermartijn642.packedup.BackpackType;
import com.supermartijn642.packedup.PackedUp;

import java.util.Locale;

/**
 * Created 14/11/2022 by SuperMartijn642
 */
public class PackedUpLanguageGenerator extends LanguageGenerator {

    public PackedUpLanguageGenerator(ResourceCache cache){
        super("packedup", cache, "en_us");
    }

    @Override
    public void generate(){
        // Item group
        this.itemGroup(PackedUp.ITEM_GROUP, "Packed Up");

        // Backpacks
        this.item(PackedUp.basicbackpack, "Backpack");
        this.item(PackedUp.ironbackpack, "Iron Backpack");
        this.item(PackedUp.copperbackpack, "Copper Backpack");
        this.item(PackedUp.silverbackpack, "Silver Backpack");
        this.item(PackedUp.goldbackpack, "Golden Backpack");
        this.item(PackedUp.diamondbackpack, "Diamond Backpack");
        this.item(PackedUp.obsidianbackpack, "Obsidian Backpack");
        this.translation("packedup.backpacks.info.one", "Can store %d item stacks");
        this.translation("packedup.backpacks.info.two", "Can be opened with '%s'");
        this.translation("packedup.backpacks.info.inventory_index", "Inventory id: %d");

        // Customization screen
        this.translation("packedup.customization_screen.title", "Backpack Customization");
        this.translation("packedup.customization_screen.icon", "Backpack Icon");
        this.translation("packedup.customization_screen.icon.none", "None selected");
        this.translation("packedup.customization_screen.icon.select", "%s to select");
        this.translation("packedup.customization_screen.icon.left_click", "Left-click");
        this.translation("packedup.customization_screen.icon.clear", "%s to clear");
        this.translation("packedup.customization_screen.icon.right_click", "Right-click");
        this.translation("packedup.icon_selection_screen.icon.title", "Select icon");

        // Keybinding
        this.translation("key.category.packedup.keys", "Packed Up");
        this.translation("packedup.keys.openbag", "Open Backpack");

        // Advancements
        this.translation("packedup.advancement.basic_backpack.title", "Packing Up!");
        this.translation("packedup.advancement.basic_backpack.description", "Craft a backpack");
        this.translation("packedup.advancement.iron_or_copper_backpack.title", "Bigger is better");
        this.translation("packedup.advancement.iron_or_copper_backpack.description", "Craft an iron or copper backpack");
        this.translation("packedup.advancement.silver_or_gold_backpack.title", "Gucci backpack");
        this.translation("packedup.advancement.silver_or_gold_backpack.description", "Craft a silver or golden backpack");
        this.translation("packedup.advancement.diamond_backpack.title", "Gotta have that bling");
        this.translation("packedup.advancement.diamond_backpack.description", "Craft a diamond backpack");
        this.translation("packedup.advancement.obsidian_backpack.title", "The largest of them all");
        this.translation("packedup.advancement.obsidian_backpack.description", "Craft an obsidian backpack");

        // Config
        this.translation("config.packedup.general", "General");
        this.translation("config.packedup.general.tooltip", "Settings for all backpacks");
        this.translation("config.packedup.general.allowBagInBag", "Backpacks in backpacks");
        this.translation("config.packedup.general.allowBagInBag.tooltip", "Backpacks can be put inside other backpacks");
        // No tooltip for the deepest level, that would replace the descriptions below
        this.translation("config.packedup.general.maxBagInBagLayer", "Deepest level");
        this.translation("config.packedup.general.maxBagInBagLayer.unlimited", "No limit");
        this.translation("config.packedup.general.maxBagInBagLayer.any_level", "Backpacks in backpacks, as deep as you like");
        for(int level = 1; level <= 5; level++)
            this.translation("config.packedup.general.maxBagInBagLayer.level_" + level, "A backpack" + " in a backpack".repeat(level));
        this.translation("config.packedup.general.keepBackpacksOnDeath", "Keep backpacks on death");
        this.translation("config.packedup.general.keepBackpacksOnDeath.tooltip", "Players keep their backpacks when they die");
        this.translation("config.packedup.general.canBackpacksBurn", "Backpacks can burn");
        this.translation("config.packedup.general.canBackpacksBurn.tooltip", "Dropped backpacks are destroyed by lava and fire");
        this.translation("config.packedup.backpacks", "Backpacks");
        this.translation("config.packedup.backpacks.tooltip", "Which backpacks there are and how much they hold");
        this.backpackConfig(BackpackType.BASIC, "Basic", "basic Backpack");
        this.backpackConfig(BackpackType.IRON, "Iron", "Iron Backpack");
        this.backpackConfig(BackpackType.COPPER, "Copper", "Copper Backpack");
        this.backpackConfig(BackpackType.SILVER, "Silver", "Silver Backpack");
        this.backpackConfig(BackpackType.GOLD, "Golden", "Golden Backpack");
        this.backpackConfig(BackpackType.DIAMOND, "Diamond", "Diamond Backpack");
        this.backpackConfig(BackpackType.OBSIDIAN, "Obsidian", "Obsidian Backpack");

        // Config previews
        this.translation("packedup.config_preview.size", "%1$s rows of %2$s, %3$s slots");
        this.translation("packedup.config_preview.size.one_row", "1 row of %1$s, %1$s slots");
        this.translation("packedup.config_preview.size.one_slot", "1 row of 1, 1 slot");
        this.translation("packedup.config_preview.too_large", "Doesn't fit on your screen at this GUI scale");
        this.translation("packedup.config_preview.disabled", "Can't be crafted");
        this.translation("packedup.config_preview.backpack.usage", "Press left or right to pick another backpack");
        this.translation("packedup.config_preview.level", "Level %s");
        this.translation("packedup.config_preview.deepest_level", "Deepest level");
        this.translation("packedup.config_preview.level.deeper", "And deeper");
        this.translation("packedup.config_preview.level.outer", "Outer backpack");
        this.translation("packedup.config_preview.level.off", "Backpacks can't go in backpacks");
        this.translation("packedup.config_preview.level.usage", "Press Enter to open the backpack inside");
        this.translation("packedup.config_preview.death.keep", "Backpacks stay in the inventory");
        this.translation("packedup.config_preview.death.drop", "Backpacks drop with the other items");
        this.translation("packedup.config_preview.lava.burn", "Backpacks burn in lava");
        this.translation("packedup.config_preview.lava.float", "Backpacks float on lava");
    }

    private void backpackConfig(BackpackType type, String name, String backpack){
        String key = "config.packedup.backpacks." + type.name().toLowerCase(Locale.ROOT);
        this.translation(key, name);
        this.translation(key + ".tooltip", "Settings for the " + backpack);
        this.translation(key + ".enabled", "Enabled");
        this.translation(key + ".enabled.tooltip", "When disabled, the " + backpack + " has no recipe and isn't in the creative tab. Ones players already have keep working");
        this.translation(key + ".size", "Size");
        this.translation(key + ".size.tooltip", "How many slots the " + backpack + " has. Rows first, then columns. A smaller backpack never deletes items, it keeps extra slots until they're taken out");
    }
}
