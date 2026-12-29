package com.supermartijn642.packedup.preview;

import com.supermartijn642.packedup.BackpackType;
import com.supermartijn642.papyrus.api.Message;
import com.supermartijn642.papyrus.api.screen.Widget;
import com.supermartijn642.papyrus.api.screen.preview.PreviewContext;

public class PackedUpPreviews {

    public static Widget backpack(PreviewContext context, BackpackType type){
        return new BackpackPreview(context, type);
    }

    public static Widget nestedBackpacks(PreviewContext context){
        return new NestedBackpackPreview(context);
    }

    public static Widget death(PreviewContext context){
        return DeathPreview.create(context);
    }

    public static Widget lava(PreviewContext context){
        return LavaPreview.create(context);
    }

    // The English texts are only in the language generator
    static Message message(String translationKey, Object... arguments){
        return Message.translatable(translationKey, translationKey, arguments);
    }
}
