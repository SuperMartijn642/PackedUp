package com.supermartijn642.packedup.preview;

import com.supermartijn642.packedup.BackpackType;
import com.supermartijn642.papyrus.api.Message;
import com.supermartijn642.papyrus.api.screen.AnimationClock;
import com.supermartijn642.papyrus.api.screen.AnimationMode;
import com.supermartijn642.papyrus.api.screen.DrawContext;
import com.supermartijn642.papyrus.api.screen.WidgetBase;
import com.supermartijn642.papyrus.api.screen.preview.PreviewContext;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

abstract class BasePreview extends WidgetBase {

    protected static final int LINE_HEIGHT = 10;

    protected static final BackpackType[] TYPES = BackpackType.values();
    protected static final ItemStack[] BACKPACKS = new ItemStack[TYPES.length];

    private static final ResourceLocation BACKGROUND_TEXTURE = ResourceLocation.fromNamespaceAndPath("supermartijn642corelib", "textures/gui/background.png");
    private static final ResourceLocation SLOT_TEXTURE = ResourceLocation.fromNamespaceAndPath("supermartijn642corelib", "textures/gui/slot.png");

    static{
        for(BackpackType type : TYPES)
            BACKPACKS[type.ordinal()] = new ItemStack(type.getItem());
    }

    protected final PreviewContext values;

    protected BasePreview(PreviewContext values){
        this.values = values;
    }

    @Override
    public int getPreferredWidth(){
        return 150;
    }

    @Override
    public int getPreferredHeight(int width){
        return 100;
    }

    protected static boolean isAnimated(AnimationClock clock){
        return clock.getMode() == AnimationMode.ON;
    }

    protected static void drawCentered(DrawContext context, Message message, int x, int y, int width, int color){
        drawLine(context, message, x, y, width, color, true);
    }

    protected static void drawLine(DrawContext context, Message message, int x, int y, int width, int color, boolean centered){
        float scale = Math.min(1, (float)width / Math.max(1, context.getText().width(message)));
        context.pushTransform();
        context.translate(centered ? x + width / 2f : x, y + (1 - scale) * 4);
        context.scale(scale, scale);
        if(centered)
            context.centeredText(message, 0, 0, color, false);
        else
            context.text(message, 0, 0, color, false);
        context.popTransform();
    }

    protected static void drawItem(DrawContext context, ItemStack stack, float centerX, float centerY, int size){
        context.pushTransform();
        context.translate(centerX - size / 2f, centerY - size / 2f);
        context.item(stack, 0, 0, size);
        context.popTransform();
    }

    protected static void drawScreenBackground(DrawContext context, int x, int y, int width, int height){
        // Corners
        drawBackgroundPart(context, x, y, 4, 4, 0, 0, 4, 4);
        drawBackgroundPart(context, x + width - 4, y, 4, 4, 5, 0, 4, 4);
        drawBackgroundPart(context, x + width - 4, y + height - 4, 4, 4, 5, 5, 4, 4);
        drawBackgroundPart(context, x, y + height - 4, 4, 4, 0, 5, 4, 4);
        // Edges
        drawBackgroundPart(context, x + 4, y, width - 8, 4, 4, 0, 1, 4);
        drawBackgroundPart(context, x + 4, y + height - 4, width - 8, 4, 4, 5, 1, 4);
        drawBackgroundPart(context, x, y + 4, 4, height - 8, 0, 4, 4, 1);
        drawBackgroundPart(context, x + width - 4, y + 4, 4, height - 8, 5, 4, 4, 1);
        // Center
        drawBackgroundPart(context, x + 4, y + 4, width - 8, height - 8, 4, 4, 1, 1);
    }

    private static void drawBackgroundPart(DrawContext context, int x, int y, int width, int height, int u, int v, int partWidth, int partHeight){
        context.texture(BACKGROUND_TEXTURE, x, y, width, height, u, v, partWidth, partHeight, 9, 9);
    }

    protected static void drawSlot(DrawContext context, int x, int y, int size){
        context.texture(SLOT_TEXTURE, x, y, size, size, 0, 0, 18, 18, 18, 18);
    }
}
