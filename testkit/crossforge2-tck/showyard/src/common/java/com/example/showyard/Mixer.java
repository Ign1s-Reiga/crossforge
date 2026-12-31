package com.example.showyard;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.ModContext;
import net.reiga7953.crossforge2.api.blockentity.BlockEntities;
import net.reiga7953.crossforge2.api.blockentity.BlockEntityDef;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntityType;
import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.blockentity.SlotsDef;
import net.reiga7953.crossforge2.api.blockentity.TankDef;
import net.reiga7953.crossforge2.api.event.BlockUseContext;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.recipe.MachineIo;
import net.reiga7953.crossforge2.api.recipe.MachineRecipe;
import net.reiga7953.crossforge2.api.recipe.RecipeKind;
import net.reiga7953.crossforge2.api.recipe.RecipeKindDef;
import net.reiga7953.crossforge2.api.recipe.Recipes;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.CreativeTab;
import net.reiga7953.crossforge2.api.registry.CrossBlock;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.screen.CrossScreen;
import net.reiga7953.crossforge2.api.screen.ScreenDef;
import net.reiga7953.crossforge2.api.screen.Screens;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** 水と溶岩で動く機械。水のタンクには、独自の液体も入る。バケツの出し入れ（充填機）と、ボタンで選ぶ 3 つの処理（丸石、黒曜石、集水）をする。 */
final class Mixer {
    /** 0 は中身の入ったバケツ、1 は空いたバケツ、2 は空のバケツ、3 は満たしたバケツ。 */
    private static final SlotsDef BUCKETS = SlotsDef.create("buckets", 4).output(1, 3);
    private static final SlotsDef RESULT = SlotsDef.create("result", 1).output(0);
    private static final TankDef WATER = TankDef.create("water", 4000).accept(fluid -> fluid.path().equals("water") || fluid.path().equals("brine"));
    private static final TankDef LAVA = TankDef.create("lava", 4000).accept(fluid -> fluid.path().equals("lava"));
    private static final TankDef PRODUCT = TankDef.create("product", 4000).output();
    private static final List<TankDef> TANKS = Arrays.asList(WATER, LAVA, PRODUCT);
    private static final MachineIo IO = MachineIo.of(RESULT).tanks(WATER, LAVA, PRODUCT);
    private static final List<String> MODES = Arrays.asList("cobblestone", "obsidian", "water");
    static final DataField<Integer> MODE = DataField.of("mode", DataType.INT, 0).validIf(mode -> mode >= 0 && mode < MODES.size());
    /** 見本の枠で選んだアイテム。空なら空文字。 */
    static final DataField<String> SAMPLE = DataField.of("sample", DataType.STRING, "");
    private static final DataField<Integer> PROGRESS = DataField.of("progress", DataType.INT, 0);
    private static final DataField<Integer> DURATION = DataField.of("duration", DataType.INT, 0);

    private final List<Handle<RecipeKind>> kinds = new ArrayList<>();
    private final Handle<CrossScreen> screen;
    /** 登録していなければ null。 */
    final Handle<CrossBlockEntityType> type;

    Mixer(ModContext ctx) {
        Recipes recipes = ctx.module(Recipes.class);
        for (String mode : MODES) {
            // 集水だけが、素材を使わない
            kinds.add(recipes.kind("mixing_" + mode, RecipeKindDef.create().items(0, 1).fluids(mode.equals("water") ? 0 : 2, 1)));
        }
        // 使えないターゲットでは、レシピの種類だけを決めて、ブロックは登録しない
        if (!ctx.capabilities().isUsable("transfer.fluid") || !ctx.capabilities().isUsable("blockentity.kept-on-item")
                || !ctx.capabilities().isUsable("screen.controls")) {
            type = null;
            screen = null;
            return;
        }
        Handle<CrossBlock> block = ctx.module(Registrar.class).block("mixer", BlockDef.create(BlockMaterial.METAL).creativeTab(CreativeTab.FUNCTIONAL_BLOCKS).onUse(this::use));
        type = ctx.module(BlockEntities.class).attach(block, BlockEntityDef.create()
                .items(BUCKETS).items(RESULT).tank(WATER).tank(LAVA).tank(PRODUCT).data(MODE, SAMPLE, PROGRESS, DURATION).onServerTick(this::tick));
        List<String> names = MODES.stream().map(mode -> "screen.showyard.mixer.mode." + mode).collect(Collectors.toList());
        screen = ctx.module(Screens.class).screen(type, ScreenDef.create(176, 166)
                .tank(8, 17, WATER).tank(28, 17, LAVA).tank(152, 17, PRODUCT)
                .slot(BUCKETS, 0, 50, 17).slot(BUCKETS, 1, 50, 61).slot(BUCKETS, 2, 130, 17).slot(BUCKETS, 3, 130, 61).slot(RESULT, 0, 108, 35)
                .button(70, 17, 56, 14, names, be -> be.get(MODE), (be, player) -> be.set(MODE, (be.get(MODE) + 1) % MODES.size()))
                .sample(50, 39, be -> be.get(SAMPLE).isEmpty() ? Optional.empty() : Optional.of(Id.parse(be.get(SAMPLE))),
                        (be, player, item) -> be.set(SAMPLE, item.map(Id::toString).orElse("")))
                // どのターゲットにも無いアイテムを見せようとする。押すと、上の見本を空にする
                .sample(130, 39, be -> Optional.of(Id.of("showyard", "missing")), (be, player, item) -> be.set(SAMPLE, ""))
                .tooltip(70, 17, 56, 14, "screen.showyard.mixer.mode.about", List.of())
                .arrow(78, 35, be -> be.get(PROGRESS), be -> be.get(DURATION))
                .choice(70, 57, Arrays.asList("screen.showyard.mixer.idle", "screen.showyard.mixer.working"), be -> be.get(DURATION) > 0 ? 1 : 0)
                .text(70, 68, "screen.showyard.mixer.progress", List.of(be -> be.get(PROGRESS), be -> be.get(DURATION)))
                .playerInventory(8, 84));
    }

    /** バケツならタンクに使い、それ以外は画面を開く。 */
    private UseResult use(BlockUseContext use) {
        if (use.isClientWorld()) {
            return UseResult.SUCCESS;
        }
        CrossBlockEntity be = type.get().at(use.world(), use.position()).get();
        if (TANKS.stream().noneMatch(tank -> be.tank(tank).useContainer(use))) {
            screen.get().open(use.player(), use.position());
        }
        return UseResult.SUCCESS;
    }

    private void tick(CrossBlockEntity be) {
        if (!be.tank(WATER).emptyContainer(BUCKETS, 0, BUCKETS, 1)) {
            be.tank(LAVA).emptyContainer(BUCKETS, 0, BUCKETS, 1);
        }
        be.tank(PRODUCT).fillContainer(BUCKETS, 2, BUCKETS, 3);

        MachineRecipe recipe = kinds.get(be.get(MODE)).get().find(be, IO).filter(MachineRecipe::fits).orElse(null);
        be.set(DURATION, recipe == null ? 0 : recipe.duration());
        be.set(PROGRESS, recipe == null ? 0 : be.get(PROGRESS) + 1);
        if (recipe != null && be.get(PROGRESS) >= recipe.duration()) {
            recipe.finish();
            be.set(PROGRESS, 0);
        }
    }

    static String describe(CrossBlockEntity be) {
        return TANKS.stream().map(tank -> be.tank(tank).fluid().map(Id::path).orElse("empty") + " " + be.tank(tank).amount())
                .collect(Collectors.joining(", ")) + ", mode " + be.get(MODE);
    }
}
