/**
 * バニラとほかの MOD の装備にも効く力と、戦いと採掘の通知。
 *
 * <pre>{@code
 * DataKey<Integer> edge = registrar.dataKey("edge", DataType.INT, 0);
 * Equipment equipment = ctx.module(Equipment.class);
 * equipment.bonuses(stack -> stack.get(edge) == 0 ? List.of() : List.of(new EquipmentBonus(BonusKind.ATTACK_DAMAGE, stack.get(edge))));
 * equipment.tooltip("tooltip.examplemod.edge", stack -> stack.get(edge) == 0 ? null : List.of(stack.get(edge)));
 * }</pre>
 *
 * 元の能力値は変えず、装備している間だけ、持ち主に足す。何も登録しなければ、ゲームのイベントを 1 つも聞かない。
 */
package net.reiga7953.crossforge2.api.equipment;
