package com.supermartijn642.packedup.preview;

import com.supermartijn642.core.gui.GuiGraphicsHelper;
import com.supermartijn642.packedup.BackpackType;
import com.supermartijn642.packedup.PackedUpConfig;
import com.supermartijn642.packedup.screen.BackpackContainerScreen;
import com.supermartijn642.papyrus.api.Message;
import com.supermartijn642.papyrus.api.screen.*;
import com.supermartijn642.papyrus.api.screen.preview.PreviewContext;
import com.supermartijn642.papyrus.api.value.Size;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

class BackpackPreview extends BasePreview {

    private static final int RESIZE_MILLIS = 250;
    private static final int PADDING = 4, TITLE_HEIGHT = 10;
    private static final int GAP = 4;
    private static final int MIN_TITLE_SLOT = 12, MIN_TEXTURE_SLOT = 10, MIN_BORDER_SLOT = 5, MIN_GRID_SLOT = 2;
    private static final int MIN_LINE_HEIGHT = 8;
    // Same colors as the background and slot textures
    private static final int SCREEN_TEXT = 0xff404040, BACKGROUND = 0xffc6c6c6, SLOT = 0xff8b8b8b, SLOT_DARK = 0xff373737, SLOT_LIGHT = 0xffffffff;

    private static final Message ONE_SLOT = PackedUpPreviews.message("packedup.config_preview.size.one_slot");
    private static final Message TOO_LARGE = PackedUpPreviews.message("packedup.config_preview.too_large");
    private static final Message DISABLED = PackedUpPreviews.message("packedup.config_preview.disabled");
    private static final Message USAGE = PackedUpPreviews.message("packedup.config_preview.backpack.usage");
    private static final Message[] NAMES = new Message[TYPES.length];

    static{
        for(BackpackType type : TYPES)
            NAMES[type.ordinal()] = PackedUpPreviews.message(type.getItem().getDescriptionId());
    }

    private static final ItemStack[][] CONTENTS = {
        {new ItemStack(Items.DIAMOND), new ItemStack(Items.BREAD), null, new ItemStack(Items.OAK_LOG), null, null, new ItemStack(Items.TORCH)},
        {new ItemStack(Items.IRON_PICKAXE), null, new ItemStack(Items.COBBLESTONE), null, new ItemStack(Items.REDSTONE)},
        {null, new ItemStack(Items.APPLE), null, null, null, new ItemStack(Items.ENDER_PEARL)}
    };

    private final boolean canPick;
    private int selected;
    private AnimatedValue rows, columns;

    private int textIndex = -1;
    private Size textSize;
    private Message sizeText;
    private String title;
    private int titleWidth;
    private List<String> warningLines;
    private int warningWidth = -1;

    BackpackPreview(PreviewContext values, BackpackType type){
        super(values);
        this.canPick = type == null;
        this.selected = type == null ? 0 : type.ordinal();
    }

    private Size getSize(){
        return this.values.get(PackedUpConfig.backpacks.get(TYPES[this.selected]).size());
    }

    private boolean isBackpackEnabled(int index){
        return this.values.get(PackedUpConfig.backpacks.get(TYPES[index]).enabled());
    }

