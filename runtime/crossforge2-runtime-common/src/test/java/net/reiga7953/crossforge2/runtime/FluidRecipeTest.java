package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.blockentity.BlockEntities;
import net.reiga7953.crossforge2.api.blockentity.BlockEntityDef;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntityType;
import net.reiga7953.crossforge2.api.blockentity.SlotsDef;
import net.reiga7953.crossforge2.api.blockentity.TankDef;
import net.reiga7953.crossforge2.api.recipe.MachineIo;
import net.reiga7953.crossforge2.api.recipe.MachineRecipe;
import net.reiga7953.crossforge2.api.recipe.RecipeKind;
import net.reiga7953.crossforge2.api.recipe.RecipeKindDef;
import net.reiga7953.crossforge2.api.recipe.Recipes;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.CrossBlock;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.runtime.FakeGame.FakeBlock;
import net.reiga7953.crossforge2.spi.RecipeFile;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static net.reiga7953.crossforge2.runtime.FakeGame.stack;
import static net.reiga7953.crossforge2.runtime.FluidTank.LAVA;
import static net.reiga7953.crossforge2.runtime.FluidTank.WATER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 機械のレシピの液体。集水機、成岩機、溶解炉の形が書けることと、アイテムと液体がまとめて変わること。 */
class FluidRecipeTest {
    /** 枠 0 が素材、枠 1 が完成品。 */
    private static final SlotsDef SLOTS = SlotsDef.create("slots", 2).output(1);
    private static final TankDef COLD = TankDef.create("cold", 4000);
    private static final TankDef HOT = TankDef.create("hot", 4000);
    private static final TankDef OUT = TankDef.create("out", 2000).output();
    private static final MachineIo IO = MachineIo.of(SLOTS).tanks(COLD, HOT, OUT);

    private final FakeGame game = new FakeGame();
    private final CrossForgeRuntime runtime = new CrossForgeRuntime(game, false);
    private Handle<CrossBlock> block;
    private Handle<CrossBlockEntityType> type;
    private Handle<RecipeKind> kind;
    private Handle<RecipeKind> collector;
    private final FakeBlock placed = place();
    private final CrossBlockEntity be = type.get().at(game.world, placed.position).get();

    private FakeBlock place() {
        runtime.initialize("mymod", "2.0", ctx -> {
            Recipes recipes = ctx.module(Recipes.class);
            kind = recipes.kind("rock", RecipeKindDef.create().fluids(2, 2));
            collector = recipes.kind("collector", RecipeKindDef.create().items(0, 0).fluids(0, 1).integer("energy", 0, 9, 1));
            block = ctx.module(Registrar.class).block("rock", BlockDef.create(BlockMaterial.METAL));
            type = ctx.module(BlockEntities.class).attach(block, BlockEntityDef.create().items(SLOTS).tank(COLD).tank(HOT).tank(OUT));
        });
        return game.place(block, BlockPosition.of(0, 0, 0));
    }

    /** body には、type と duration のほかを書く。水と溶岩は W と L。 */
    private static RecipeFile recipe(String name, String type, String body) {
        return new RecipeFile(Id.of("mymod", name), true, ("{'type': 'mymod:" + type + "', 'duration': 5" + (body.isEmpty() ? "" : ", ") + body + "}")
                .replace("W", "'fluid': 'minecraft:water', 'amount'").replace("L", "'fluid': 'minecraft:lava', 'amount'").replace("'in'", "'fluid_ingredients'")
                .replace("'out'", "'fluid_results'").replace('\'', '"').getBytes(StandardCharsets.UTF_8));
    }

    private Optional<MachineRecipe> find() {
        return kind.get().find(be, IO);
    }

    private String found() {
        return find().map(recipe -> recipe.id().path()).orElse("-");
    }

    private String contents() {
        return be.items(SLOTS).get(0) + ", " + be.items(SLOTS).get(1) + ", " + be.tank(COLD).amount() + ", " + be.tank(HOT).amount() + ", "
                + be.tank(OUT).fluid().map(Id::path).orElse("-") + " " + be.tank(OUT).amount();
    }

    private static final String STONE = "'results': [{'item': 'test:stone'}]";

    @Test
    void makesStoneWithoutUsingTheFluids() {
        runtime.reloadRecipes(List.of(recipe("cobblestone", "rock", "'in': [{W: 1000, 'consume': false}, {L: 1000, 'consume': false}], " + STONE)));
        be.tank(COLD).fill(WATER, 1000);
        assertEquals("-", found());
        be.tank(HOT).fill(LAVA, 999);
        assertEquals("-", found(), "足りない");
        be.tank(HOT).fill(LAVA, 1);
        assertEquals("cobblestone", found(), "液体だけが変わっても、探し直す");
        for (int i = 0; i < 64; i++) {
            assertTrue(find().get().finish());
        }
        assertEquals("-, 64 stone, 1000, 1000, - 0", contents());
        assertFalse(find().get().fits() || find().get().finish());
        assertEquals("CF2204", assertThrows(CrossForgeException.class, () -> kind.get().find(be, MachineIo.of(SLOTS).tanks(TankDef.create("cold", 1)))).code());
        assertEquals(Optional.empty(), kind.get().find(be, MachineIo.of(SLOTS)), "渡していないタンクは使わない");
    }

