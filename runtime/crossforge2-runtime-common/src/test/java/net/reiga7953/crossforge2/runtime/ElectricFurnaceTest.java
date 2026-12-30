package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.ModContext;
import net.reiga7953.crossforge2.api.ModInitializer;
import net.reiga7953.crossforge2.api.blockentity.BlockEntities;
import net.reiga7953.crossforge2.api.blockentity.BlockEntityDef;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntityType;
import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.blockentity.EnergyDef;
import net.reiga7953.crossforge2.api.blockentity.PortMode;
import net.reiga7953.crossforge2.api.blockentity.SlotsDef;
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
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.BlockProperty;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.runtime.FakeGame.FakeBlock;
import net.reiga7953.crossforge2.spi.AmountPort;
import net.reiga7953.crossforge2.spi.RecipeBackend.Smelting;
import net.reiga7953.crossforge2.spi.RecipeFile;
import net.reiga7953.crossforge2.spi.SlotPort;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static net.reiga7953.crossforge2.runtime.FakeGame.stack;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 設計書 26 章の「小さな電気炉」が、そのまま動くこと。 */
class ElectricFurnaceTest {
    /** 26 章の共通コード。章のコードを変えたら、ここも直す。 */
    static final class ElectricFurnaceMod implements ModInitializer {
        private static final BlockProperty<Direction> FACING = BlockProperty.horizontal("facing");
        private static final BlockProperty<Boolean> ACTIVE = BlockProperty.bool("active");

        /** 枠 0 が素材、枠 1 が完成品。正面からは出し入れできない。 */
        private static final SlotsDef SLOTS = SlotsDef.create("slots", 2)
                .output(1)
                .connect((be, side) -> side == be.state().get(FACING) ? PortMode.NONE : PortMode.BOTH);
        private static final EnergyDef ENERGY = EnergyDef.create("energy", 10_000)
                .maxInsert(200)
                .connect((be, side) -> side == be.state().get(FACING) ? PortMode.NONE : PortMode.INSERT);
        private static final DataField<Integer> PROGRESS = DataField.of("progress", DataType.INT, 0).validIf(n -> n >= 0);
        private static final DataField<Integer> DURATION = DataField.of("duration", DataType.INT, 0).validIf(n -> n >= 0);
        private static final DataField<String> RECIPE = DataField.of("recipe", DataType.STRING, "");
        private static final MachineIo IO = MachineIo.of(SLOTS);
        private static final int VANILLA_COST = 20;

        private Handle<CrossBlock> block;
        private Handle<RecipeKind> kind;
        private RecipeKind smelting;
        private Handle<CrossScreen> screen;

        @Override
        public void onInitialize(ModContext ctx) {
            Recipes recipes = ctx.module(Recipes.class);
            kind = recipes.kind("electric_smelting", RecipeKindDef.create().items(1, 1).integer("energy", 1, 1000, VANILLA_COST));
            smelting = recipes.smelting();

            block = ctx.module(Registrar.class).block("electric_furnace", BlockDef.create(BlockMaterial.METAL)
                    .strength(3.5f, 6.0f)
                    .creativeTab(CreativeTab.FUNCTIONAL_BLOCKS)
                    .facing(FACING, Placement.TOWARD_PLAYER)
                    .property(ACTIVE)
                    .onUse(use -> {
                        if (!use.isClientWorld()) screen.get().open(use.player(), use.position());
                        return UseResult.SUCCESS;
                    }));

            Handle<CrossBlockEntityType> furnace = ctx.module(BlockEntities.class).attach(block, BlockEntityDef.create()
                    .items(SLOTS)
                    .energy(ENERGY)
                    .data(PROGRESS, DURATION, RECIPE)
                    .onServerTick(this::tick));

            screen = ctx.module(Screens.class).screen(furnace, ScreenDef.create(176, 166)
                    .energyBar(8, 17, ENERGY)
                    .slot(SLOTS, 0, 56, 35)
                    .arrow(79, 34, be -> be.get(PROGRESS), be -> be.get(DURATION))
                    .slot(SLOTS, 1, 116, 35)
                    .playerInventory(8, 84));
        }

