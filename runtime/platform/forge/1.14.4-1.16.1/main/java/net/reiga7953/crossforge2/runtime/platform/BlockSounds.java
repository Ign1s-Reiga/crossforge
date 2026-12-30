package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.SoundType;
import net.reiga7953.crossforge2.api.registry.BlockSound;

/** ブロックの音の対応。 */
final class BlockSounds {
    private BlockSounds() {
    }

    static SoundType of(BlockSound sound) {
        switch (sound) {
            case STONE:
                return SoundType.STONE;
            case METAL:
                return SoundType.METAL;
            case WOOD:
                return SoundType.WOOD;
            case GRAVEL:
                return SoundType.GROUND;
            case GRASS:
                return SoundType.PLANT;
            case SAND:
                return SoundType.SAND;
            case GLASS:
                return SoundType.GLASS;
            case WOOL:
                return SoundType.CLOTH;
            default:
                throw new AssertionError(sound);
        }
    }
}
