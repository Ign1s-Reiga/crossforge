package net.reiga7953.crossforge2.spi;


import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.enchantment.EnchantmentDef;
import net.reiga7953.crossforge2.api.item.CrossItemStack;

/** エンチャント。 */
public interface EnchantmentBackend {
    /** エンチャントの定義のうち、共通部がデータパックに書くもの。 */
    enum Files {
        /** 何も書かない。backend が、付けられる装備まで決める。 */
        NONE,
        /** 付けられる装備のタグ {@code <MOD ID>:enchantable/<名前>}。 */
        TAGS,
        /** タグと、エンチャントそのもの。 */
        ALL
    }

    Files files();

    /** @param def 検査済みで、あとから変わらない写し。{@link Files#ALL} なら、覚えておかなくてよい */
    void registerEnchantment(Id id, EnchantmentDef def);

    /** スタックに付いている段。無ければ 0。 */
    int level(Id id, CrossItemStack stack);
}
