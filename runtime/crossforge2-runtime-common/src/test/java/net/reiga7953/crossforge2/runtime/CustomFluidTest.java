package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.blockentity.BlockEntities;
import net.reiga7953.crossforge2.api.blockentity.BlockEntityDef;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntityType;
import net.reiga7953.crossforge2.api.blockentity.SlotsDef;
import net.reiga7953.crossforge2.api.blockentity.TankDef;
import net.reiga7953.crossforge2.api.fluid.CrossFluid;
import net.reiga7953.crossforge2.api.fluid.FluidDef;
import net.reiga7953.crossforge2.api.fluid.Fluids;
import net.reiga7953.crossforge2.api.recipe.MachineIo;
import net.reiga7953.crossforge2.api.recipe.RecipeKind;
import net.reiga7953.crossforge2.api.recipe.RecipeKindDef;
import net.reiga7953.crossforge2.api.recipe.Recipes;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.CrossBlock;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.screen.ScreenDef;
import net.reiga7953.crossforge2.api.screen.Screens;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.runtime.FakeGame.FakeBlock;
import net.reiga7953.crossforge2.runtime.FakeGame.Save;
import net.reiga7953.crossforge2.runtime.FakeGame.Stack;
import net.reiga7953.crossforge2.spi.RecipeFile;
import net.reiga7953.crossforge2.spi.ScreenLayout;
import net.reiga7953.crossforge2.spi.ScreenPainter;
import net.reiga7953.crossforge2.spi.ScreenText;
import net.reiga7953.crossforge2.spi.ScreenView;
import net.reiga7953.crossforge2.spi.TankPort;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** MOD が登録した液体が、タンク、保存、画面、レシピで、水や溶岩と同じように使えること。 */
class CustomFluidTest {
    private static final BlockPosition POS = BlockPosition.of(0, 0, 0);
    private static final Id STEAM = Id.of("mymod", "gas/steam");
    private static final Id ACID = Id.of("mymod", "acid");
    private static final Id UNKNOWN = Id.of("othermod", "steam");
    private static final TankDef TANK = TankDef.create("tank", 4000);
    private static final SlotsDef SLOTS = SlotsDef.create("slots", 2).output(1);

    private final FakeGame game = new FakeGame();
    private final CrossForgeRuntime runtime = new CrossForgeRuntime(game, false);
    private Handle<CrossBlock> block;
    private Handle<CrossBlockEntityType> type;
    private Handle<RecipeKind> kind;
    private FakeBlock placed;

    private CrossBlockEntity place(String... fluids) {
        runtime.initialize("mymod", "2.0", ctx -> {
            for (String fluid : fluids) {
                FluidDef def = FluidDef.create().color(fluid.equals("acid") ? 0x00FF10 : 0xD8E0E8);
                Handle<CrossFluid> handle = ctx.module(Fluids.class).fluid(fluid, def);
                def.color(0);
                assertEquals(Id.of("mymod", fluid), handle.get().id());
            }
            kind = ctx.module(Recipes.class).kind("react", RecipeKindDef.create().fluids(1, 1));
            block = ctx.module(Registrar.class).block("tank", BlockDef.create(BlockMaterial.METAL));
            type = ctx.module(BlockEntities.class).attach(block, BlockEntityDef.create().items(SLOTS).tank(TANK));
            ctx.module(Screens.class).screen(type, ScreenDef.create(18, 62).tank(1, 1, TANK));
        });
        placed = game.place(block, POS);
        return type.get().at(game.world, POS).get();
    }

    @Test
    void movesLikeWater() {
        CrossBlockEntity be = place("gas/steam", "acid");
        assertEquals(Map.of(STEAM, 0xD8E0E8, ACID, 0x00FF10), game.registeredFluids);
        assertEquals(0, be.tank(TANK).fill(UNKNOWN, 5));
        assertEquals(700, be.tank(TANK).fill(STEAM, 700));
        assertEquals(0, be.tank(TANK).fill(ACID, 5), "種類は混ざらない");
        TankPort port = placed.core.fluidPort(Direction.UP).get();
        assertTrue(port.accepts(0, STEAM) && !port.accepts(0, UNKNOWN));
        assertEquals(1300, port.insert(TankPort.ANY, STEAM, 1300, false));
        assertEquals(Optional.of(STEAM), be.tank(TANK).fluid());

        be.items(SLOTS).set(0, new Stack(Id.of("minecraft", "bucket"), 1, ""));
        assertFalse(be.tank(TANK).fillContainer(SLOTS, 0, SLOTS, 1), "バケツは無い");
        assertEquals(2000, be.tank(TANK).amount());

        Save save = new Save();
        placed.core.save(save.writer());
        placed.core.load(new Save());
        assertEquals(0, be.tank(TANK).amount());
        placed.core.load(save);
        assertEquals(2000, be.tank(TANK).amount());
        assertEquals(Optional.of(STEAM), be.tank(TANK).fluid());
        assertEquals(List.of(), game.warnings);
    }

