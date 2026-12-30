/**
 * チェストの戦利品に、共通コードで決めた物を足す。
 *
 * <pre>{@code
 * ctx.module(Loot.class).onChestLoot(chest -> {
 *     if (chest.random().nextInt(10) == 0) {
 *         chest.add(coin.get().stack(3));
 *     }
 * });
 * }</pre>
 */
package net.reiga7953.crossforge2.api.loot;
