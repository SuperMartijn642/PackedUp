package com.supermartijn642.packedup.compat;

import com.supermartijn642.packedup.BackpackItem;
import com.supermartijn642.packedup.PackedUpCommon;
import com.supermartijn642.packedup.PackedUpConfig;
import dev.emi.trinkets.api.SlotReference;
import dev.emi.trinkets.api.TrinketEnums;
import dev.emi.trinkets.api.TrinketsApi;
import dev.emi.trinkets.api.event.TrinketDropCallback;
import net.minecraft.util.Tuple;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Created 08/03/2023 by SuperMartijn642
 */
public class PackedUpTrinketsIntegration {

    public static boolean openBackpack(Player player){
        return TrinketsApi.getTrinketComponent(player).map(handler -> {
            for(Tuple<SlotReference,ItemStack> slot : handler.getAllEquipped()){
                if(slot.getB().getItem() instanceof BackpackItem){
                    PackedUpCommon.openBackpackInventory(slot.getB(), player, -1);
                    return true;
                }
            }
            return false;
        }).orElse(false);
    }

    public static void registerDropRule(){
        TrinketDropCallback.EVENT.register((rule, stack, ref, entity) -> {
            if(entity instanceof Player && PackedUpConfig.keepBackpacksOnDeath.get() && stack.getItem() instanceof BackpackItem)
                return TrinketEnums.DropRule.KEEP;
            return rule;
        });
    }
}
