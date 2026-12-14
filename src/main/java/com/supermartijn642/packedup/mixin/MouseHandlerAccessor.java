package com.supermartijn642.packedup.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Created 04/12/2026 by SuperMartijn642
 */
@Mixin(MouseHandler.class)
public interface MouseHandlerAccessor {

    @Accessor("xpos")
    double packedupGetXPos();

    @Accessor("ypos")
    double packedupGetYPos();
}
