package com.supermartijn642.packedup;

import com.supermartijn642.core.ClientUtils;
import com.supermartijn642.core.gui.WidgetContainerScreen;
import com.supermartijn642.core.gui.WidgetScreen;
import com.supermartijn642.core.registry.ClientRegistrationHandler;
import com.supermartijn642.core.render.CustomRendererBakedModelWrapper;
import com.supermartijn642.packedup.mixin.CreativeModeTabsAccessor;
import com.supermartijn642.packedup.packets.PacketOpenBag;
import com.supermartijn642.packedup.screen.BackpackContainerScreen;
import com.supermartijn642.packedup.screen.customization.BackpackCustomizationScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.CreativeModeTab;

/**
 * Created 2/7/2020 by SuperMartijn642
 */
public class PackedUpClient implements ClientModInitializer {

    public static KeyMapping OPEN_BAG_KEY;

    @Override
    public void onInitializeClient(){
        ClientRegistrationHandler handler = ClientRegistrationHandler.get("packedup");
        // Register screen for the backpack inventory
        handler.registerContainerScreen(() -> PackedUp.container, container -> WidgetContainerScreen.of(new BackpackContainerScreen(), container, true));
        // Register item model renderers
        for(BackpackType type : BackpackType.values()){
            handler.registerCustomItemRenderer(type::getItem, BackpackItemRenderer::new);
            handler.registerItemModelOverwrite(type::getItem, CustomRendererBakedModelWrapper::wrap);
        }

        // Register key to open backpack in inventory or curious slot
        OPEN_BAG_KEY = new KeyMapping("packedup.keys.openbag", 79/*'o'*/, "packedup.keys.category");
        KeyBindingHelper.registerKeyBinding(OPEN_BAG_KEY);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if(OPEN_BAG_KEY.consumeClick())
                onKey();
        });
    }

    public static void openBackpackRenameScreen(InteractionHand hand){
        ClientUtils.displayScreen(WidgetScreen.of(new BackpackCustomizationScreen(hand)));
    }

    public static void refreshCreativeTabs(){
        // The tabs get rebuilt the next time the creative inventory checks them
        ClientUtils.queueTask(() -> {
            CreativeModeTab.ItemDisplayParameters parameters = CreativeModeTabsAccessor.getCachedParameters();
            // Fabric API reads the parameters whilst the creative inventory is open, so make them outdated rather than removing them
            if(parameters != null)
                CreativeModeTabsAccessor.setCachedParameters(new CreativeModeTab.ItemDisplayParameters(parameters.enabledFeatures(), parameters.hasPermissions(), null));
        });
    }

    public static void onKey(){
        if(ClientUtils.getWorld() != null && ClientUtils.getMinecraft().screen == null)
            PackedUp.CHANNEL.sendToServer(new PacketOpenBag());
    }

    public static Component getKeyBindCharacter(){
        return OPEN_BAG_KEY == null || OPEN_BAG_KEY.isUnbound() ? null : OPEN_BAG_KEY.getTranslatedKeyMessage();
    }
}
