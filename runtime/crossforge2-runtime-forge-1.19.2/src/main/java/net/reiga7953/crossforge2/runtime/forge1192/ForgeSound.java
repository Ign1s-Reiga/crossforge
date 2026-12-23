package net.reiga7953.crossforge2.runtime.forge1192;

import net.minecraft.sounds.SoundEvent;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.CrossSound;

record ForgeSound(Id id, SoundEvent event) implements CrossSound {
}
