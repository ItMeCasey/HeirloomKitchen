package com.itmecasey.heirloomkitchen.compat.jade;

import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.compat.LookAt;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** Jade finds this by its annotation, so nothing here loads without it. */
@WailaPlugin
public class KitchenJadePlugin implements IWailaPlugin {
    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(ModInfo.ID, "block");
    private static final String KEY = "heirloomkitchen";

    private enum Data implements IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            for (LookAt.Row row : LookAt.block(accessor.getLevel(), accessor.getPosition(), accessor.getBlockEntity())) {
                data.putString(KEY, Component.Serializer.toJson(row.text(), accessor.getLevel().registryAccess()));
                data.putInt(KEY + "Percent", Math.round(row.fraction() * 100));
            }
        }

        @Override
        public ResourceLocation getUid() {
            return UID;
        }
    }

    private enum Lines implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            if (data.contains(KEY)) {
                tooltip.add(Component.empty().append(Component.Serializer.fromJson(data.getString(KEY), accessor.getLevel().registryAccess()))
                        .append(" " + data.getInt(KEY + "Percent") + "%"));
            }
        }

        @Override
        public ResourceLocation getUid() {
            return UID;
        }
    }

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(Data.INSTANCE, com.itmecasey.heirloomkitchen.KitchenBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(Lines.INSTANCE, Block.class);
    }
}
