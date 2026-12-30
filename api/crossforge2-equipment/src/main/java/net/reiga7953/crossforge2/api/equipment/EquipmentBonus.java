package net.reiga7953.crossforge2.api.equipment;


import java.util.Objects;

/**
 * 装備が足す力 1 つ。同じ種類のものは足し合わせる。
 *
 * @param amount -1,000 から 1,000。単位は {@link BonusKind} にある
 */
public record EquipmentBonus(BonusKind kind, double amount) {
    public EquipmentBonus {
        Objects.requireNonNull(kind, "kind");
        if (!(Math.abs(amount) <= 1_000)) {
            throw new IllegalArgumentException("装備の力は -1000 から 1000 です: " + kind + " " + amount);
        }
    }
}
