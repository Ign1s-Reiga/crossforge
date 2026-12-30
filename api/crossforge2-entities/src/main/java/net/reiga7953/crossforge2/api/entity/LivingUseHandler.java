package net.reiga7953.crossforge2.api.entity;

import net.reiga7953.crossforge2.api.event.UseResult;

/**
 * アイテムを手に持って、生き物を右クリックしたときの処理。{@link Entities#onItemUse} に渡す。クライアント側とサーバー側の両方で呼ばれる。
 *
 * <p>SUCCESS と CONSUME は処理したことを表す。PASS と FAIL は処理しなかったことを表し、{@code ItemDef.onUse} の処理に進む。
 */
@FunctionalInterface
public interface LivingUseHandler {
    UseResult use(LivingUseContext context);
}
