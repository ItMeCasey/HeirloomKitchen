package com.itmecasey.heirloomkitchen.neoforge.compat.smwti;

import com.itmecasey.heirloomkitchen.neoforge.compat.LookAt;
import com.itmecasey.smwti.api.CommonRegistration;
import com.itmecasey.smwti.api.ISmwtiPlugin;
import com.itmecasey.smwti.api.SmwtiPlugin;

/** Show Me What This Is finds this by its annotation, so nothing here loads without it. */
@SmwtiPlugin
public class KitchenSmwtiPlugin implements ISmwtiPlugin {
    @Override
    public void register(CommonRegistration registration) {
        registration.serverBlock((tooltip, level, pos, entity, detailed) -> {
            for (LookAt.Row row : LookAt.block(level, pos, entity)) {
                if (row.fraction() >= 0) {
                    tooltip.bar(row.text(), row.fraction(), row.color());
                } else if (row.item().isEmpty()) {
                    tooltip.add(row.text());
                } else {
                    tooltip.item(row.item(), row.text());
                }
            }
        });
    }
}
