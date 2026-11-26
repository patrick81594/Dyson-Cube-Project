package com.buuz135.dysoncubeproject.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

/**
 * Client-only code called from common classes (block entity client ticks).
 * <p>
 * 26.1.2 port: NeoForge no longer strips {@code @OnlyIn(Dist.CLIENT)} members on a dedicated server. A common class whose
 * method bodies use client classes (e.g. passing a {@link SimpleSoundInstance} to the sound manager) makes the JVM verifier
 * load those classes as soon as the common class is linked, which crashes the server with NoClassDefFoundError. Keeping the
 * client code in this class means it is only loaded when one of these methods actually runs, i.e. on the client.
 */
public final class DCPClientHooks {

    private DCPClientHooks() {
    }

    public static void playBlockSound(Level level, BlockPos pos, SoundEvent sound, float volume, float pitch) {
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(sound, SoundSource.BLOCKS, volume, pitch, level.getRandom(), pos.getX(), pos.getY(), pos.getZ()));
    }

    /** Mirrors the block-breaking crack animation of a multiblock part onto its controller block. */
    public static void forwardDestroyProgress(BlockPos pos, BlockPos controllerPos) {
        var levelRenderer = Minecraft.getInstance().levelRenderer;
        var destroyingBlocks = levelRenderer.destroyingBlocks;
        for (Integer i : destroyingBlocks.keySet()) {
            var progress = destroyingBlocks.get(i);
            if (progress.getPos().equals(pos)) {
                levelRenderer.destroyBlockProgress(i, controllerPos, progress.getProgress());
            }
        }
    }
}
