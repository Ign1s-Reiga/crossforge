package dev.crossforge.runtime.forge1122;

import dev.crossforge.api.Handle;
import dev.crossforge.api.world.CrossSound;
import dev.crossforge.api.world.CrossWorld;
import dev.crossforge.api.world.Position;
import dev.crossforge.api.world.SoundCategory;
import net.minecraft.world.World;

final class ForgeWorld implements CrossWorld {
    private final World world;

    ForgeWorld(World world) {
        this.world = world;
    }

    @Override
    public boolean isClient() {
        return world.isRemote;
    }

    @Override
    public void playSound(Position pos, Handle<CrossSound> sound, SoundCategory category, float volume, float pitch) {
        world.playSound(null, pos.x(), pos.y(), pos.z(), ((ForgeSound) sound.get()).event(),
                net.minecraft.util.SoundCategory.valueOf(category.name()), volume, pitch);
    }
}
