package net.reiga7953.crossforge2.spi;


/** 装備の処理のうち、使う MOD があるもの。backend は、ここに入っているものだけを、ゲームのイベントにつなぐ。 */
public enum EquipmentEvent {
    /** {@link EquipmentCore#bonuses} と {@link EquipmentCore#miningSpeed}。 */
    BONUS,
    TOOLTIP,
    STRIKE,
    BREAKING,
    KILL,
    SPAWN
}
