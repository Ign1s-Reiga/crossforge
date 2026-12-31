package com.example.showyard;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.ModContext;
import net.reiga7953.crossforge2.api.blockentity.BlockEntities;
import net.reiga7953.crossforge2.api.blockentity.BlockEntityDef;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntityType;
import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.blockentity.EnergyDef;
import net.reiga7953.crossforge2.api.blockentity.PortMode;
import net.reiga7953.crossforge2.api.blockentity.SlotsDef;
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
import net.reiga7953.crossforge2.api.registry.Placement;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.screen.CrossScreen;
import net.reiga7953.crossforge2.api.screen.ScreenDef;
import net.reiga7953.crossforge2.api.screen.Screens;
import net.reiga7953.crossforge2.api.world.BlockProperty;
import net.reiga7953.crossforge2.api.world.Direction;

import java.util.stream.IntStream;

/** レシピで動く機械。画面と処理は、設計書 26 章の「小さな電気炉」と同じ。枠の数と、バニラのレシピを使うかだけを変えられる。 */
final class PoweredMachine {
    private static final BlockProperty<Direction> FACING = BlockProperty.horizontal("facing");
    private static final BlockProperty<Boolean> ACTIVE = BlockProperty.bool("active");
    static final EnergyDef ENERGY = EnergyDef.create("energy", 10_000)
            .maxInsert(200)
            .connect((be, side) -> side == be.state().get(FACING) ? PortMode.NONE : PortMode.INSERT);
    static final DataField<Integer> PROGRESS = DataField.of("progress", DataType.INT, 0).validIf(n -> n >= 0);
    static final DataField<Integer> DURATION = DataField.of("duration", DataType.INT, 0).validIf(n -> n >= 0);
    static final DataField<String> RECIPE = DataField.of("recipe", DataType.STRING, "");
    private static final int VANILLA_COST = 20;

    private final MachineIo io;
    private final Handle<RecipeKind> kind;
    private final RecipeKind smelting;
    final Handle<CrossBlockEntityType> type;
    private final Handle<CrossScreen> screen;

    PoweredMachine(ModContext ctx, String name, String kindName, int inputs, int outputs, boolean usesSmelting) {
        Recipes recipes = ctx.module(Recipes.class);
        kind = recipes.kind(kindName, RecipeKindDef.create().items(inputs, outputs).integer("energy", 1, 1000, VANILLA_COST));
        smelting = usesSmelting ? recipes.smelting() : null;

        // 初めの inputs 個が素材、残りが完成品。正面からは出し入れできない
        SlotsDef slots = SlotsDef.create("slots", inputs + outputs)
                .output(IntStream.range(inputs, inputs + outputs).toArray())
                .connect((be, side) -> side == be.state().get(FACING) ? PortMode.NONE : PortMode.BOTH);
        io = MachineIo.of(slots);
        Handle<CrossBlock> block = ctx.module(Registrar.class).block(name, BlockDef.create(BlockMaterial.METAL).creativeTab(CreativeTab.FUNCTIONAL_BLOCKS)
                .strength(3.5f, 6.0f)
                .facing(FACING, Placement.TOWARD_PLAYER)
                .property(ACTIVE)
                .onUse(this::openScreen));
        type = ctx.module(BlockEntities.class).attach(block, BlockEntityDef.create()
                .items(slots)
                .energy(ENERGY)
                .data(PROGRESS, DURATION, RECIPE)
                .onServerTick(this::tick));
        // 電気炉の素材の枠は 56 から。2 つめの素材は左に、2 つめの完成品は右に並べる
        screen = ctx.module(Screens.class).screen(type, ScreenDef.create(176, 166)
                .energyBar(8, 17, ENERGY)
                .slots(slots, 0, inputs, 1, 74 - 18 * inputs, 35)
                .arrow(79, 34, be -> be.get(PROGRESS), be -> be.get(DURATION))
                .slots(slots, inputs, outputs, 1, 116, 35)
                .playerInventory(8, 84));
    }

    private UseResult openScreen(BlockUseContext use) {
        if (!use.isClientWorld()) {
            screen.get().open(use.player(), use.position());
        }
        return UseResult.SUCCESS;
    }

    private void tick(CrossBlockEntity be) {
        // 先に MOD のレシピ、無ければバニラのかまどのレシピを使う
        MachineRecipe own = kind.get().find(be, io).orElse(null);
        MachineRecipe recipe = own != null || smelting == null ? own : smelting.find(be, io).orElse(null);
        if (recipe == null || !recipe.fits()) {
            be.set(PROGRESS, 0);
            be.setState(ACTIVE, false);
            return;
        }
        if (!recipe.id().toString().equals(be.get(RECIPE))) {
            be.set(RECIPE, recipe.id().toString());
            be.set(PROGRESS, 0);
        }
        be.set(DURATION, recipe.duration());
        // 電気が足りない間は、進みを保ったまま止まる
        if (!be.energy(ENERGY).consume(own != null ? own.integer("energy") : VANILLA_COST)) {
            be.setState(ACTIVE, false);
            return;
        }
        be.setState(ACTIVE, true);
        be.set(PROGRESS, be.get(PROGRESS) + 1);
        if (be.get(PROGRESS) >= recipe.duration() && recipe.finish()) {
            be.set(PROGRESS, 0);
        }
    }
}
