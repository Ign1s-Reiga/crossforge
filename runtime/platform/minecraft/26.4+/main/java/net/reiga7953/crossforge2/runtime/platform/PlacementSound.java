package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockState;

final class PlacementSound {
    private PlacementSound() {
    }

    /** 置いた人にも届くように、だれも除かずに鳴らす。 */
    static void play(Level level, BlockPos pos, BlockState placed, Player player) {
        BlockSoundSet sounds = placed.getSounds(level, pos, player);
        sounds.placeSound().ifPresent(sound ->
                level.playSound(null, pos, sound.value(), SoundSource.BLOCKS, (sounds.volume() + 1) / 2, sounds.pitch() * 0.8F));
    }
}
