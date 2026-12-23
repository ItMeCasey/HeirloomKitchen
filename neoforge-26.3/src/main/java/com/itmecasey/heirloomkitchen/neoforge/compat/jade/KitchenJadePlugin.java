package com.itmecasey.heirloomkitchen.neoforge.compat.jade;

import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.neoforge.compat.LookAt;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.StreamServerDataProvider;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.BoxStyle;
import snownee.jade.api.ui.JadeUI;
import snownee.jade.api.view.ProgressView;

/** Jade finds this by its annotation, so nothing here loads without it. The server sends the finished lines. */
@WailaPlugin
public class KitchenJadePlugin implements IWailaPlugin {
    private static final Identifier UID = Identifier.fromNamespaceAndPath(ModInfo.ID, "block");

    /** The server half: works the lines out for the block looked at. */
    private enum Data implements StreamServerDataProvider<BlockAccessor, List<LookAt.Row>> {
        INSTANCE;

        @Override
        public boolean shouldRequestData(BlockAccessor accessor) {
            return LookAt.covers(accessor.getBlockState(), accessor.getBlockEntity());
        }

        @Override
        public List<LookAt.Row> streamData(BlockAccessor accessor) {
            return LookAt.block(accessor.getLevel(), accessor.getPosition(), accessor.getBlockEntity());
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, List<LookAt.Row>> streamCodec() {
            return LookAt.Row.LIST_CODEC;
        }

        @Override
        public Identifier getUid() {
            return UID;
        }
    }

    /** The client half: draws the lines the server sent. */
    private enum Lines implements IComponentProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            for (LookAt.Row row : Data.INSTANCE.decodeFromData(accessor).orElse(List.of())) {
                if (row.fraction() >= 0) {
                    tooltip.add(JadeUI.progress(new ProgressView(ProgressView.Part.of(row.fraction(), 0xFF000000 | row.color()),
                            row.text().copy().withStyle(ChatFormatting.WHITE), JadeUI.progressStyle(), BoxStyle.nestedBox())));
                } else if (row.item().isEmpty()) {
                    tooltip.add(row.text());
                } else {
                    tooltip.add(JadeUI.smallItem(row.item()));
                    tooltip.append(row.text());
                }
            }
        }

        @Override
        public Identifier getUid() {
            return UID;
        }
    }

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(Data.INSTANCE, Block.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(Lines.INSTANCE, Block.class);
    }
}
