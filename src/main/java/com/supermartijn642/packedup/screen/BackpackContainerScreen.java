package com.supermartijn642.packedup.screen;

import com.supermartijn642.core.ClientUtils;
import com.supermartijn642.core.TextComponents;
import com.supermartijn642.core.gui.ScreenUtils;
import com.supermartijn642.core.gui.widget.BaseContainerWidget;
import com.supermartijn642.core.gui.widget.WidgetRenderContext;
import com.supermartijn642.packedup.PackedUpClient;
import net.minecraft.client.gui.Font;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * Created 2/7/2020 by SuperMartijn642
 */
public class BackpackContainerScreen extends BaseContainerWidget<BackpackContainer> {

    private static final ResourceLocation CORNERS = ResourceLocation.fromNamespaceAndPath("packedup", "textures/gui/corners.png");

    public static int getWidth(int columns){
        return columns > 9 ? 14 + columns * 18 : 176;
    }

    public static int getHeight(int rows){
        return 112 + 18 * rows;
    }

    private Component displayName;

    public BackpackContainerScreen(){
        super(0, 0, 0, 0);
    }

    @Override
    public void initialize(){
        super.initialize();
        this.displayName = trimText(this.container.bagName, this.container.columns * 18);
    }

    @Override
    public Component getNarrationMessage(){
        return this.displayName;
    }

    @Override
    public int width(){
        return getWidth(this.container.columns);
    }

    @Override
    public int height(){
        return getHeight(this.container.rows);
    }

    @Override
    public void renderBackground(WidgetRenderContext context, int mouseX, int mouseY){
        if(this.container.columns == 9)
            ScreenUtils.drawScreenBackground(context.poseStack(), 0, 0, this.width(), this.height());
        else{
            int backpackWidth = this.container.columns * 18 + 14;
            int offset = (this.width() - backpackWidth) / 2;
            int height = this.container.rows * 18 + 23;
            ScreenUtils.drawScreenBackground(context.poseStack(), offset, 0, backpackWidth, height);
            ScreenUtils.drawScreenBackground(context.poseStack(), Math.max(0, (backpackWidth - 176) / 2f), height - 9, 176, this.height() - height + 9);
            ScreenUtils.bindTexture(CORNERS);
            if(this.container.columns > 9){
                ScreenUtils.drawTexture(context.poseStack(), Math.max(0, (backpackWidth - 176) / 2f), height - 3, 3, 3, 0, 0, 0.5f, 0.5f);
                ScreenUtils.drawTexture(context.poseStack(), Math.max(0, (backpackWidth - 176) / 2f) + 176 - 3, height - 3, 3, 3, 0.5f, 0, 0.5f, 0.5f);
                ScreenUtils.fillRect(context.poseStack(), Math.max(0, (backpackWidth - 176) / 2f), height - 9, 176, 6, 0xffC6C6C6);
            }else{
                ScreenUtils.drawTexture(context.poseStack(), offset, height - 9, 3, 3, 0, 0.5f, 0.5f, 0.5f);
                ScreenUtils.drawTexture(context.poseStack(), offset + backpackWidth - 3, height - 9, 3, 3, 0.5f, 0.5f, 0.5f, 0.5f);
                ScreenUtils.fillRect(context.poseStack(), offset + 3, height - 9, backpackWidth - 6, 3, 0xffC6C6C6);
            }
        }
        super.renderBackground(context, mouseX, mouseY);
    }

    @Override
    public void renderForeground(WidgetRenderContext context, int mouseX, int mouseY){
        int offset = (this.container.columns - 9) * 18 / 2;
        ScreenUtils.drawString(context.poseStack(), this.displayName, 8.0F - Math.min(0, offset), 6.0F, 4210752);
        ScreenUtils.drawString(context.poseStack(), ClientUtils.getPlayer().getInventory().getDisplayName(), 8.0F + Math.max(0, offset), this.height() - 96 + 3, 4210752);

        super.renderForeground(context, mouseX, mouseY);
    }

    @Override
    public boolean keyPressed(int keyCode, boolean hasBeenHandled){
        hasBeenHandled |= super.keyPressed(keyCode, hasBeenHandled);
        if(!hasBeenHandled && PackedUpClient.OPEN_BAG_KEY.matches(keyCode, -1)){
            ((LocalPlayer)this.container.player).closeContainer();
            hasBeenHandled = true;
        }
        return hasBeenHandled;
    }

    private static Component trimText(Component textComponent, int width){
        String text = TextComponents.format(textComponent);
        Font font = ClientUtils.getFontRenderer();
        int length = 0;
        while(length < text.length() && font.width(text.substring(0, length + 1) + "...") < width)
            length++;
        return TextComponents.string(length < text.length() ? text.substring(0, length) + "..." : text).get();
    }
}
