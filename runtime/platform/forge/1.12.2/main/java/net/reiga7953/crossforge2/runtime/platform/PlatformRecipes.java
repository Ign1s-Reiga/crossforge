package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.NonNullList;
import net.minecraftforge.oredict.OreDictionary;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.spi.RecipeBackend;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

final class PlatformRecipes implements RecipeBackend {
    /** バニラのかまどが、どのアイテムにも掛ける時間。 */
    private static final int SMELTING_TIME = 200;

    /** この版のかまどのレシピには、ID も時間も無い。 */
    @Override
    public Optional<Smelting> smelting(CrossWorld world, CrossItemStack input) {
        ItemStack result = FurnaceRecipes.instance().getSmeltingResult(((PlatformStack) input).stack());
        if (result.isEmpty()) {
            return Optional.empty();
        }
        CrossItemStack copy = new PlatformStack(result.copy());
        return Optional.of(new Smelting(copy.itemId(), copy, SMELTING_TIME));
    }

    @Override
    public int burnTime(CrossItemStack stack) {
        return TileEntityFurnace.getItemBurnTime(((PlatformStack) stack).stack());
    }

    /** タグの代わりに鉱石辞書を使う。名前は、対応表が {@code ore:} を付けて小文字にしている。 */
    @Override
    public Set<Id> itemsInTag(Id tag) {
        Set<Id> items = new HashSet<>();
        if (tag.namespace().equals("ore")) {
            for (String name : OreDictionary.getOreNames()) {
                if (name.equalsIgnoreCase(tag.path())) {
                    OreDictionary.getOres(name).forEach(ore -> add(items, ore));
                }
            }
        }
        return items;
    }

    /** 種類を問わない登録は、種類ごとの ID に開く。 */
    private static void add(Set<Id> items, ItemStack ore) {
        if (ore.getMetadata() != OreDictionary.WILDCARD_VALUE) {
            items.add(new PlatformStack(ore).itemId());
            return;
        }
        items.add(new PlatformStack(new ItemStack(ore.getItem())).itemId());
        if (ore.getHasSubtypes()) {
            // shortcut: クリエイティブの一覧に出ない種類は、素材として使えない。使う MOD が見つかったら、メタデータ値を順に調べる
            NonNullList<ItemStack> variants = NonNullList.create();
            ore.getItem().getSubItems(CreativeTabs.SEARCH, variants);
            variants.forEach(variant -> items.add(new PlatformStack(variant).itemId()));
        }
    }
}
