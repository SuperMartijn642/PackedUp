package com.supermartijn642.packedup.packets;

import com.supermartijn642.core.TextComponents;
import com.supermartijn642.core.network.BasePacket;
import com.supermartijn642.core.network.PacketContext;
import com.supermartijn642.packedup.BackpackItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.EnumHand;

/**
 * Created 4/29/2020 by SuperMartijn642
 */
public class PacketRename implements BasePacket {

    public static final int MAX_NAME_LENGTH = 23;

    private EnumHand hand;
    private String name;

    public PacketRename(EnumHand hand, String name){
        this.hand = hand;
        this.name = name == null ? null : name.trim();
    }

    public PacketRename(){
    }

    @Override
    public void write(PacketBuffer buffer){
        buffer.writeBoolean(this.hand == EnumHand.MAIN_HAND);
        buffer.writeBoolean(this.name != null);
        if(this.name != null)
            buffer.writeString(this.name);
    }

    @Override
    public void read(PacketBuffer buffer){
        this.hand = buffer.readBoolean() ? EnumHand.MAIN_HAND : EnumHand.OFF_HAND;
        this.name = buffer.readBoolean() ? buffer.readString(32767) : "";
    }

    @Override
    public void handle(PacketContext context){
        EntityPlayer player = context.getSendingPlayer();
        if(player != null){
            ItemStack stack = player.getHeldItem(this.hand);

            if(stack.isEmpty() || !(stack.getItem() instanceof BackpackItem))
                return;

            if(player.openContainer != player.inventoryContainer)
                return;

            String name = this.name == null ? null : this.name.trim();
            if(name != null && name.length() > MAX_NAME_LENGTH)
                name = name.substring(0, MAX_NAME_LENGTH);

            stack = stack.copy();
            if(name == null || name.isEmpty() || name.equals(TextComponents.item(stack.getItem()).format()))
                stack.clearCustomName();
            else
                stack.setStackDisplayName(name);
            player.setHeldItem(this.hand, stack);
        }
    }
}
