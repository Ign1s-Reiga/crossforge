package net.reiga7953.crossforge2.api.screen;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.world.CrossPlayer;

import java.util.Optional;

/** 見本の枠を押したときの処理。呼ばれ方は {@link ButtonHandler} と同じ。 */
@FunctionalInterface
public interface SampleHandler {
    /** @param item プレイヤーがカーソルに持っているアイテムの ID。何も持っていなければ空。クライアントの申告ではなく、サーバーが知っているもの */
    void set(CrossBlockEntity be, CrossPlayer player, Optional<Id> item);
}
