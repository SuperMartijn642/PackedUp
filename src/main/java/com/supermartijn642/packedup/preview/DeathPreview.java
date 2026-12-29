package com.supermartijn642.packedup.preview;

import com.supermartijn642.packedup.BackpackType;
import com.supermartijn642.packedup.PackedUpConfig;
import com.supermartijn642.papyrus.api.Message;
import com.supermartijn642.papyrus.api.screen.DrawContext;
import com.supermartijn642.papyrus.api.screen.Rect;
import com.supermartijn642.papyrus.api.screen.ThemeColour;
import com.supermartijn642.papyrus.api.screen.Widget;
import com.supermartijn642.papyrus.api.screen.preview.PreviewContext;
import com.supermartijn642.papyrus.api.screen.preview.Previews;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

class DeathPreview {

    private static final Identifier HOTBAR_SPRITE = Identifier.withDefaultNamespace("hud/hotbar");
    private static final int HOTBAR_WIDTH = 182, HOTBAR_HEIGHT = 22;
    private static final int FALL_START = 500, FALL_END = 1000, DROP_START = 1200, DROP_END = 1900;
    private static final int BESIDE_SCENE_WIDTH = 150, GAP = 6;

    private static final Message KEEP = PackedUpPreviews.message("packedup.config_preview.death.keep");
    private static final Message DROP = PackedUpPreviews.message("packedup.config_preview.death.drop");

    private static final ItemStack[] ITEMS = {
        BasePreview.createStack(Items.IRON_SWORD), BasePreview.createStack(Items.IRON_PICKAXE), BasePreview.BACKPACKS[BackpackType.BASIC.ordinal()], BasePreview.createStack(Items.BREAD), BasePreview.createStack(Items.TORCH)
    };
    private static final int BACKPACK = 2;
    private static final int[] HOTBAR_SLOTS = {0, 1, 4, 5, 8};
    private static final float[] DROP_OFFSETS = {-0.85f, -0.45f, 0.15f, 0.5f, 0.9f}, DROP_HEIGHTS = {0.5f, 0.8f, 1, 0.7f, 0.55f};

    static Widget create(PreviewContext values){
        return Previews.captioned(
            Previews.animated(90, DROP_END, DROP_END, (context, area, time) -> draw(context, area, time, values.get(PackedUpConfig.keepBackpacksOnDeath))),
            () -> values.get(PackedUpConfig.keepBackpacksOnDeath) ? KEEP : DROP
        );
    }

    private static void draw(DrawContext context, Rect area, long time, boolean keep){
        boolean beside = area.width() >= 200 && area.width() >= 3 * area.height();
        float hotbarScale = Math.min(area.height() >= (beside ? 44 : 55) ? 1 : 0.6f, (float)(beside ? area.width() / 2 : area.width()) / HOTBAR_WIDTH);
        float hotbarWidth = HOTBAR_WIDTH * hotbarScale;
        float hotbarY = area.bottom() - 1 - HOTBAR_HEIGHT * hotbarScale;
        float sceneWidth = beside ? Math.min(BESIDE_SCENE_WIDTH, area.width() - hotbarWidth - GAP) : area.width();
        float sceneX = beside ? area.x() + (area.width() - sceneWidth - GAP - hotbarWidth) / 2 : area.x();
        float hotbarX = beside ? sceneX + sceneWidth + GAP : area.x() + (area.width() - hotbarWidth) / 2;
        int groundY = beside ? area.bottom() - 2 : (int)hotbarY - 4;

        context.pushClip(area);

        context.pushTransform();
        context.translate(hotbarX, hotbarY);
        context.scale(hotbarScale, hotbarScale);
        context.sprite(HOTBAR_SPRITE, 0, 0, HOTBAR_WIDTH, HOTBAR_HEIGHT);
        for(int i = 0; i < ITEMS.length; i++){
            if(time < DROP_START || (keep && i == BACKPACK)){
                int x = 3 + HOTBAR_SLOTS[i] * 20;
                context.item(ITEMS[i], x, 3);
                if(time >= DROP_START)
                    context.outline(x - 1, 2, 18, 18, ThemeColour.ACCENT.argb());
            }
        }
        context.popTransform();

        context.fill((int)sceneX, groundY, (int)sceneWidth, 1, ThemeColour.TEXT_MUTED.argb());
        float space = groundY - area.y();
        float centerX = sceneX + sceneWidth / 2;

        if(space > 0 && time < DROP_START){
            float playerScale = Math.min(1.5f, space / 34);
            float fall = time <= FALL_START ? 0 : Math.min(1, (float)(time - FALL_START) / (FALL_END - FALL_START));
            context.pushTransform();
            context.translate(centerX, groundY);
            context.rotate((float)Math.PI / 2 * fall * fall);
            context.scale(playerScale, playerScale);
            // Lie on the ground instead of halfway in it
            context.translate(-7 * fall, 0);
            drawPlayer(context, fall > 0);
            context.popTransform();
        }else if(space > 0){
            float progress = Math.min(1, (float)(time - DROP_START) / (DROP_END - DROP_START));
            // Scaled down items are hard to tell apart
            int size = (int)Math.min(16, space);
            float distance = sceneWidth / 2 - size / 2f;
            for(int i = 0; i < ITEMS.length; i++){
                if(keep && i == BACKPACK)
                    continue;
                float arc = 4 * progress * (1 - progress) * DROP_HEIGHTS[i] * (space - size);
                BasePreview.drawItem(context, ITEMS[i], centerX + distance * DROP_OFFSETS[i] * progress, groundY - size / 2f - arc, size);
            }
        }

        context.popClip();
    }

    private static void drawPlayer(DrawContext context, boolean hurt){
        Identifier skin = DefaultPlayerSkin.getDefaultTexture();
        // Legs
        drawSkin(context, skin, -4, -12, 4, 12, 4, 20);
        drawSkin(context, skin, 0, -12, 4, 12, 20, 52);
        // Body
        drawSkin(context, skin, -4, -24, 8, 12, 20, 20);
        // Arms
        drawSkin(context, skin, -7, -24, 3, 12, 44, 20);
        drawSkin(context, skin, 4, -24, 3, 12, 36, 52);
        // Head
        drawSkin(context, skin, -4, -32, 8, 8, 8, 8);
        drawSkin(context, skin, -4, -32, 8, 8, 40, 8);
        if(hurt){
            context.fill(-4, -32, 8, 8, 0x60ff0000);
            context.fill(-7, -24, 14, 12, 0x60ff0000);
            context.fill(-4, -12, 8, 12, 0x60ff0000);
        }
    }

    private static void drawSkin(DrawContext context, Identifier skin, int x, int y, int width, int height, int u, int v){
        context.texture(skin, x, y, width, height, u, v, width, height, 64, 64);
    }
}
