package net.reiga7953.crossforge2.spi;


import net.reiga7953.crossforge2.api.equipment.BonusKind;
import net.reiga7953.crossforge2.api.equipment.EquipmentKind;
import net.reiga7953.crossforge2.api.equipment.EquipmentSlot;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;

import java.util.Optional;
import java.util.Set;

/** 装備の力と、戦いの通知。値の合計、{@code mineAlso} の判定、処理の呼び出しは crossforge2-runtime-common が {@link EquipmentCore} に持つ。 */
public interface EquipmentBackend {
    /** {@link GearBackend} の道具なら空。 */
    Optional<EquipmentKind> kind(CrossItemStack stack);

    /** 登録が締め切られたときに 1 回だけ呼ばれる。使う MOD が無ければ呼ばれない。 */
    void listen(Set<EquipmentEvent> needs, EquipmentCore core);

    /** ブロックを掘った人と、利き手の道具。 */
    interface BreakHost {
        boolean isCreative();

        /** 利き手の物の、残りの耐久。耐久の無い物と素手では {@link Integer#MAX_VALUE}。 */
        int usesLeft();

        /** ゲームの「プレイヤーが掘る」を呼ぶ。保護の MOD は、この中で起きるイベントで止める。 */
        boolean mine(BlockPosition position);
    }

    /** 倒された生き物と、倒した人。 */
    interface KillHost {
        /** 落とす物の実体を、倒した人の足元に動かす。 */
        void gatherDrops();

        /** 倒された場所に出す。 */
        void addExperience(int points);
    }

    /** 湧いた敵。スタックは写しで受け渡す。 */
    interface SpawnHost {
        CrossItemStack equipment(EquipmentSlot slot);

        void setEquipment(EquipmentSlot slot, CrossItemStack stack, boolean alwaysDrops);

        /** 敵に保存する。同じ種類の前の値は消す。最大の体力なら、体力も満たす。 */
        void addBonus(BonusKind kind, double amount);

        void setName(String key);
    }
}
