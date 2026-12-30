/**
 * アイテムと生き物ごとの数の表。JSON に書き、データパックで変えられる。
 *
 * <pre>{@code
 * ValueTable essence = ctx.module(Values.class).table("essence", "heat", "water");
 * ...
 * int heat = essence.item(world, stack.itemId()).map(row -> row.values().get("heat")).orElse(0);
 * }</pre>
 */
package net.reiga7953.crossforge2.api.values;