    private long shown() {
        return ((BlockEntityInstance) placed.core).read(((SimpleScreen) game.screens.get(block.id())).values)[0];
    }

    /** サーバーとクライアントで、登録の順番も数も違うことがある。 */
    @Test
    void sendsTheSameNumberWhateverIsRegistered() {
        CrossBlockEntity be = place("gas/steam", "acid");
        be.tank(TANK).fill(ACID, 1);
        CustomFluidTest other = new CustomFluidTest();
        other.place("acid").tank(TANK).fill(ACID, 1);
        assertEquals(shown(), other.shown());
        be.tank(TANK).drain(1);
        be.tank(TANK).fill(STEAM, 1);
        long steam = shown();
        assertTrue(steam != other.shown());

        assertEquals("[d8e0e8]", colors(steam));
        assertEquals(Optional.of(new ScreenText("crossforge2.tank.fluid", List.of("fluid.mymod.gas.steam", "2,000", "4,000"), true)), tooltip(steam));
        assertEquals("[]", other.colors(steam), "知らない液体は、空に見せる");
        assertEquals(Optional.of(new ScreenText("crossforge2.tank.empty", List.of("2,000", "4,000"))), other.tooltip(steam));
    }

    private Optional<ScreenText> tooltip(long number) {
        return layout().tooltip(new ScreenView(new long[] {number, 2000}, 1, 1));
    }

    private ScreenLayout layout() {
        return game.screens.get(block.id());
    }

    /** 幅 16 で高さ 30 の四角（タンクの半分）の色。背景は除く。 */
    private String colors(long number) {
        List<String> colors = new ArrayList<>();
        layout().paint(new ScreenPainter() {
            @Override
            public void fill(int x, int y, int width, int height, int argb) {
                if (width == 16 && height == 30 && argb != 0xFF373737) {
                    colors.add(Integer.toHexString(argb & 0xFFFFFF));
                }
            }

            @Override
            public void text(ScreenText text, int x, int y, int argb, boolean centered) {
            }
        }, new ScreenView(new long[] {number, 2000}, 1, 1));
        return colors.toString();
    }

    private static RecipeFile recipe(String input) {
        return new RecipeFile(Id.of("mymod", "acid"), true, ("{\"type\": \"mymod:react\", \"duration\": 5, \"fluid_ingredients\": [{\"fluid\": \"" + input
                + "\", \"amount\": 100}], \"results\": [{\"item\": \"test:stone\"}]}").getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void worksInRecipes() {
        CrossBlockEntity be = place("gas/steam");
        be.tank(TANK).fill(STEAM, 150);
        runtime.reloadRecipes(List.of(recipe("mymod:gas/steam")));
        assertTrue(kind.get().find(be, MachineIo.of(SLOTS).tanks(TANK)).get().finish());
        assertEquals(50, be.tank(TANK).amount());
        CrossForgeException e = assertThrows(CrossForgeException.class, () -> runtime.reloadRecipes(List.of(recipe("mymod:acid"))));
        assertEquals("CF2401", e.code());
        assertTrue(e.getMessage().contains("minecraft:lava、minecraft:water、mymod:gas/steam"), e.getMessage());
    }

    @Test
    void rejectsBadDefinitions() {
        assertThrows(IllegalArgumentException.class, () -> FluidDef.create().color(-1));
        assertThrows(IllegalArgumentException.class, () -> FluidDef.create().color(0x1000000));
        assertEquals(0xFFFFFF, FluidDef.create().color(0xFFFFFF).color());
        assertEquals("CF2102", assertThrows(CrossForgeException.class, () -> place("acid", "acid")).code());
    }
}
