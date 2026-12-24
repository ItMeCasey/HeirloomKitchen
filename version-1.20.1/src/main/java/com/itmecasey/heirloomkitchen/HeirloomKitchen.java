package com.itmecasey.heirloomkitchen;

import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.barelycore.api.storage.BarelyCoreStorages;
import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.compat.PagesPayload;
import com.itmecasey.heirloomkitchen.script.KubeJsBridge;
import com.itmecasey.heirloomkitchen.script.ModJsBridge;

/** What every loader runs at startup. */
public final class HeirloomKitchen {
    private HeirloomKitchen() {
    }

    public static void init() {
        Settings.register();
        KitchenSounds.register();
        Content.register();
        KitchenContent.register();
        // only by face: a lookup with no face would reach the ingredients and tools
        BarelyCoreStorages.exposeItems(KitchenContent.STATION, (block, side) -> side == null ? null : block);
        BarelyCoreStorages.exposeItems(KitchenContent.PORT, (port, side) -> side == null ? null : port.station());
        BarelyCoreStorages.exposeItems(ButcherContent.BLOCK_ENTITY, (block, side) -> side == null ? null : block);
        PagesPayload.register();
        BarelyCoreEvents.datapackSync(PagesPayload::sendTo);
        BarelyCoreEvents.serverTick(Spoilage::tick);
        // food picked up off the ground is stamped first, so it stacks with what is carried
        BarelyCoreEvents.itemPickup((player, entity) -> {
            entity.setItem(Spoilage.age(entity.getItem(), player.level().getGameTime(), 0));
            return false;
        });
        ModJsBridge.install();
        KubeJsBridge.install();
        if (System.getenv("MOD_SELFTEST") != null) {
            try {
                Class.forName("com.itmecasey.heirloomkitchen.dev.SelfTest").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("MOD_SELFTEST is set but the self test is not in this build (run with -PdevTools)", e);
            }
        }
    }
}
