package com.supermartijn642.packedup.mixin;

import com.supermartijn642.core.gui.WidgetContainerScreen;
import com.supermartijn642.packedup.screen.BackpackContainerScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.jspecify.annotations.Nullable;
import org.lwjgl.sdl.SDLMouse;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Created 07/08/2026 by SuperMartijn642
 */
@Mixin(Gui.class)
public class GuiMixin {

    @Final
    @Shadow
    private Minecraft minecraft;
    @Shadow
    private @Nullable Screen screen;

    @Unique
    private boolean hadBackpackOpen;
    @Unique
    private double lastMouseX, lastMouseY;

    @Inject(
        method = "tick",
        at = @At("HEAD")
    )
    private void tick(CallbackInfo ci){
        if(!this.hadBackpackOpen)
            return;
        if(this.screen instanceof WidgetContainerScreen<?,?> s && s.getWidget() instanceof BackpackContainerScreen){
            this.lastMouseX = ((MouseHandlerAccessor)this.minecraft.mouseHandler).packedupGetXPos();
            this.lastMouseY = ((MouseHandlerAccessor)this.minecraft.mouseHandler).packedupGetYPos();
        }else
            this.hadBackpackOpen = false;
    }

    @Inject(
        method = "setScreen",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/MouseHandler;releaseMouse()V",
            shift = At.Shift.AFTER
        )
    )
    private void preventCursorReset(Screen screen, CallbackInfo ci){
        // Prevent the cursor from being reset to the center of the screen when opening a backpack from a container screen
        if(!(this.screen instanceof WidgetContainerScreen<?,?> s && s.getWidget() instanceof BackpackContainerScreen))
            return;
        if(this.hadBackpackOpen)
            SDLMouse.SDL_WarpMouseInWindow(this.minecraft.getWindow().handle(), (float)this.lastMouseX, (float)this.lastMouseY);
        this.hadBackpackOpen = true;
    }
}
