package dev.crossforge.tck;

import dev.crossforge.api.Id;
import dev.crossforge.api.ModContext;
import dev.crossforge.api.ModInitializer;
import dev.crossforge.api.event.UseResult;
import dev.crossforge.api.item.CrossItemStack;
import dev.crossforge.api.item.DataKey;
import dev.crossforge.api.item.DataType;
import dev.crossforge.api.registry.BlockDef;
import dev.crossforge.api.registry.BlockMaterial;
import dev.crossforge.api.registry.ItemDef;
import dev.crossforge.api.registry.Registrar;
import dev.crossforge.runtime.CrossForgeException;

import java.util.Locale;

/** examplemod が使わない型を確かめるための、適合性テスト自身の MOD。 */
public final class TckMod implements ModInitializer {
    public static final String MOD_ID = "crossforge_tck";
    static final Id PROBE = Id.of(MOD_ID, "probe");

    private static DataKey<Integer> number;
    private static DataKey<String> text;
    private static DataKey<Boolean> flag;
    /** 規則に反して保持した窓口。 */
    private static CrossItemStack retained;

    @Override
    public void onInitialize(ModContext ctx) {
        Registrar r = ctx.module(Registrar.class);
        number = r.dataKey("number", DataType.INT, 0);
        text = r.dataKey("text", DataType.STRING, "none");
        flag = r.dataKey("flag", DataType.BOOL, false);
        r.item("probe", ItemDef.create().onUse(use -> {
            retained = use.stack();
            return UseResult.SUCCESS;
        }));
        for (BlockMaterial material : BlockMaterial.values()) {
            r.block(blockPath(material), BlockDef.create(material).strength(2.0f, 3.0f));
        }
    }

    static Id blockId(BlockMaterial material) {
        return Id.of(MOD_ID, blockPath(material));
    }

    private static String blockPath(BlockMaterial material) {
        return material.name().toLowerCase(Locale.ROOT) + "_block";
    }

    /** 保持した窓口をイベントの外で使い、出た診断の番号を返す。 */
    static String useRetained() {
        try {
            retained.count();
            return "";
        } catch (CrossForgeException e) {
            return e.code();
        }
    }

    static void fill(CrossItemStack stack) {
        stack.set(number, -7);
        stack.set(text, "日本語 \"quoted\"");
        stack.set(flag, true);
    }

    static void clear(CrossItemStack stack) {
        stack.remove(number);
        stack.remove(text);
        stack.remove(flag);
    }

    static String describe(CrossItemStack stack) {
        return stack.get(number) + " / " + stack.get(text) + " / " + stack.get(flag);
    }
}
