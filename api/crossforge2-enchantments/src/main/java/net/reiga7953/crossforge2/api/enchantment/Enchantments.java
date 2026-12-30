package net.reiga7953.crossforge2.api.enchantment;


import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Requires;

/** エンチャントの入口。{@code ctx.module(Enchantments.class)} で取得する。 */
public interface Enchantments {
    /** エンチャントを登録する。エンチャントの台、本、金床、村人の取引に、バニラのふつうのエンチャントと同じように出る。 */
    @Requires("enchantment")
    Handle<CrossEnchantment> enchantment(String path, EnchantmentDef def);
}
