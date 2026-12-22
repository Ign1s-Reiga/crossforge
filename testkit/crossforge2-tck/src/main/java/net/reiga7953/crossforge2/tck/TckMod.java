package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.ModContext;
import net.reiga7953.crossforge2.api.ModInitializer;
import net.reiga7953.crossforge2.api.event.Hand;
import net.reiga7953.crossforge2.api.event.ItemUseContext;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.modern.Attachments;
import net.reiga7953.crossforge2.api.network.Networking;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.BlockSound;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.registry.ToolTier;
import net.reiga7953.crossforge2.api.registry.ToolType;
import net.reiga7953.crossforge2.runtime.CrossForgeException;

import java.util.Locale;
import java.util.function.Consumer;

/** examplemod が使わない型を確かめるための、適合性テスト自身の MOD。 */
public final class TckMod implements ModInitializer {
    public static final String MOD_ID = "crossforge2_tck";
    static final Id PROBE = Id.of(MOD_ID, "probe");
    static final Id FRAGILE = Id.of(MOD_ID, "fragile");
    static final Id NESTED = Id.of(MOD_ID, "nested/item");

    private static DataKey<Integer> number;
    private static DataKey<String> text;
    private static DataKey<Boolean> flag;
    /** 規則に反して保持した窓口。 */
    private static CrossItemStack retained;
    static Hand lastHand;
    /** probe と fragile を使ったときに実行する、手順ごとに差し替える処理。 */
    static Consumer<ItemUseContext> onUse = use -> { };

    @Override
    public void onInitialize(ModContext ctx) {
        TckNetwork.register(ctx.module(Networking.class));
        if (ctx.capabilities().isUsable("modern.data-attachment")) {
            TckModern.register(ctx.module(Attachments.class));
        }
        Registrar r = ctx.module(Registrar.class);
        number = r.dataKey("number", DataType.INT, 0);
        text = r.dataKey("text", DataType.STRING, "none");
        flag = r.dataKey("flag", DataType.BOOL, false);
        ItemDef probe = ItemDef.create().onUse(use -> {
            retained = use.stack();
            lastHand = use.hand();
            onUse.accept(use);
            return UseResult.SUCCESS;
        });
        r.item("probe", probe);
        r.item("fragile", probe.durability(128));
        r.item("nested/item", ItemDef.create());
        for (BlockMaterial material : BlockMaterial.values()) {
            r.block(blockPath(material), BlockDef.create(material).strength(2.0f, 3.0f));
        }
        // 材質の初めの値を個別に変えたブロック
        r.block(TIERED.path(), BlockDef.create(BlockMaterial.STONE).strength(2.0f, 3.0f).toolTier(ToolTier.IRON));
        r.block(CUSTOM.path(), BlockDef.create(BlockMaterial.DIRT).strength(2.0f, 3.0f)
                .sound(BlockSound.GLASS).tool(ToolType.PICKAXE).requiresTool(true));
    }

    static final Id TIERED = Id.of(MOD_ID, "tiered_block");
    static final Id CUSTOM = Id.of(MOD_ID, "custom_block");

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