        private void tick(CrossBlockEntity be) {
            // 先に MOD のレシピ、無ければバニラのかまどのレシピを使う
            MachineRecipe own = kind.get().find(be, IO).orElse(null);
            MachineRecipe recipe = own != null ? own : smelting.find(be, IO).orElse(null);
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

    private final FakeGame game = new FakeGame();
    private final ElectricFurnaceMod mod = new ElectricFurnaceMod();
    private FakeBlock furnace;

    private void tick(int times) {
        for (int i = 0; i < times; i++) {
            furnace.core.serverTick();
        }
    }

    private SlotPort items() {
        return furnace.core.itemPort(Direction.UP).get();
    }

    private AmountPort energy() {
        return furnace.core.energyPort(Direction.UP).get();
    }

    private String slots() {
        return items().get(0) + ", " + items().get(1);
    }

    private boolean isActive() {
        return furnace.state.get(ElectricFurnaceMod.ACTIVE);
    }

    /** 開発環境では窓口がプロキシで包まれるので、両方で動かす。 */
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void smeltsFromStartToFinish(boolean development) {
        game.development = development;
        CrossForgeRuntime runtime = new CrossForgeRuntime(game, true);
        runtime.initialize("mymod", "2.0", mod);
        game.tags.put(Id.of("c", "ores/iron"), Set.of(Id.of("test", "iron_ore"), Id.of("test", "deep_iron_ore")));
        runtime.reloadRecipes(List.of(new RecipeFile(Id.of("mymod", "iron"), true, ("{\"type\": \"mymod:electric_smelting\","
                + "\"ingredients\": [{\"tag\": \"c:ores/iron\"}], \"results\": [{\"item\": \"test:iron\", \"count\": 2}],"
                + "\"duration\": 10, \"energy\": 50}").getBytes(StandardCharsets.UTF_8))));
        game.smelting.put(Id.of("test", "sand"), new Smelting(Id.of("minecraft", "glass"), stack("glass", 1), 20));

        furnace = game.place(mod.block, BlockPosition.of(0, 0, 0));
        assertEquals(Optional.empty(), furnace.core.energyPort(Direction.NORTH), "正面はつながらない");
        assertEquals(3, items().insert(0, stack("deep_iron_ore", 3), false));
        tick(5);
        assertFalse(isActive(), "電気が無い");
        assertEquals("3 deep_iron_ore, -", slots());

        assertEquals(200, energy().insert(5000, false));
        tick(4);
        assertTrue(isActive());
        assertEquals(0, energy().amount(), "1 tick に 50 使う");
        tick(3);
        assertFalse(isActive());

        // 途中で保存して読み直しても、続きから進む
        furnace = furnace.reload();
        assertEquals(200, energy().insert(200, false));
        assertEquals(200, energy().insert(200, false));
        tick(5);
        assertEquals("3 deep_iron_ore, -", slots(), "完成までは、素材を減らさない");
        tick(1);
        assertEquals("2 deep_iron_ore, 2 iron", slots());
        assertEquals(100, energy().amount());

        // 完成品が詰まったら、電気を使わずに止まる
        for (int i = 0; i < 50; i++) {
            energy().insert(200, false);
        }
        // 完成品の枠には、口からは入れられない
        ((BlockEntityInstance) furnace.core).inventory(ElectricFurnaceMod.SLOTS).set(1, stack("iron", 63));
        long before = energy().amount();
        tick(20);
        assertEquals(before, energy().amount());
        assertFalse(isActive());
        assertEquals("2 deep_iron_ore, 63 iron", slots());
        assertEquals(63, items().extract(1, 64, false));
        tick(20);
        assertEquals("-, 4 iron", slots());
        assertEquals(before - 20 * 50, energy().amount());

        // バニラのかまどのレシピ
        items().extract(1, 64, false);
        items().insert(0, stack("sand", 1), false);
        tick(19);
        assertEquals("1 sand, -", slots());
        tick(1);
        assertEquals("-, 1 glass", slots());
        assertEquals(before - 20 * 50 - 20 * 20, energy().amount());
        tick(1);
        assertFalse(isActive());
        assertEquals(List.of(), game.warnings);
        assertEquals(List.of(stack("glass", 1).toString()), furnace.core.removed().stream().map(Object::toString).toList());
    }
}
