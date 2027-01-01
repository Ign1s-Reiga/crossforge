package net.reiga7953.crossforge2.spi;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;

import java.util.Map;

/** 性能がデータで決まる道具と武器。性能、減り方、処理の呼び出しは crossforge2-runtime-common が {@link GearCore} に持ち、backend はゲームに聞かれたことを、そのまま聞く。 */
public interface GearBackend {
    /** 道具にするアイテム。このすぐあとに、同じ ID が {@link RegistryBackend#registerItem} に渡される。その定義の耐久は、仮の値の 2。 */
    void registerGear(Id id, GearCore core);

    /** {@link #registerGear} のアイテムの、保存されているままの、減った耐久。最大で切らない。 */
    int rawDamage(CrossItemStack stack);

    void setRawDamage(CrossItemStack stack, int damage);

    /**
     * 落とす物を変える道具があるときだけ、前提MODの仮想のデータパックに足すファイル。Global Loot Modifier の無い版では空。
     *
     * @return 名前空間と {@code .json} を除いたパス → 中身
     */
    default Map<Id, String> dropFiles() {
        return Map.of();
    }
}
