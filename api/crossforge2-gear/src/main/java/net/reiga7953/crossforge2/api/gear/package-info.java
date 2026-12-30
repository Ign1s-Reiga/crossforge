/**
 * 性能がスタックのデータで決まる、道具と武器。
 *
 * <pre>{@code
 * DataKey<Integer> level = registrar.dataKey("level", DataType.INT, 0);
 * Handle<CrossItem> pickaxe = ctx.module(Gear.class).gear("pickaxe",
 *         ItemDef.create().creativeTab(CreativeTab.TOOLS_AND_UTILITIES),
 *         GearDef.tool(ToolType.PICKAXE).stats(stack -> Optional.of(GearStats.create(200)
 *                 .miningSpeed(6 + stack.get(level)).tier(ToolTier.IRON).attackDamage(3).attackSpeed(1.2f))));
 * }</pre>
 *
 * 使い切っても消えずに残り、{@link net.reiga7953.crossforge2.api.gear.Gear#repair} で直すまで、素手と同じになる。
 */
package net.reiga7953.crossforge2.api.gear;
