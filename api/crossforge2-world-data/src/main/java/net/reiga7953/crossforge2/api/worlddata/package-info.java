/**
 * ワールドに保存するデータ。
 *
 * <pre>{@code
 * OwnerData<Integer> points = ctx.module(WorldData.class).perOwner("points", DataType.INT, 0);
 * ...
 * points.set(world, owner, points.get(world, owner) + 1);
 * }</pre>
 */
package net.reiga7953.crossforge2.api.worlddata;
