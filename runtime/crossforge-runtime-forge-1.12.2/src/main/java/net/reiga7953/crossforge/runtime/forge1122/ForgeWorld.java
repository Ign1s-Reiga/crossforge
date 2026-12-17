package net.reiga7953.crossforge.runtime.forge1122;

import net.minecraft.world.World;
import net.reiga7953.crossforge.api.Handle;
import net.reiga7953.crossforge.api.world.CrossSound;
import net.reiga7953.crossforge.api.world.CrossWorld;
import net.reiga7953.crossforge.api.world.Position;
import net.reiga7953.crossforge.api.world.SoundCategory;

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
