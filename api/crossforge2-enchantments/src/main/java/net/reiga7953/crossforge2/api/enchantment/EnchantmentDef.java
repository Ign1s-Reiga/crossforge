package net.reiga7953.crossforge2.api.enchantment;


import net.reiga7953.crossforge2.api.equipment.EquipmentKind;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/** エンチャントの定義。値の範囲は、登録するときに調べる。 */
public final class EnchantmentDef {
    private final Set<EquipmentKind> kinds;
    private int maxLevel = 1;
    private EnchantmentRarity rarity = EnchantmentRarity.UNCOMMON;
    private int firstCost = 10;
    private int costPerLevel = 10;

    private EnchantmentDef(Set<EquipmentKind> kinds) {
        this.kinds = kinds;
    }

    /** @param kinds 付けられる装備。1 つ以上 */
    public static EnchantmentDef create(EquipmentKind... kinds) {
        Set<EquipmentKind> all = EnumSet.noneOf(EquipmentKind.class);
        all.addAll(Arrays.asList(kinds));
        return new EnchantmentDef(Collections.unmodifiableSet(all));
    }

    /** 最大の段。1 から 5。初めは 1。 */
    public EnchantmentDef maxLevel(int level) {
        this.maxLevel = level;
        return this;
    }

    /** 初めは {@link EnchantmentRarity#UNCOMMON}。 */
    public EnchantmentDef rarity(EnchantmentRarity rarity) {
        this.rarity = Objects.requireNonNull(rarity, "rarity");
        return this;
    }

    /**
     * 台で出るのに要る強さの下限。上限は、下限 + 30。初めは 10 と 10。
     *
     * @param first    段 1 の下限。1 から 100
     * @param perLevel 段が 1 つ上がるごとに足す分。0 から 100
     */
    public EnchantmentDef cost(int first, int perLevel) {
        this.firstCost = first;
        this.costPerLevel = perLevel;
        return this;
    }

    public Set<EquipmentKind> kinds() {
        return kinds;
    }

    public int maxLevel() {
        return maxLevel;
    }

    public EnchantmentRarity rarity() {
        return rarity;
    }

    /** その段の下限。 */
    public int cost(int level) {
        return firstCost + costPerLevel * (level - 1);
    }

    /** 登録したあとで変えられないように、写しを作る。 */
    public EnchantmentDef copy() {
        return new EnchantmentDef(kinds).maxLevel(maxLevel).rarity(rarity).cost(firstCost, costPerLevel);
    }
}
