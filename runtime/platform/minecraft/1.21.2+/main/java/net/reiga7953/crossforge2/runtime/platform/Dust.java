package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.particles.DustParticleOptions;

final class Dust {
    private Dust() {
    }

    static DustParticleOptions of(int rgb) {
        return new DustParticleOptions(rgb, 1);
    }
}
