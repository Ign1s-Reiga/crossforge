package net.reiga7953.crossforge2.api.equipment;


import net.reiga7953.crossforge2.api.entity.CrossLiving;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.CrossWorld;

import java.util.Random;

/**
 * 敵が湧いたときの文脈。湧き出し機やコマンドで出したものも来る。MOD を入れる前からいた敵は、次に読み込まれたときに 1 回だけ来る。
 */
public interface SpawnContext {
    CrossLiving living();

    CrossWorld world();

    /** 種は、敵の UUID で決まる。同じ敵なら、どのターゲットでも同じ列になる。 */
    Random random();

    /** 装備の写し。無ければ空。 */
    CrossItemStack equipment(EquipmentSlot slot);

    /**
     * 装備を差し替える。渡したスタックの写しを持たせる。
     *
     * @param alwaysDrops 倒されたときに、耐久を減らさずに必ず落とす。{@code false} なら、落とす割合を変えない
     */
    void setEquipment(EquipmentSlot slot, CrossItemStack stack, boolean alwaysDrops);

    /**
     * この敵に力を足す。装備と違って、敵に保存される。種類ごとに 1 つで、もう一度呼ぶと替わる。最大の体力なら、体力も満たす。
     *
     * @param bonus {@link BonusKind#MINING_SPEED} は渡せない
     */
    void addBonus(EquipmentBonus bonus);

    /**
     * 頭の上に出る名前を付ける。1.12.2 では、サーバーの言語（ふつうは英語）になる。
     *
     * @param key 翻訳キー
     */
    void setName(String key);
}
