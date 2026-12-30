/**
 * 生き物と、落ちているアイテム。
 *
 * <pre>{@code
 * Entities entities = ctx.module(Entities.class);
 * ...
 * for (CrossLiving living : entities.living(be.world(), be.position(), 8)) {
 *     if (living.kind() == LivingKind.HOSTILE) {
 *         living.damage(2);
 *     }
 * }
 * }</pre>
 */
package net.reiga7953.crossforge2.api.entity;
