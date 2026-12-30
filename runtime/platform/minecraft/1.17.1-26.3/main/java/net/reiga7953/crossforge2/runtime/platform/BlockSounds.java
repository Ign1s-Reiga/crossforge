package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.level.block.SoundType;
import net.reiga7953.crossforge2.api.registry.BlockSound;

/** ブロックの音の対応。 */
final class BlockSounds {
    private BlockSounds() {
    }

    static SoundType of(BlockSound sound) {
        return switch (sound) {
            case STONE -> SoundType.STONE;
            case METAL -> SoundType.METAL;
            case WOOD -> SoundType.WOOD;
            case GRAVEL -> SoundType.GRAVEL;
            case GRASS -> SoundType.GRASS;
            case SAND -> SoundType.SAND;
            case GLASS -> SoundType.GLASS;
            case WOOL -> SoundType.WOOL;
        };
    }
}
