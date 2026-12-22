package net.reiga7953.crossforge2.runtime.neoforge1211;

import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.world.CrossSound;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.api.world.SoundCategory;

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