    private void updateTexts(Size size, TextMetrics text){
        if(this.textIndex == this.selected && size.equals(this.textSize))
            return;
        this.textIndex = this.selected;
        this.textSize = size;
        if(size.area() == 1)
            this.sizeText = ONE_SLOT;
        else if(size.rows() == 1)
            this.sizeText = PackedUpPreviews.message("packedup.config_preview.size.one_row", size.columns());
        else
            this.sizeText = PackedUpPreviews.message("packedup.config_preview.size", size.rows(), size.columns(), size.area());
        this.title = text.translate(NAMES[this.selected]);
        this.titleWidth = text.width(this.title);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY){
        Rect bounds = this.getBounds();
        AnimationClock clock = context.getClock();
        Size size = this.getSize();
        this.updateTexts(size, context.getText());
        if(this.rows == null){
            this.rows = new AnimatedValue(size.rows(), RESIZE_MILLIS, false);
            this.columns = new AnimatedValue(size.columns(), RESIZE_MILLIS, false);
        }
        this.rows.set(size.rows(), clock);
        this.columns.set(size.columns(), clock);
        int rows = Math.round(this.rows.get(clock)), columns = Math.round(this.columns.get(clock));

        int step = this.getStep(), left = this.getLeft();
        int hovered = this.canPick && this.isHovered(mouseX, mouseY) ? this.getBackpackAt(mouseX, mouseY) : -1;
        for(int i = 0; i < TYPES.length; i++)
            this.drawBackpack(context, i, left + i * step, bounds.y(), step, i == hovered);

        boolean enabled = this.isBackpackEnabled(this.selected);
        boolean tooLarge = BackpackContainerScreen.getWidth(size.columns()) > context.getScreenWidth() || BackpackContainerScreen.getHeight(size.rows()) > context.getScreenHeight();
        int top = bounds.y() + step + 2;
        if(this.isWide()){
            int screenX = bounds.x() + this.getLeftWidth() + GAP, screenWidth = bounds.right() - screenX;
            int panelWidth = getPanelSize(size.columns(), getSlotSize(size.rows(), size.columns(), screenWidth, bounds.height()));
            this.drawCaption(context, bounds.x(), top, this.getLeftWidth() + (screenWidth - panelWidth) / 2, bounds.bottom() - top, enabled, tooLarge);
            this.drawScreen(context, rows, columns, screenX, bounds.y(), screenWidth, bounds.height(), enabled);
            return;
        }

        boolean small = bounds.height() < 70;
        int bottom = bounds.bottom();
        if(tooLarge && (enabled || !small))
            bottom = this.drawBottomLine(context, TOO_LARGE, bottom, ThemeColour.TEXT_CHANGED.argb());
        if(!enabled)
            bottom = this.drawBottomLine(context, DISABLED, bottom, ThemeColour.TEXT_INVALID.argb());
        if(!small || (enabled && !tooLarge))
            bottom = this.drawBottomLine(context, this.sizeText, bottom, ThemeColour.TEXT.argb());

        this.drawScreen(context, rows, columns, bounds.x(), top, bounds.width(), bottom - top - 1, enabled);
    }

    private int drawBottomLine(DrawContext context, Message message, int bottom, int color){
        drawCentered(context, message, this.getBounds().x(), bottom - LINE_HEIGHT + 1, this.getBounds().width(), color);
        return bottom - LINE_HEIGHT;
    }

    private void drawCaption(DrawContext context, int x, int y, int width, int height, boolean enabled, boolean tooLarge){
        int lines = enabled ? 1 : 2;
        boolean wrapWarning = false;
        if(tooLarge){
            if(width != this.warningWidth){
                this.warningWidth = width;
                this.warningLines = context.getText().wrap(context.getText().translate(TOO_LARGE), width);
            }
            wrapWarning = (lines + this.warningLines.size()) * MIN_LINE_HEIGHT <= height;
            lines += wrapWarning ? this.warningLines.size() : 1;
        }

        int lineHeight = Math.min(LINE_HEIGHT, height / lines);
        drawLine(context, this.sizeText, x, y, width, ThemeColour.TEXT.argb(), false);
        y += lineHeight;
        if(!enabled){
            drawLine(context, DISABLED, x, y, width, ThemeColour.TEXT_INVALID.argb(), false);
            y += lineHeight;
        }
        if(wrapWarning){
            for(String line : this.warningLines){
                context.text(line, x, y, ThemeColour.TEXT_CHANGED.argb(), false);
                y += lineHeight;
            }
        }else if(tooLarge)
            drawLine(context, TOO_LARGE, x, y, width, ThemeColour.TEXT_CHANGED.argb(), false);
    }

