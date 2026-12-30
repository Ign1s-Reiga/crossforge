package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.reiga7953.crossforge2.api.registry.BlockSound;

/** ブロックの音の対応。 */
final class BlockSounds {
    private BlockSounds() {
    }

    static ResourceKey<BlockSoundSet> of(BlockSound sound) {
        return switch (sound) {
            case STONE -> BlockSoundSets.STONE;
            case METAL -> BlockSoundSets.METAL;
            case WOOD -> BlockSoundSets.WOOD;
            case GRAVEL -> BlockSoundSets.GRAVEL;
            case GRASS -> BlockSoundSets.GRASS;
            case SAND -> BlockSoundSets.SAND;
            case GLASS -> BlockSoundSets.GLASS;
            case WOOL -> BlockSoundSets.WOOL;
        };
    }
}
