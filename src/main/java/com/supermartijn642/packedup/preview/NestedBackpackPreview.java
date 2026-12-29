package com.supermartijn642.packedup.preview;

import com.supermartijn642.core.gui.GuiGraphicsHelper;
import com.supermartijn642.packedup.PackedUpConfig;
import com.supermartijn642.packedup.storage.BackpackInventory;
import com.supermartijn642.packedup.storage.BackpackStorageManager;
import com.supermartijn642.papyrus.api.Message;
import com.supermartijn642.papyrus.api.screen.*;
import com.supermartijn642.papyrus.api.screen.preview.PreviewContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

class NestedBackpackPreview extends BasePreview {

    private static final int COLUMNS = 5, ROWS = 3, CENTER_SLOT = 7;
    private static final int PANEL_WIDTH = COLUMNS * 18 + 14, PANEL_HEIGHT = ROWS * 18 + 14;
    private static final float SMALLEST_SCALE = 16f / PANEL_WIDTH;
    private static final int ZOOM_MILLIS = 450, SHAKE_MILLIS = 350;
    private static final int STEP_MILLIS = 1300, RESTART_MILLIS = 2500, IDLE_MILLIS = 5000;
    private static final int LAST_AUTOMATIC_LEVEL = 4;

    private static final Message DEEPEST_LEVEL = PackedUpPreviews.message("packedup.config_preview.deepest_level");
    private static final Message DEEPER = PackedUpPreviews.message("packedup.config_preview.level.deeper");
    private static final Message OUTER = PackedUpPreviews.message("packedup.config_preview.level.outer");
    private static final Message OFF = PackedUpPreviews.message("packedup.config_preview.level.off");
    private static final Message USAGE = PackedUpPreviews.message("packedup.config_preview.level.usage");

    private static final ItemStack[] ITEMS = {
        new ItemStack(Items.BREAD), new ItemStack(Items.IRON_INGOT), new ItemStack(Items.TORCH), new ItemStack(Items.EMERALD), new ItemStack(Items.OAK_PLANKS)
    };
    private static final int[] ITEM_SLOTS = {0, 3, 6, 9, 11, 14};

    private final AnimatedValue zoom = new AnimatedValue(1, ZOOM_MILLIS, false);
    private int maxLayers = Integer.MIN_VALUE;
    private int level;
    private long nextStep;
    private long shakeStart = -1;
    private boolean refused;
    private int textLevel = -1;
    private Message levelText;

    NestedBackpackPreview(PreviewContext values){
        super(values);
    }

    private boolean canOpen(){
        return BackpackInventory.isLayerAllowed(this.level, this.maxLayers);
    }

    private boolean isDeepWithoutLimit(){
        return this.maxLayers == -1 && this.level >= LAST_AUTOMATIC_LEVEL;
    }

    private void updateLimit(AnimationClock clock){
        int maxLayers = BackpackStorageManager.getMaxLayers(this.values.get(PackedUpConfig.allowBagInBag), this.values.get(PackedUpConfig.maxBagInBagLayer));
        if(maxLayers == this.maxLayers)
            return;
        this.maxLayers = maxLayers;
        this.level = isAnimated(clock) ? 0 : maxLayers == -1 ? LAST_AUTOMATIC_LEVEL : maxLayers;
        this.zoom.jump(1);
        this.shakeStart = -1;
        this.refused = false;
        this.nextStep = clock.getMillis() + STEP_MILLIS;
    }

    private void updateText(){
        if(this.textLevel == this.level)
            return;
        this.textLevel = this.level;
        this.levelText = this.level == 0 ? OUTER : PackedUpPreviews.message("packedup.config_preview.level", this.level);
    }

    private void open(AnimationClock clock){
        if(this.canOpen()){
            this.level++;
            this.startZoom(clock);
        }else{
            this.shakeStart = clock.getMillis();
            this.refused = true;
        }
    }

    private void restart(AnimationClock clock){
        this.level = 0;
        this.refused = false;
        this.startZoom(clock);
    }

