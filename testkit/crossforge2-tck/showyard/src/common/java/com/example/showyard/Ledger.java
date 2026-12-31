package com.example.showyard;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.ModContext;
import net.reiga7953.crossforge2.api.blockentity.BlockEntities;
import net.reiga7953.crossforge2.api.blockentity.BlockEntityDef;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntityType;
import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.event.BlockUseContext;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.CreativeTab;
import net.reiga7953.crossforge2.api.registry.CrossBlock;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.screen.CrossScreen;
import net.reiga7953.crossforge2.api.screen.ScreenDef;
import net.reiga7953.crossforge2.api.screen.Screens;

import java.util.LinkedHashMap;
import java.util.Map;

/** 在庫の一覧の画面を開くブロック。中身は、いつも同じ 29 種類で、2 ページになる。 */
final class Ledger {
    /** 頼まれたものを、順に並べたもの。 */
    static final DataField<String> ORDERS = DataField.of("orders", DataType.STRING, "");
    /** どの版にもあるアイテム。 */
    private static final String[] ITEMS = {"iron_ingot", "gold_ingot", "diamond", "stone", "dirt", "cobblestone", "sand", "gravel", "obsidian", "glass",
            "bread", "apple", "bowl", "string", "feather", "gunpowder", "wheat", "flint", "bucket", "saddle", "redstone", "leather", "paper", "book", "egg",
            "compass", "clock", "cake", "ender_pearl"};
    /** 数の出し方が変わるところ。残りは 1 個。 */
    private static final long[] COUNTS = {0, 999, 12_345, 654_321, 7_000_000, 5_000_000_000L};

    private final Handle<CrossScreen> screen;
    final Handle<CrossBlockEntityType> type;

    Ledger(ModContext ctx) {
        Handle<CrossBlock> block = ctx.module(Registrar.class).block("ledger", BlockDef.create(BlockMaterial.METAL).creativeTab(CreativeTab.FUNCTIONAL_BLOCKS).onUse(use -> {
            if (!use.isClientWorld()) {
                open(use);
            }
            return UseResult.SUCCESS;
        }));
        Map<Id, Long> stock = new LinkedHashMap<>();
        for (int i = 0; i < ITEMS.length; i++) {
            stock.put(Id.of("minecraft", ITEMS[i]), i < COUNTS.length ? COUNTS[i] : 1);
        }
        type = ctx.module(BlockEntities.class).attach(block, BlockEntityDef.create().data(ORDERS));
        screen = ctx.module(Screens.class).screen(type, ScreenDef.create(176, 226).stock(7, 18, 9, 3, be -> stock,
                (be, player, item, count) -> be.set(ORDERS, be.get(ORDERS) + item.path() + " x" + count + ";")).playerInventory(8, 142));
    }

    private void open(BlockUseContext use) {
        screen.get().open(use.player(), use.position());
    }
}
