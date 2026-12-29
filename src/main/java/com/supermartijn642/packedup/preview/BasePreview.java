package com.supermartijn642.packedup.preview;

import com.supermartijn642.core.TextComponents;
import com.supermartijn642.packedup.BackpackType;
import com.supermartijn642.papyrus.api.Message;
import com.supermartijn642.papyrus.api.screen.AnimationClock;
import com.supermartijn642.papyrus.api.screen.AnimationMode;
import com.supermartijn642.papyrus.api.screen.DrawContext;
import com.supermartijn642.papyrus.api.screen.WidgetBase;
import com.supermartijn642.papyrus.api.screen.preview.PreviewContext;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

abstract class BasePreview extends WidgetBase {

    protected static final int LINE_HEIGHT = 10;

    protected static final BackpackType[] TYPES = BackpackType.values();
    protected static final ItemStack[] BACKPACKS = new ItemStack[TYPES.length];

    static{
        for(BackpackType type : TYPES)
            BACKPACKS[type.ordinal()] = createStack(type.getItem());
    }

    // Items only have their components once a world is loaded, before that a stack only needs a model and name to be drawn
    protected static ItemStack createStack(Item item){
        if(BuiltInRegistries.ITEM.wrapAsHolder(item).areComponentsBound())
            return new ItemStack(item);
        DataComponentMap components = DataComponentMap.builder()
            .set(DataComponents.ITEM_MODEL, BuiltInRegistries.ITEM.getKey(item))
            .set(DataComponents.ITEM_NAME, TextComponents.translation(item.getDescriptionId()).get())
            .build();
        return new ItemStack(Holder.direct(item, components), 1);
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
}
