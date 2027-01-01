package net.reiga7953.crossforge2.spi;


import net.reiga7953.crossforge2.api.equipment.BonusKind;
import net.reiga7953.crossforge2.api.equipment.EquipmentSlot;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;

import java.util.Map;

/** 装備の力と、戦いの通知の共通部。どれも、{@link EquipmentBackend#listen} で頼まれたものだけを呼べばよい。 */
public interface EquipmentCore {
    /**
     * その場所にあるスタックが足す力の合計。正しい場所でないか、力が無ければ空。例外を投げない。
     * {@link BonusKind#MINING_SPEED} は入らない。
     */
    Map<BonusKind, Double> bonuses(EquipmentSlot slot, CrossItemStack stack);

    /**
     * 利き手の道具が効くブロックを掘る速さ。クライアントとサーバーの両方で呼ぶ。例外を投げない。
     *
     * @param speed ほかの MOD の分も入った、いまの速さ
     */
    float miningSpeed(CrossItemStack stack, float speed);

    /** @param damage 相手の体力から引かれる量。いまの体力より多くてもよい。0 以下なら何もしない */
    void strike(CrossPlayer player, CrossItemStack stack, EntityBackend.LivingHost target, float damage);

    /** 物が落ちる道具で掘り、保護の MOD が止めなかったときだけ呼ぶ。{@link EquipmentBackend.BreakHost#mine} の中から呼んでもよい。 */
    void breaking(CrossPlayer player, CrossItemStack stack, CrossWorld world, BlockPosition position, CrossBlockState state, EquipmentBackend.BreakHost host);

    void kill(CrossPlayer player, CrossItemStack stack, EntityBackend.LivingHost target, EquipmentBackend.KillHost host);

    void spawn(EntityBackend.LivingHost living, CrossWorld world, EquipmentBackend.SpawnHost host);
}
