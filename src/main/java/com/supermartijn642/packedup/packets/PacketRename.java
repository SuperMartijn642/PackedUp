package com.supermartijn642.packedup.packets;

import com.supermartijn642.core.TextComponents;
import com.supermartijn642.core.network.BasePacket;
import com.supermartijn642.core.network.PacketContext;
import com.supermartijn642.packedup.BackpackItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Created 4/29/2020 by SuperMartijn642
 */
public class PacketRename implements BasePacket {

    public static final int MAX_NAME_LENGTH = 23;

    private InteractionHand hand;
    private String name;

    public PacketRename(InteractionHand hand, String name){
        this.hand = hand;
        this.name = name == null ? null : name.trim();
    }

    public PacketRename(){
    }

    @Override
    public void write(FriendlyByteBuf buffer){
        buffer.writeBoolean(this.hand == InteractionHand.MAIN_HAND);
        buffer.writeBoolean(this.name != null);
        if(this.name != null)
            buffer.writeUtf(this.name);
    }

    @Override
    public void read(FriendlyByteBuf buffer){
        this.hand = buffer.readBoolean() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        this.name = buffer.readBoolean() ? buffer.readUtf(32767) : "";
    }

    @Override
    public void handle(PacketContext context){
        Player player = context.getSendingPlayer();
        if(player != null){
            ItemStack stack = player.getItemInHand(this.hand);

            if(stack.isEmpty() || !(stack.getItem() instanceof BackpackItem))
                return;
            if(player.containerMenu != player.inventoryMenu)
                return;

            String name = this.name == null ? null : this.name.trim();
            if(name != null && name.length() > MAX_NAME_LENGTH)
                name = name.substring(0, MAX_NAME_LENGTH);

            stack = stack.copy();
            if(name == null || name.isEmpty() || name.equals(TextComponents.item(stack.getItem()).format()))
                stack.remove(DataComponents.CUSTOM_NAME);
            else
                stack.set(DataComponents.CUSTOM_NAME, TextComponents.string(name).get());
            player.setItemInHand(this.hand, stack);
        }
    }
}
