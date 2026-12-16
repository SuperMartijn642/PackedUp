package com.supermartijn642.packedup.packets;

import com.supermartijn642.core.TextComponents;
import com.supermartijn642.core.network.BasePacket;
import com.supermartijn642.core.network.PacketContext;
import com.supermartijn642.packedup.BackpackItem;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.Hand;

/**
 * Created 4/29/2020 by SuperMartijn642
 */
public class PacketRename implements BasePacket {

    public static final int MAX_NAME_LENGTH = 23;

    private Hand hand;
    private String name;

    public PacketRename(Hand hand, String name){
        this.hand = hand;
        this.name = name == null ? null : name.trim();
    }

    public PacketRename(){
    }

    @Override
    public void write(PacketBuffer buffer){
        buffer.writeBoolean(this.hand == Hand.MAIN_HAND);
        buffer.writeBoolean(this.name != null);
        if(this.name != null)
            buffer.writeUtf(this.name);
    }

    @Override
    public void read(PacketBuffer buffer){
        this.hand = buffer.readBoolean() ? Hand.MAIN_HAND : Hand.OFF_HAND;
        this.name = buffer.readBoolean() ? buffer.readUtf(32767) : "";
    }

    @Override
    public void handle(PacketContext context){
        PlayerEntity player = context.getSendingPlayer();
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
                stack.resetHoverName();
            else
                stack.setHoverName(TextComponents.string(name).get());
            player.setItemInHand(this.hand, stack);
        }
    }
}