    private void drawBackpack(DrawContext context, int index, int x, int y, int size, boolean hovered){
        if(index == this.selected){
            context.fill(x, y, size, size, 0x30ffffff);
            context.fill(x, y + size - 1, size, 1, ThemeColour.ACCENT.argb());
            if(this.isFocused() && this.getContext() != null && this.getContext().isKeyboardFocus())
                context.outline(x, y, size, size, ThemeColour.TEXT.argb());
        }else if(hovered)
            context.fill(x, y, size, size, 0x18ffffff);
        context.item(BACKPACKS[index], x + 1, y + 1, size - 2);
        if(!this.isBackpackEnabled(index)){
            context.fill(x + 1, y + 1, size - 2, size - 2, 0xa0151a2b);
            context.line(x + size - 7, y + size - 7, x + size - 2, y + size - 2, 1.5f, ThemeColour.TEXT_INVALID.argb());
            context.line(x + size - 2, y + size - 7, x + size - 7, y + size - 2, 1.5f, ThemeColour.TEXT_INVALID.argb());
        }
    }

    private void drawScreen(DrawContext context, int rows, int columns, int areaX, int areaY, int areaWidth, int areaHeight, boolean enabled){
        float slotSize = getSlotSize(rows, columns, areaWidth, areaHeight - TITLE_HEIGHT);
        boolean showTitle = slotSize >= MIN_TITLE_SLOT && this.titleWidth <= columns * (int)slotSize;
        if(!showTitle)
            slotSize = getSlotSize(rows, columns, areaWidth, areaHeight);

        int titleHeight = showTitle ? TITLE_HEIGHT : 0;
        int width = getPanelSize(columns, slotSize), height = getPanelSize(rows, slotSize) + titleHeight;
        int x = areaX + (areaWidth - width) / 2, y = areaY + (areaHeight - height) / 2;
        context.sprite(GuiGraphicsHelper.SCREEN_BACKGROUND_SPRITE, x, y, width, height);
        if(showTitle)
            context.text(this.title, x + PADDING + 1, y + PADDING, SCREEN_TEXT, false);

        int gridX = x + PADDING, gridY = y + PADDING + titleHeight;
        if(slotSize < MIN_GRID_SLOT)
            context.fill(gridX, gridY, width - 2 * PADDING, height - 2 * PADDING, SLOT);
        else if(slotSize < MIN_BORDER_SLOT)
            drawGrid(context, gridX, gridY, rows, columns, (int)slotSize);
        else
            drawSlots(context, gridX, gridY, rows, columns, (int)slotSize);

        if(!enabled)
            context.fill(x, y, width, height, 0xb0151a2b);
    }

    private static float getSlotSize(int rows, int columns, int width, int height){
        return Math.min(18, Math.min((float)(width - 2 * PADDING) / columns, (float)(height - 2 * PADDING) / rows));
    }

    // Slots have a whole size so all grid lines are equally wide
    private static int getPanelSize(int slots, float slotSize){
        return Math.max(1, slotSize < MIN_GRID_SLOT ? Math.round(slots * slotSize) : slots * (int)slotSize) + 2 * PADDING;
    }

    private static void drawGrid(DrawContext context, int x, int y, int rows, int columns, int slotSize){
        int width = columns * slotSize, height = rows * slotSize;
        context.fill(x, y, width, height, SLOT);
        for(int column = 0; column < columns; column++)
            context.fill(x + column * slotSize, y, 1, height, BACKGROUND);
        for(int row = 0; row < rows; row++)
            context.fill(x, y + row * slotSize, width, 1, BACKGROUND);
    }