    private void startZoom(AnimationClock clock){
        this.shakeStart = -1;
        this.zoom.jump(0);
        this.zoom.set(1, clock);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY){
        Rect bounds = this.getBounds();
        AnimationClock clock = context.getClock();
        long millis = clock.getMillis();
        this.updateLimit(clock);

        if(isAnimated(clock) && millis >= this.nextStep){
            if(this.refused || this.isDeepWithoutLimit())
                this.restart(clock);
            else
                this.open(clock);
            this.nextStep = millis + (this.refused ? RESTART_MILLIS : STEP_MILLIS);
        }
        this.updateText();

        boolean canOpen = this.canOpen();
        int textY = bounds.bottom() - LINE_HEIGHT + 1;
        if(this.maxLayers == 0)
            drawCentered(context, OFF, bounds.x(), textY, bounds.width(), ThemeColour.TEXT_CHANGED.argb());
        else if(canOpen && !this.isDeepWithoutLimit())
            drawCentered(context, this.levelText, bounds.x(), textY, bounds.width(), ThemeColour.TEXT.argb());
        else{
            int half = bounds.width() / 2;
            drawCentered(context, this.levelText, bounds.x(), textY, half - 2, ThemeColour.TEXT.argb());
            drawCentered(context, canOpen ? DEEPER : DEEPEST_LEVEL, bounds.x() + half + 2, textY, half - 2,
                (canOpen ? ThemeColour.TEXT_MUTED : ThemeColour.TEXT_CHANGED).argb());
        }

        int height = bounds.height() - LINE_HEIGHT - 2;
        if(height <= 0)
            return;
        float scale = Math.min(1.25f, Math.min((float)bounds.width() / PANEL_WIDTH, (float)height / PANEL_HEIGHT));
        float centerX = bounds.x() + bounds.width() / 2f, centerY = bounds.y() + height / 2f;
        context.pushClip(bounds);
        float zoom = this.zoom.get(clock);
        if(zoom < 1){
            float newScale = SMALLEST_SCALE + (1 - SMALLEST_SCALE) * zoom;
            if(this.level > 0)
                drawPanel(context, this.level - 1, centerX, centerY, scale * newScale / SMALLEST_SCALE, 0, true, false);
            drawPanel(context, this.level, centerX, centerY, scale * newScale, 0, canOpen, false);
        }else{
            float shake = 0;
            if(this.shakeStart >= 0 && isAnimated(clock)){
                float progress = (float)(millis - this.shakeStart) / SHAKE_MILLIS;
                if(progress < 1)
                    shake = (float)Math.sin(progress * Math.PI * 6) * 2 * (1 - progress);
            }
            boolean focused = this.isFocused() && this.getContext() != null && this.getContext().isKeyboardFocus();
            drawPanel(context, this.level, centerX, centerY, scale, shake, canOpen, focused);
        }
        context.popClip();
    }

    private static void drawPanel(DrawContext context, int level, float centerX, float centerY, float scale, float shake, boolean canOpen, boolean focused){
        context.pushTransform();
        context.translate(centerX, centerY);
        context.scale(scale, scale);
        context.translate(-PANEL_WIDTH / 2f, -PANEL_HEIGHT / 2f);
        context.sprite(GuiGraphicsHelper.SCREEN_BACKGROUND_SPRITE, 0, 0, PANEL_WIDTH, PANEL_HEIGHT);
        for(int slot = 0; slot < ROWS * COLUMNS; slot++)
            context.sprite(GuiGraphicsHelper.SLOT_SPRITE, 7 + slot % COLUMNS * 18, 7 + slot / COLUMNS * 18, 18, 18);

        for(int i = 0; i < ITEM_SLOTS.length; i++){
            if((i + level) % 3 != 0)
                context.item(ITEMS[(i + level) % ITEMS.length], 8 + ITEM_SLOTS[i] % COLUMNS * 18, 8 + ITEM_SLOTS[i] / COLUMNS * 18);
        }

        int x = 7 + CENTER_SLOT % COLUMNS * 18, y = 7 + CENTER_SLOT / COLUMNS * 18;
        if(!canOpen)
            context.fill(x + 1, y + 1, 16, 16, 0x80ff7b72);
        drawItem(context, BACKPACKS[(level + 1) % BACKPACKS.length], x + 9 + shake, y + 9, 16);
        if(!canOpen)
            context.outline(x, y, 18, 18, ThemeColour.TEXT_INVALID.argb());
        else if(focused)
            context.outline(x, y, 18, 18, ThemeColour.ACCENT.argb());
        context.popTransform();
    }

    private void use(){
        AnimationClock clock = this.getContext().getClock();
        this.updateLimit(clock);
        // There is no automatic restart without animations
        if(!isAnimated(clock) && !this.canOpen())
            this.restart(clock);
        else
            this.open(clock);
        this.nextStep = clock.getMillis() + IDLE_MILLIS;
        this.getContext().playClickSound();
        this.getContext().narrate(this);
    }

    @Override
    public boolean isFocusable(){
        return true;
    }

    @Override
    public boolean mouseClicked(MouseInput input, boolean doubleClick){
        if(!input.isLeft())
            return false;
        this.use();
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input){
        if(!input.isActivate())
            return false;
        this.use();
        return true;
    }

    @Override
    public void narrate(Narration narration){
        if(this.getContext() != null)
            this.updateLimit(this.getContext().getClock());
        if(this.maxLayers == 0){
            narration.title(OFF);
            return;
        }
        this.updateText();
        narration.title(this.levelText);
        if(!this.canOpen())
            narration.hint(DEEPEST_LEVEL);
        else if(this.isDeepWithoutLimit())
            narration.hint(DEEPER);
        narration.usage(USAGE);
    }
}
