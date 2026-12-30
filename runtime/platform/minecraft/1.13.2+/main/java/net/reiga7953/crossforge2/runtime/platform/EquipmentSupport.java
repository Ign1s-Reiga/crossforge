package net.reiga7953.crossforge2.runtime.platform;

import net.reiga7953.crossforge2.spi.EquipmentBackend;

import java.util.Optional;

/** 装備の力と戦いの通知の入口（設計書 43 章）。 */
final class EquipmentSupport {
    private EquipmentSupport() {
    }

    static Optional<EquipmentBackend> backend() {
        return Optional.of(new PlatformEquipment());
    }
}
