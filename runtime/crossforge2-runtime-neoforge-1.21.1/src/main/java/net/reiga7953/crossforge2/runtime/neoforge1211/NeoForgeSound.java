package net.reiga7953.crossforge2.runtime.neoforge1211;

import net.minecraft.sounds.SoundEvent;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.CrossSound;

record NeoForgeSound(Id id, SoundEvent event) implements CrossSound {
}
