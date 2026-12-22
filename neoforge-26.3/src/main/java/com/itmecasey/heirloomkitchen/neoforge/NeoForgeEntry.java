package com.itmecasey.heirloomkitchen.neoforge;

import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.barelycore.api.storage.BarelyCoreStorages;
import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.neoforge.compat.PagesPayload;
import com.itmecasey.heirloomkitchen.neoforge.script.ModJsBridge;
import net.neoforged.fml.common.Mod;

@Mod(ModInfo.ID)
public final class NeoForgeEntry {
    public NeoForgeEntry() {
        Settings.register();
        Content.register();
        KitchenContent.register();
        BarelyCoreStorages.exposeItems(KitchenContent.STATION, (block, side) -> block);
        PagesPayload.register();
        BarelyCoreEvents.datapackSync(PagesPayload::sendTo);
        BarelyCoreEvents.serverTick(Spoilage::tick);
        // food picked up off the ground is stamped first, so it stacks with what is carried
        BarelyCoreEvents.itemPickup((player, entity) -> {
            entity.setItem(Spoilage.age(entity.getItem(), player.level().getGameTime(), 0));
            return false;
        });
        ModJsBridge.install();
        if (System.getenv("MOD_SELFTEST") != null) {
            try {
                Class.forName("com.itmecasey.heirloomkitchen.neoforge.dev.SelfTest").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("MOD_SELFTEST is set but the self test is not in this build (run with -PdevTools)", e);
            }
        }
    }
}
