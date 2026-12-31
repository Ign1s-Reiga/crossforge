package com.example.showyard;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.ModContext;
import net.reiga7953.crossforge2.api.blockentity.BlockEntities;
import net.reiga7953.crossforge2.api.blockentity.BlockEntityDef;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntityType;
import net.reiga7953.crossforge2.api.blockentity.ItemStorage;
import net.reiga7953.crossforge2.api.blockentity.PortMode;
import net.reiga7953.crossforge2.api.blockentity.SlotsDef;
import net.reiga7953.crossforge2.api.equipment.Equipment;
import net.reiga7953.crossforge2.api.event.BlockUseContext;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.recipe.MachineIo;
import net.reiga7953.crossforge2.api.recipe.MachineRecipe;
import net.reiga7953.crossforge2.api.recipe.RecipeKind;
import net.reiga7953.crossforge2.api.recipe.RecipeKindDef;
import net.reiga7953.crossforge2.api.recipe.Recipes;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.CreativeTab;
import net.reiga7953.crossforge2.api.registry.CrossBlock;
import net.reiga7953.crossforge2.api.registry.CrossItem;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.screen.CrossScreen;
import net.reiga7953.crossforge2.api.screen.ScreenDef;
import net.reiga7953.crossforge2.api.screen.Screens;
import net.reiga7953.crossforge2.api.world.CrossPlayer;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** この MOD の全アイテムを、クリエイティブモードの人に 1 個ずつ渡すブロックと、何の見本かを書いた説明。手順は TckClientCatalogue にある。 */
final class Counter {
    /** 並べる順。説明の翻訳キーは {@code about.showyard.<名前>}。 */
    private static final String[] ITEMS = {
            "catalogue", "counter", "pointer", "arrow", "watcher", "hook", "chest", "machine", "crate", "vault", "conduit", "lamp",
            "tin_ore", "electric_furnace", "crusher", "battery", "ledger", "mixer", "pipe", "tile", "crate_heavy", "vein_ore", "lens", "sprout",
            "bloom", "tin_ingot", "tin_gear", "wet_clay", "dry_clay", "file", "pellet", "gear_sword", "gear_pickaxe", "gear_axe", "gear_shovel", "gear_hoe",
            "prod", "wand"};
    /** 渡す物を作る場所。画面にも出さず、ほかのブロックからも触れない。 */
    private static final SlotsDef TRAY = SlotsDef.create("tray", 1).output(0).connect((be, side) -> PortMode.NONE);
    private static final MachineIo IO = MachineIo.of(TRAY);

    /** ブロックのアイテムを作る API は無いので、素材の要らないレシピで作る。 */
    private final Map<Id, Handle<RecipeKind>> samples = new LinkedHashMap<>();
    private final Handle<CrossItem> file;
    private final Handle<CrossScreen> screen;

    /** @param file 耐久のあるアイテム。{@link #isCreative} が使う */
    Counter(ModContext ctx, Handle<CrossItem> file) {
        this.file = file;
        Recipes recipes = ctx.module(Recipes.class);
        Map<Id, Long> stock = new LinkedHashMap<>();
        for (String name : ITEMS) {
            Id id = Id.of("showyard", name);
            samples.put(id, recipes.kind("counter_" + name, RecipeKindDef.create().items(0, 1)));
            stock.put(id, 1L);
            ctx.capabilities().ifUsable("equipment.tooltip", () -> ctx.module(Equipment.class).tooltip("about.showyard." + name,
                    stack -> stack.itemId().equals(id) ? Collections.emptyList() : null));
        }
        Handle<CrossBlock> block = ctx.module(Registrar.class).block("counter",
                BlockDef.create(BlockMaterial.WOOD).creativeTab(CreativeTab.FUNCTIONAL_BLOCKS).onUse(this::use));
        Handle<CrossBlockEntityType> type = ctx.module(BlockEntities.class).attach(block, BlockEntityDef.create().items(TRAY));
        screen = ctx.module(Screens.class).screen(type, ScreenDef.create(302, 228)
                .text(8, 18, "screen.showyard.counter.hint", Collections.emptyList())
                .stock(7, 30, 16, 3, be -> stock, (be, player, item, count) -> give(be, player, item))
                .playerInventory(70, 148));
    }

    private UseResult use(BlockUseContext use) {
        if (!use.isClientWorld()) {
            if (isCreative(use.player())) {
                screen.get().open(use.player(), use.position());
            } else {
                use.player().showMessage("message.showyard.counter.refused");
            }
        }
        return UseResult.SUCCESS;
    }

    /** 頼んだ数に関係なく 1 個。画面を開いたあとで、クリエイティブモードでなくなった人にも渡さない。 */
    private void give(CrossBlockEntity be, CrossPlayer player, Id item) {
        MachineRecipe sample = samples.get(item).get().find(be, IO).orElse(null);
        if (sample != null && isCreative(player) && sample.finish()) {
            ItemStorage tray = be.items(TRAY);
            tray.giveTo(player, 0);
            // 持ちきれなければ捨てる。残すと、次に頼んだ物と入れ替わる
            tray.extract(0, 1);
        }
    }

    /** モードを調べる API は無いので、クリエイティブモードの人が使うと耐久が減らないことで見分ける。 */
    private boolean isCreative(CrossPlayer player) {
        CrossItemStack stack = file.get().stack(1);
        stack.damage(1, player);
        return stack.damage() == 0;
    }
}
