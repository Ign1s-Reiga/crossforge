/**
 * まっすぐ飛んでいく弾。
 *
 * <pre>{@code
 * static final DataField<Integer> CHARGE = DataField.of("charge", DataType.INT, 0);
 * ...
 * Projectiles projectiles = ctx.module(Projectiles.class);
 * Handle<CrossProjectileType> spark = projectiles.projectile("spark", ProjectileDef.create(sparkItem).data(CHARGE).lifetime(40)
 *         .onHitBlock((projectile, hit) -> charge(projectile.world(), hit.position(), projectile.get(CHARGE))));
 * ...
 * projectiles.launch(world, spark.get(), from, 0.5, 0, 0, projectile -> projectile.set(CHARGE, 10));
 * }</pre>
 *
 * 見た目は、{@link net.reiga7953.crossforge2.api.projectile.ProjectileDef#create} に渡したアイテムの絵。
 */
package net.reiga7953.crossforge2.api.projectile;
