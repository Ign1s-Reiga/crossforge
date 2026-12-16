package dev.crossforge.runtime.forge1122;

import dev.crossforge.api.Id;
import dev.crossforge.api.world.CrossSound;
import net.minecraft.util.SoundEvent;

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
