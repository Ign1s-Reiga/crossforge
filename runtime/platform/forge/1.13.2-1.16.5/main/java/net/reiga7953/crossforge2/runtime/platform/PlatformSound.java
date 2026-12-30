package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.util.SoundEvent;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.CrossSound;

final class PlatformSound implements CrossSound {
    private final Id id;
    private final SoundEvent event;

    PlatformSound(Id id, SoundEvent event) {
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

    static PlatformSound of(Id id) {
        return new PlatformSound(id, new SoundEvent(Locations.of(id)));
    }
}
