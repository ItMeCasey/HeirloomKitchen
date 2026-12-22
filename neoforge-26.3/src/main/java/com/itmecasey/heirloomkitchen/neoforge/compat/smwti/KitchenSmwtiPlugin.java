package com.itmecasey.heirloomkitchen.neoforge.compat.smwti;

import com.itmecasey.heirloomkitchen.neoforge.KitchenBlockEntity;
import com.itmecasey.smwti.api.CommonRegistration;
import com.itmecasey.smwti.api.ISmwtiPlugin;
import com.itmecasey.smwti.api.SmwtiPlugin;
import net.minecraft.network.chat.Component;

/** Show Me What This Is: what a station is making and how far along. It finds this class by its annotation. */
@SmwtiPlugin
public class KitchenSmwtiPlugin implements ISmwtiPlugin {
    @Override
    public void register(CommonRegistration registration) {
        registration.serverBlock((tooltip, level, pos, entity, detailed) -> {
            if (entity instanceof KitchenBlockEntity block && block.recipe() != null) {
                Component dish = block.recipe().result().create().getHoverName();
                tooltip.bar(dish, block.fraction(), 0xC98F4A);
            }
        });
    }
}
