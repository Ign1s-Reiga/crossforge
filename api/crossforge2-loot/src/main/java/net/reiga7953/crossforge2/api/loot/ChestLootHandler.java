package net.reiga7953.crossforge2.api.loot;


/** チェストの中身を足す処理。{@link Loot#onChestLoot} に渡す。 */
@FunctionalInterface
public interface ChestLootHandler {
    void fill(ChestLootContext context);
}
