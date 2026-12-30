package net.reiga7953.crossforge2.api.blockentity;

import net.reiga7953.crossforge2.api.world.Direction;

/**
 * 面ごとの扱い。ブロックの状態と、保存した値だけで決める。
 * 出し入れのたびではなく、状態か値が変わったときに呼ばれる。{@code be} で使えるのは
 * {@code state}、{@code get}、{@code position} だけ。
 */
@FunctionalInterface
public interface PortRule {
    PortMode mode(CrossBlockEntity be, Direction side);
}