    private static void drawSlots(DrawContext context, int x, int y, int rows, int columns, int slotSize){
        // The borders in the texture would get lost at small sizes
        if(slotSize >= MIN_TEXTURE_SLOT){
            for(int row = 0; row < rows; row++){
                for(int column = 0; column < columns; column++)
                    context.sprite(GuiGraphicsHelper.SLOT_SPRITE, x + column * slotSize, y + row * slotSize, slotSize, slotSize);
            }
        }else
            drawBorders(context, x, y, rows, columns, slotSize);

        int itemSize = Math.min(16, slotSize), offset = (slotSize - itemSize) / 2;
        for(int row = 0; row < Math.min(rows, CONTENTS.length); row++){
            for(int column = 0; column < Math.min(columns, CONTENTS[row].length); column++){
                if(CONTENTS[row][column] != null)
                    context.item(CONTENTS[row][column], x + column * slotSize + offset, y + row * slotSize + offset, itemSize);
            }
        }
    }

    private static void drawBorders(DrawContext context, int x, int y, int rows, int columns, int slotSize){
        int width = columns * slotSize, height = rows * slotSize;
        context.fill(x, y, width, height, SLOT);
        for(int column = 0; column < columns; column++){
            context.fill(x + column * slotSize, y, 1, height, SLOT_DARK);
            context.fill(x + (column + 1) * slotSize - 1, y, 1, height, SLOT_LIGHT);
        }
        for(int row = 0; row < rows; row++){
            context.fill(x, y + row * slotSize, width, 1, SLOT_DARK);
            context.fill(x, y + (row + 1) * slotSize - 1, width, 1, SLOT_LIGHT);
        }
    }

    private boolean isWide(){
        return this.getBounds().width() >= 3 * this.getBounds().height();
    }

    private int getLeftWidth(){
        return Math.min(18 * TYPES.length, this.getBounds().width() * 9 / 20);
    }

    private int getStep(){
        int height = this.getBounds().height();
        // Leave space for four lines of text below the backpacks
        if(this.isWide())
            return Math.min(this.getLeftWidth() / TYPES.length, Math.max(12, Math.min(18, height - 38)));
        return Math.min(this.getBounds().width() / TYPES.length, height >= 70 ? 18 : 12);
    }

    private int getLeft(){
        return this.isWide() ? this.getBounds().x() : this.getBounds().x() + (this.getBounds().width() - this.getStep() * TYPES.length) / 2;
    }

    private int getBackpackAt(double mouseX, double mouseY){
        int step = this.getStep();
        double x = mouseX - this.getLeft(), y = mouseY - this.getBounds().y();
        return x >= 0 && x < step * TYPES.length && y >= 0 && y < step ? (int)(x / step) : -1;
    }

    private void select(int index){
        this.selected = index;
        this.getContext().playClickSound();
        this.getContext().narrate(this);
    }

    @Override
    public boolean isFocusable(){
        return this.canPick;
    }

    @Override
    public boolean mouseClicked(MouseInput input, boolean doubleClick){
        if(!this.canPick || !input.isLeft())
            return false;
        int index = this.getBackpackAt(input.x(), input.y());
        if(index < 0)
            return false;
        this.select(index);
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input){
        if(!this.canPick)
            return false;
        int index;
        if(input.is(Keys.LEFT))
            index = this.selected - 1;
        else if(input.is(Keys.RIGHT))
            index = this.selected + 1;
        else if(input.is(Keys.HOME))
            index = 0;
        else if(input.is(Keys.END))
            index = TYPES.length - 1;
        else
            return false;
        // Let the focus move on when there are no more backpacks
        if(index < 0 || index >= TYPES.length)
            return false;
        if(index != this.selected)
            this.select(index);
        return true;
    }

    @Override
    public void narrate(Narration narration){
        if(this.getContext() != null)
            this.updateTexts(this.getSize(), this.getContext().getText());
        narration.title(NAMES[this.selected]);
        if(!this.isBackpackEnabled(this.selected))
            narration.hint(DISABLED);
        else if(this.sizeText != null)
            narration.hint(this.sizeText);
        if(this.canPick)
            narration.usage(USAGE);
    }
}
