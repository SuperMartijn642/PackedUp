package com.supermartijn642.packedup.preview;

import com.supermartijn642.packedup.BackpackType;
import com.supermartijn642.packedup.PackedUpConfig;
import com.supermartijn642.papyrus.api.Message;
import com.supermartijn642.papyrus.api.screen.DrawContext;
import com.supermartijn642.papyrus.api.screen.Rect;
import com.supermartijn642.papyrus.api.screen.Widget;
import com.supermartijn642.papyrus.api.screen.preview.PreviewContext;
import com.supermartijn642.papyrus.api.screen.preview.Previews;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

class LavaPreview {

    private static final ResourceLocation LAVA_TEXTURE = ResourceLocation.withDefaultNamespace("block/lava_still");
    private static final ResourceLocation FIRE_TEXTURE = ResourceLocation.withDefaultNamespace("textures/block/fire_0.png");
    private static final int FIRE_FRAMES = 32;
    private static final int LAND = 700, BURNED = 2800;
    private static final int BOB_MILLIS = 2200, FLOATED = LAND + BOB_MILLIS;
    private static final int HALF_BURNED = LAND + (BURNED - LAND) * 2 / 3;

    private static final Message BURN = PackedUpPreviews.message("packedup.config_preview.lava.burn");
    private static final Message FLOAT = PackedUpPreviews.message("packedup.config_preview.lava.float");

    private static final ItemStack BACKPACK = BasePreview.BACKPACKS[BackpackType.BASIC.ordinal()];

    static Widget create(PreviewContext values){
        return Previews.captioned(
            Previews.animated(
                90,
                () -> values.get(PackedUpConfig.canBackpacksBurn) ? BURNED : FLOATED,
                // Nothing is left of a burned backpack at the end
                () -> values.get(PackedUpConfig.canBackpacksBurn) ? HALF_BURNED : FLOATED,
                (context, area, time) -> draw(context, area, time, values.get(PackedUpConfig.canBackpacksBurn))
            ),
            () -> values.get(PackedUpConfig.canBackpacksBurn) ? BURN : FLOAT
        );
    }

    private static void draw(DrawContext context, Rect area, long time, boolean burn){
        int lavaY = area.y() + area.height() * 3 / 5;
        int above = lavaY - area.y();
        int size = above >= 32 ? 32 : Math.min(16, above * 4 / 5);
        float scale = size / 16f;
        float centerX = area.x() + area.width() / 2f;
        float surfaceY = lavaY - 4 * scale;

        context.pushClip(area);
        if(time < LAND){
            float progress = (float)time / LAND;
            // Start in view, so the first moment differs from the end
            float startY = area.y() + 8 * scale;
            BasePreview.drawItem(context, BACKPACK, centerX, startY + (surfaceY - startY) * progress * progress, size);
        }else if(!burn){
            float bob = (float)Math.sin((time - LAND) * 2 * Math.PI / BOB_MILLIS) * 1.5f * scale;
            BasePreview.drawItem(context, BACKPACK, centerX, surfaceY + bob, size);
        }else if(time < BURNED){
            // Sink slowly at first, so the backpack can be seen between the flames
            float progress = (float)(time - LAND) / (BURNED - LAND);
            float y = surfaceY + progress * progress * progress * 13 * scale;
            int frame = (int)(time / 50 % FIRE_FRAMES);
            context.pushTransform();
            context.translate(centerX, lavaY);
            context.scale(scale, scale);
            drawFire(context, -7, 14, frame);
            context.popTransform();
            BasePreview.drawItem(context, BACKPACK, centerX, y, size);
            context.pushTransform();
            context.translate(centerX, lavaY);
            context.scale(scale, scale);
            drawFire(context, -15, 8, (frame + 11) % FIRE_FRAMES);
            drawFire(context, 7, 8, (frame + 21) % FIRE_FRAMES);
            context.popTransform();
        }

        for(int y = lavaY; y < area.bottom(); y += 16){
            for(int x = area.x(); x < area.right(); x += 16)
                context.blockTexture(LAVA_TEXTURE, x, y, 16, 16);
        }
        context.popClip();
    }

    private static void drawFire(DrawContext context, int x, int size, int frame){
        context.texture(FIRE_TEXTURE, x, 1 - size, size, size, 0, frame * 16, 16, 16, 16, FIRE_FRAMES * 16);
    }
}
