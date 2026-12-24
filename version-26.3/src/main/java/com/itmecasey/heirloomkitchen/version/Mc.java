package com.itmecasey.heirloomkitchen.version;

import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.heirloomkitchen.ModInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.sounds.AmbientLeavesBlockSoundPlayer;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;

/** What differs between Minecraft versions. */
public final class Mc {
    public static final BlockSetType WOOD_SET = BlockSetType.OAK;

    private Mc() {
    }

    public static BlockBehaviour.Properties wood(BlockBehaviour.Properties properties) {
        return properties.sound(SoundType.WOOD);
    }

    public static BlockBehaviour.Properties grass(BlockBehaviour.Properties properties) {
        return properties.sound(SoundType.GRASS);
    }

    /** Leaves that drop blossom petals. */
    public static Block leaves(BlockBehaviour.Properties properties) {
        return new UntintedParticleLeavesBlock(0.0F, ParticleTypes.CHERRY_LEAVES, AmbientLeavesBlockSoundPlayer.noAmbientSound(), properties);
    }

    public static void rotate(PoseStack pose, Axis axis, float degrees) {
        pose.rotateDegrees(axis, degrees);
    }

    public static boolean isFuel(net.minecraft.world.level.Level level, ItemStack stack) {
        return stack.has(DataComponents.COOKING_FUEL);
    }

    /** The number villager trades read their price from the config with. */
    public static void registerConfigNumber() {
        BarelyCoreRegistrations.register(ModInfo.ID, Registries.CONTEXT_INT_PROVIDER_TYPE, "config", name -> ConfigNumber.CODEC);
    }

    /** What a block drops when nothing in particular breaks it. For the self test. */
    public static java.util.List<ItemStack> drops(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos) {
        return Block.getDrops(state, level, pos, null);
    }

    public static int light(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.util.LightCoordsUtil.getLightCoords(level, pos);
    }
}
