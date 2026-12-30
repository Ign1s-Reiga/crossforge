package net.reiga7953.crossforge2.api.blockentity;

import net.reiga7953.crossforge2.api.world.Direction;

/**
 * 面ごとに出すレッドストーンの強さ。0 から 15。{@link PortRule} と同じく、ブロックの状態と、保存した値だけで決める。
 * {@code be} で使えるのは {@code state}、{@code get}、{@code position} だけ。
 */
@FunctionalInterface
public interface SideLevel {
    /** @param side このブロックから見て、信号を出す向き */
    int level(CrossBlockEntity be, Direction side);
}
