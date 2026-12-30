package net.reiga7953.crossforge2.api.entity;

import net.reiga7953.crossforge2.api.Id;

/** ポーション効果の種類。{@link Entities#vanillaEffect} で得る。MOD は実装しない。 */
public interface CrossEffect {
    Id id();
}