    @Test
    void usesFluidsAndItemsTogether() {
        runtime.reloadRecipes(List.of(recipe("melt", "rock", "'ingredients': [{'item': 'test:stone'}], 'in': [{W: 300}], 'out': [{L: 700}]")));
        be.items(SLOTS).set(0, stack("stone", 5));
        be.tank(HOT).fill(WATER, 1000);
        MachineRecipe recipe = find().get();
        assertTrue(recipe.finish() && recipe.finish());
        assertEquals("3 stone, -, 0, 400, lava 1400", contents(), "2 つ目のタンクからでも取る");
        int changes = placed.changes;
        assertFalse(recipe.fits());
        assertFalse(recipe.finish());
        assertEquals("3 stone, -, 0, 400, lava 1400", contents(), "入りきらなければ、何も変わらない");
        be.tank(OUT).drain(1400);
        be.tank(OUT).fill(WATER, 1);
        assertFalse(recipe.finish(), "違う液体が入っている");
        be.tank(OUT).drain(1);
        be.tank(HOT).drain(101);
        assertFalse(recipe.finish(), "見つけたあとに減った");
        assertEquals("3 stone, -, 0, 299, - 0", contents());
        assertEquals(changes + 4, placed.changes);
        assertEquals("-", found(), "液体の素材は、完成品のタンクから取らない");
    }

    @Test
    void collectsWaterFromNothing() {
        runtime.reloadRecipes(List.of(recipe("water", "collector", "'out': [{W: 900}], 'energy': 3")));
        MachineIo io = MachineIo.of().tanks(OUT);
        MachineRecipe recipe = collector.get().find(be, io).get();
        assertEquals(3, recipe.integer("energy"));
        assertTrue(recipe.finish() && recipe.finish() && !recipe.finish());
        assertEquals("-, -, 0, 0, water 1800", contents());
        assertFalse(collector.get().find(be, MachineIo.of(SLOTS)).get().fits(), "完成品のタンクが無い");
    }

    @Test
    void choosesByTheNumberOfIngredients() {
        RecipeFile[] files = {recipe("a_water", "rock", "'in': [{W: 1}], " + STONE), recipe("b_item", "rock", "'ingredients': [{'item': 'test:iron'}], " + STONE),
                recipe("c_both", "rock", "'ingredients': [{'item': 'test:iron'}], 'in': [{W: 5}], " + STONE), recipe("d_fluids", "rock", "'in': [{W: 5}, {L: 5}], " + STONE)};
        runtime.reloadRecipes(List.of(files[3], files[1], files[0], files[2]));
        be.tank(COLD).fill(WATER, 1);
        assertEquals("a_water", found());
        be.items(SLOTS).set(0, stack("iron", 1));
        assertEquals("a_water", found(), "数が同じなら、ID の順");
        be.tank(COLD).fill(WATER, 4);
        assertEquals("c_both", found(), "液体も、素材の種類に数える");
        be.tank(HOT).fill(LAVA, 5);
        assertEquals("c_both", found());
        be.items(SLOTS).set(0, stack("none", 0));
        assertEquals("d_fluids", found());
    }

    @Test
    void rejectsBrokenFluids() {
        String[][] cases = {{"'in': [{W: 0}], " + STONE, "amount"}, {"'in': [{W: 1.5}], " + STONE, "amount"}, {"'in': [{W: 2147483648}], " + STONE, "amount"},
                {"'in': [{'fluid': 'minecraft:water'}], " + STONE, "amount"}, {"'in': [{'fluid': 'othermod:steam', 'amount': 1}], " + STONE, "othermod:steam"},
                {"'in': [{'amount': 1}], " + STONE, "fluid"}, {"'in': [{W: 1, 'consume': 0}], " + STONE, "consume"}, {"'in': [{W: 1, 'chance': 1}], " + STONE, "chance"},
                {"'in': [{W: 1}, {W: 2}], " + STONE, "同じ液体"}, {"'in': [{W: 1}, {L: 1}, {W: 1}], " + STONE, "2 個まで"}, {"'in': {}, " + STONE, "2 個まで"},
                {"'in': [], " + STONE, "素材を 1 つ以上"}, {STONE, "素材を 1 つ以上"}, {"'in': [{W: 1}]", "完成品を 1 つ以上"},
                {"'in': [{W: 1}], 'out': [{L: 1, 'consume': true}]", "consume"}, {"'in': [5], " + STONE, "fluid_ingredients の中"}};
        for (String[] broken : cases) {
            CrossForgeException error = assertThrows(CrossForgeException.class, () -> runtime.reloadRecipes(List.of(recipe("broken", "rock", broken[0]))), broken[0]);
            assertTrue(error.code().equals("CF2401") && error.getMessage().contains(broken[1]), broken[0] + " -> " + error.getMessage());
        }
        assertThrows(CrossForgeException.class, () -> runtime.reloadRecipes(List.of(recipe("broken", "collector", "'in': [{W: 1}], 'out': [{W: 1}]"))));
        assertThrows(IllegalArgumentException.class, () -> RecipeKindDef.create().fluids(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> RecipeKindDef.create().items(1, -1));
        assertThrows(IllegalArgumentException.class, () -> MachineIo.of().tanks(COLD, COLD));
        assertEquals("2 1", RecipeKindDef.create().fluids(2, 1).copy().maxFluidInputs() + " " + RecipeKindDef.create().fluids(2, 1).copy().maxFluidOutputs());
    }
}
