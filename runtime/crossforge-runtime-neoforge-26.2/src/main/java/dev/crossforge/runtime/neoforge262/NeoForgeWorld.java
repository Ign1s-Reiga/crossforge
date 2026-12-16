package dev.crossforge.runtime.neoforge262;

import dev.crossforge.api.Handle;
import dev.crossforge.api.world.CrossSound;
import dev.crossforge.api.world.CrossWorld;
import dev.crossforge.api.world.Position;
import dev.crossforge.api.world.SoundCategory;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

record NeoForgeWorld(Level level) implements CrossWorld {
    @Override
    public boolean isClient() {
        return level.isClientSide();
    }

    @Override
    public void playSound(Position pos, Handle<CrossSound> sound, SoundCategory category, float volume, float pitch) {
        level.playSound(null, pos.x(), pos.y(), pos.z(), ((NeoForgeSound) sound.get()).event(),
                SoundSource.valueOf(category.name()), volume, pitch);
    }
}
