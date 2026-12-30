/**
 * MOD 独自の液体。
 *
 * <pre>{@code
 * Handle<CrossFluid> steam = ctx.module(Fluids.class).fluid("steam", FluidDef.create().color(0xD8E0E8));
 * TankDef tank = TankDef.create("steam", 8000).accept(steam.id()::equals);
 * }</pre>
 */
package net.reiga7953.crossforge2.api.fluid;
