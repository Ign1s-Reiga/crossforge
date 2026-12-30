/**
 * Java で定義するエンチャント。効き目は付けず、段を読んで、共通コードで決める。
 *
 * <pre>{@code
 * Handle<CrossEnchantment> warm = ctx.module(Enchantments.class).enchantment("warm",
 *         EnchantmentDef.create(EquipmentKind.SWORD, EquipmentKind.AXE).maxLevel(3).rarity(EnchantmentRarity.RARE).cost(15, 9));
 * ctx.module(Equipment.class).onStrike(strike -> { int level = warm.get().level(strike.stack()); });
 * }</pre>
 *
 * 名前の翻訳キーは {@code enchantment.<MOD ID>.<名前>}。
 */
package net.reiga7953.crossforge2.api.enchantment;
