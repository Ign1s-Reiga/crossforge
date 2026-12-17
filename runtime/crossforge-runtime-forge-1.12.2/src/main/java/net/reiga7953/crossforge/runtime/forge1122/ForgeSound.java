package net.reiga7953.crossforge.runtime.forge1122;

import net.minecraft.util.SoundEvent;
import net.reiga7953.crossforge.api.Id;
import net.reiga7953.crossforge.api.world.CrossSound;

final class ForgeSound implements CrossSound {
    private final Id id;
    private final SoundEvent event;

    ForgeSound(Id id, SoundEvent event) {
        this.id = id;
        this.event = event;
    }

    @Override
    public Id id() {
        return id;
    }

    SoundEvent event() {
        return event;
    }
}
