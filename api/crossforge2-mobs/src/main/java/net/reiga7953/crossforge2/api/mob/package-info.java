/**
 * 独自の生き物。
 *
 * <pre>{@code
 * static final DataField<String> COLOR = DataField.of("color", DataType.STRING, "white").synced();
 * ...
 * Mobs mobs = ctx.module(Mobs.class);
 * Handle<CrossMobType> fowl = mobs.mob("fowl", MobDef.create().size(0.5, 0.9).health(6)
 *         .behaviors(MobBehavior.SWIM, MobBehavior.PANIC, MobBehavior.BREED, MobBehavior.WANDER)
 *         .food("cf:wheat_seeds").data(COLOR).texturedBy(COLOR));
 * }</pre>
 *
 * 見た目は {@code crossforge/entity_models/fowl.json}、草地に湧かせるなら {@code crossforge/spawns/} の JSON に書く。
 */
package net.reiga7953.crossforge2.api.mob;
