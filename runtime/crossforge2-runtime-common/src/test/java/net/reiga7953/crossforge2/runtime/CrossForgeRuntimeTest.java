package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.CapabilityStatus;
import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.ModContext;
import net.reiga7953.crossforge2.api.ModInitializer;
import net.reiga7953.crossforge2.api.Side;
import net.reiga7953.crossforge2.api.Target;
import net.reiga7953.crossforge2.api.event.Hand;
import net.reiga7953.crossforge2.api.event.ItemUseHandler;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.modern.Attachments;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.CrossBlock;
import net.reiga7953.crossforge2.api.registry.CrossItem;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.BlockProperty;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossSound;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.api.world.SoundCategory;
import net.reiga7953.crossforge2.spi.ChunkWriter;
import net.reiga7953.crossforge2.spi.CrossForgeBackend;
import net.reiga7953.crossforge2.spi.NetworkBackend;
import net.reiga7953.crossforge2.spi.RegistryBackend;
import net.reiga7953.crossforge2.spi.StackBackend;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CrossForgeRuntimeTest {
    private final FakeBackend backend = new FakeBackend(CrossForgeBackend.SPI_LEVEL);
    private final CrossForgeRuntime runtime = new CrossForgeRuntime(backend, false);

    @Test
    void registersUnderTheModNamespace() {
        runtime.initialize("examplemod", "2.0", ctx -> {
            Registrar r = ctx.module(Registrar.class);
            DataKey<Integer> uses = r.dataKey("uses", DataType.INT, 0);
            r.item("copper_hammer", ItemDef.create());
            assertSame(uses, runtime.dataKey(Id.of("examplemod", "uses")));
            assertEquals(Side.DEDICATED_SERVER, ctx.physicalSide());
            assertEquals(CapabilityStatus.NATIVE, ctx.capabilities().status("itemdata.default-on-item"));
            assertFalse(ctx.capabilities().isUsable("no.such"));
            assertFalse(ctx.capabilities().isUsable("api"));
        });
        assertEquals(Arrays.asList("data examplemod:uses", "item examplemod:copper_hammer"), backend.calls);
    }

    /** 結果の一覧は src/test/resources の META-INF/crossforge/stacktest にある。 */
    @Test
    void rejectsRecipesThatMakeMoreThanOneSlotHolds() {
        CrossForgeException e = assertThrows(CrossForgeException.class, () -> runtime.initialize("stacktest", "2.0", ctx -> {
            Registrar r = ctx.module(Registrar.class);
            r.item("hammer", ItemDef.create().durability(10));
            r.item("nugget", ItemDef.create());
        }));
        assertEquals("CF2104", e.code());
        assertTrue(e.getMessage().contains("recipes/hammers.json"), e.getMessage());
    }

    @Test
    void asksTheGameAboutVanillaResults() {
        // バニラのアイテムの上限は、ランタイムが checkRecipeResults を呼ぶまで調べない
        runtime.initialize("vanillatest", "2.0", ctx -> { });
        assertEquals("CF2104", assertThrows(CrossForgeException.class, runtime::checkRecipeResults).code());
        // シングルプレイで別のワールドを開いたときも、また止める
        assertEquals("CF2104", assertThrows(CrossForgeException.class, runtime::checkRecipeResults).code());
    }

    @Test
    void acceptsRecipesWithinTheStackLimit() {
        runtime.initialize("stacktest", "2.0", ctx -> {
            Registrar r = ctx.module(Registrar.class);
            r.item("hammer", ItemDef.create().maxStackSize(2));
            r.item("nugget", ItemDef.create());
        });
        runtime.checkRecipeResults();
        // 読めない行（broken、missing_count、not_a_number）は飛ばし、後ろに項目が増えた行は読む。MOD のアイテムは初期化の中で調べる
        assertEquals(Arrays.asList("stacktest:future stacktest:nugget 9/64", "stacktest:hammers stacktest:hammer 2/2",
                "stacktest:nuggets stacktest:nugget 9/64"), runtime.checkedRecipes());
    }

    @Test
    void rejectsDuplicateAndLateRegistration() {
        AtomicReference<ModContext> leaked = new AtomicReference<>();
        runtime.initialize("examplemod", "2.0", ctx -> {
            leaked.set(ctx);
            Registrar r = ctx.module(Registrar.class);
            r.sound("clang");
            r.item("clang", ItemDef.create());
            assertEquals("CF2102", assertThrows(CrossForgeException.class, () -> r.sound("clang")).code());
        });
        runtime.freeze();
        Registrar late = leaked.get().module(Registrar.class);
        assertEquals("CF2101", assertThrows(CrossForgeException.class, () -> late.sound("late")).code());
        assertEquals(2, backend.calls.size());
    }

    @Test
    void blockClaimsTheItemIdToo() {
        runtime.initialize("examplemod", "2.0", ctx -> {
            Registrar r = ctx.module(Registrar.class);
            r.block("bell", BlockDef.create(BlockMaterial.METAL));
            assertEquals("CF2102", assertThrows(CrossForgeException.class, () -> r.item("bell", ItemDef.create())).code());
            r.item("hammer", ItemDef.create());
            assertEquals("CF2102", assertThrows(CrossForgeException.class,
                    () -> r.block("hammer", BlockDef.create(BlockMaterial.METAL))).code());
        });
        assertEquals(Arrays.asList("block examplemod:bell", "item examplemod:hammer"), backend.calls);
    }

    /** どの時点の内容を使うかが backend によって違うと、使い回した定義の結果がターゲットで変わる。 */
    @Test
    void laterChangesDoNotAffectRegisteredDefinitions() {
        runtime.initialize("examplemod", "2.0", ctx -> {
            Registrar r = ctx.module(Registrar.class);
            ItemDef tool = ItemDef.create().durability(1);
            r.item("first", tool);
            r.item("second", tool.durability(2));
        });
        assertEquals(1, backend.items.get(0).durability());
        assertEquals(2, backend.items.get(1).durability());
    }

    @Test
    void rejectsNamesAndValuesThatOneTargetCannotHandle() {
        runtime.initialize("examplemod", "2.0", ctx -> {
            Registrar r = ctx.module(Registrar.class);
            for (String name : new String[] {null, "", "Upper", "a-b", "a.b", "a//b", "/a", "../a"}) {
                assertEquals("CF2103", assertThrows(CrossForgeException.class, () -> r.sound(name)).code(), name);
            }
            DataKey<String> text = r.dataKey("text", DataType.STRING, "");
            char[] longest = new char[32767];
            Arrays.fill(longest, 'a');
            SimpleDataKey.check(text, new String(longest));
            longest[0] = 'あ';
            assertThrows(IllegalArgumentException.class, () -> SimpleDataKey.check(text, new String(longest)));
        });
    }

    @Test
    void modulesTheBackendLacksAreRefused() {
        runtime.initialize("examplemod", "2.0", ctx -> {
            assertEquals("CF2004", assertThrows(CrossForgeException.class, () -> ctx.module(Attachments.class)).code());
        });
    }

    @Test
    void checksVersions() {
        assertEquals("CF2001", assertThrows(CrossForgeException.class,
                () -> new CrossForgeRuntime(new FakeBackend(CrossForgeBackend.SPI_LEVEL + 1), false)).code());
        assertEquals("CF2002", assertThrows(CrossForgeException.class,
                () -> runtime.initialize("examplemod", "3.0", ctx -> { })).code());
        // API 1 の MOD は、API 2 のランタイムでは動かない
        assertEquals("CF2002", assertThrows(CrossForgeException.class,
                () -> runtime.initialize("examplemod", "1.1", ctx -> { })).code());
        assertTrue(CrossForgeRuntime.isCompatible("1.0", "1.2"));
        assertFalse(CrossForgeRuntime.isCompatible("1.10", "1.2"));
    }

    @Test
    void reportsWrappersUsedAfterTheEvent() {
        AtomicReference<CrossWorld> kept = new AtomicReference<>();
        CrossWorld world = new FakeWorld();
        ItemUseHandler keep = use -> {
            kept.set(use.world());
            assertTrue(use.isClientWorld());
            return UseResult.PASS;
        };

        runtime.useItem(keep, null, null, Hand.MAIN_HAND, world);
        assertSame(world, kept.get(), "開発中でなければ、包まずに渡す");

        backend.development = true;
        new CrossForgeRuntime(backend, false).useItem(keep, null, null, Hand.MAIN_HAND, world);
        for (int i = 0; i < 3; i++) {
            assertTrue(kept.get().isClient(), "警告しても、呼び出しは通す");
        }
        assertEquals(1, backend.warnings.size(), backend.warnings.toString());
        assertTrue(backend.warnings.get(0).startsWith("[CF2203] CrossWorld"), backend.warnings.toString());
        assertTrue(backend.warnings.get(0).contains("CrossForgeRuntimeTest.java:"), backend.warnings.toString());

        new CrossForgeRuntime(backend, true).useItem(keep, null, null, Hand.MAIN_HAND, world);
        assertEquals("CF2203", assertThrows(CrossForgeException.class, () -> kept.get().isClient()).code());
    }

    /** backend は自分で作った窓口しか受け取れないので、MOD が引数に渡した窓口は元に戻す。例外もそのまま伝える。 */
    @Test
    void scopedWrappersAreTransparentToTheBackend() {
        CrossWorld world = new FakeWorld();
        new CrossForgeRuntime(backend, true).useItem(use -> {
            assertNotSame(world, use.world());
            assertEquals(use.world(), use.world());
            assertEquals(world.hashCode(), use.world().hashCode());
            assertThrows(UnsupportedOperationException.class, () -> use.world().playSound(null, null, null, 1, 1));
            return UseResult.PASS;
        }, null, null, Hand.MAIN_HAND, world);
    }

    /** アイテムを登録しないブロックは、アイテムのタグもドロップも持たない。同じ名前のアイテムは、別に登録できる。 */
    @Test
    void registersBlocksWithoutItems() {
        BlockDef hidden = BlockDef.create(BlockMaterial.STONE).withoutItem().tags("cf:ores/tin");
        runtime.initialize("examplemod", "2.0", ctx -> {
            ctx.module(Registrar.class).block("bundle", hidden);
            ctx.module(Registrar.class).item("bundle", ItemDef.create());
        });
        assertEquals("{}", runtime.itemTags().toString());
        BlockDataFiles files = runtime.dataFiles(Map.of(Id.of("examplemod", "bundle"), hidden), "loot_table", "tags/block", "tags/item");
        assertEquals(List.of(), files.list("examplemod", "loot_table"));
        assertEquals(List.of("tags/block/ores/tin.json"), files.list("c", "tags/block"));
        assertEquals(1, files.list("minecraft", "tags/block").size(), "速く掘れる道具は、アイテムが無くても要る");
    }

    @Test
    void resolvesTagsForTheTarget() {
        ItemDef tin = ItemDef.create().tags("cf:ingots/tin", "cf:ingots/tin").tags("cf:logs");
        runtime.initialize("examplemod", "2.0", ctx -> {
            Registrar r = ctx.module(Registrar.class);
            r.item("tin_ingot", tin);
            r.block("tin_ore", BlockDef.create(BlockMaterial.STONE).tags("cf:ores/tin"));
        });
        assertEquals("{c:ingots/tin=[examplemod:tin_ingot], c:ores/tin=[examplemod:tin_ore], minecraft:logs=[examplemod:tin_ingot]}",
                runtime.itemTags().toString());
        BlockDataFiles files = runtime.dataFiles(Map.of(), "loot_table", "tags/block", "tags/item");
        assertEquals(List.of("tags/block/ores/tin.json"), files.list("c", "tags/block"));
        assertEquals(List.of("tags/item/ingots/tin.json", "tags/item/ores/tin.json"), files.list("c", "tags/item"));
        assertEquals(List.of("cf:ingots/tin", "cf:logs"), backend.items.get(0).tags());
        for (String unknown : new String[] {"cf:ingot/tin", "cf:stick", "cf:ingots/a/b"}) {
            assertEquals("CF2107", assertThrows(CrossForgeException.class, () -> new CrossForgeRuntime(backend, false).initialize("examplemod", "2.0",
                    ctx -> ctx.module(Registrar.class).item("x", ItemDef.create().tags(unknown)))).code(), unknown);
        }
        for (String broken : new String[] {"c:ingots/tin", "ingots/tin", "cf:ingots/", "cf:ingots/*", null}) {
            assertThrows(IllegalArgumentException.class, () -> ItemDef.create().tags(broken));
        }
    }

    @Test
    void convertsOreDictionaryNames() {
        assertEquals("ingotTin", new GroupTable(Target.of("forge", "1.12.2")).resolve("cf:ingots/tin"));
        assertEquals("dustRedAlloy", new GroupTable(Target.of("forge", "1.12.2")).resolve("cf:dusts/red_alloy"));
        assertEquals("stickWood", new GroupTable(Target.of("forge", "1.12.2")).resolve("cf:rods/wooden"));
        // 表に「使えない」と書いてある
        assertEquals("CF2107", assertThrows(CrossForgeException.class,
                () -> new GroupTable(Target.FORGE_1_19_2).resolve("cf:storage_blocks/slime")).code());
    }

    @Test
    void checksTheLightOfEveryState() {
        BlockProperty<Integer> level = BlockProperty.integer("level", 0, 3);
        BlockProperty<Boolean> active = BlockProperty.bool("active");
        runtime.initialize("examplemod", "2.0", ctx -> ctx.module(Registrar.class).block("lamp",
                BlockDef.create(BlockMaterial.STONE).property(level).property(active).light(state -> state.get(active) ? state.get(level) * 5 : 0)));
        CrossForgeException e = assertThrows(CrossForgeException.class, () -> new CrossForgeRuntime(backend, false).initialize("examplemod", "2.0",
                ctx -> ctx.module(Registrar.class).block("lamp",
                        BlockDef.create(BlockMaterial.STONE).property(level).property(active).light(state -> state.get(active) ? state.get(level) * 6 : 0))));
        assertEquals("CF2106", e.code());
        assertTrue(e.getMessage().contains("18"), e.getMessage());
    }

    /** 一覧は src/test/resources の META-INF/crossforge/ にある。 */
    @Test
    void readsTheOresAndSmeltingOfTheMod() {
        ModInitializer mod = ctx -> ctx.module(Registrar.class).block("tin_ore", BlockDef.create(BlockMaterial.STONE));
        runtime.initialize("oretest", "2.0", mod);
        assertEquals("[SmeltingRecipe[recipe=oretest:tin_ingot, ingredients=[ore:oretin, minecraft:coal/1], result=oretest:tin_ingot, experience=0.7]]",
                runtime.smeltingRecipes().toString());
        backend.blocks.get(0).bind(new SimpleBlock(Id.of("oretest", "tin_ore"), SimpleBlockState.initial(Id.of("oretest", "tin_ore"), List.of())));
        List<CrossBlockState> placed = generateOres();
        assertTrue(placed.size() > 40 && placed.get(0).block().equals(Id.of("oretest", "tin_ore")), placed.toString());
        int blobs = placed.size();

        runtime.initialize("veintest", "2.0", mod);
        backend.blocks.get(1).bind(new SimpleBlock(Id.of("veintest", "tin_ore"), SimpleBlockState.initial(Id.of("veintest", "tin_ore"), List.of())));
        placed = generateOres();
        assertTrue(placed.size() > blobs + 40 && placed.get(placed.size() - 1).block().equals(Id.of("veintest", "tin_ore")), placed.toString());

        int ores = placed.size();
        runtime.initialize("patchtest", "2.0", ctx -> ctx.module(Registrar.class).block("tuft", BlockDef.create(BlockMaterial.PLANT)));
        backend.blocks.get(2).bind(new SimpleBlock(Id.of("patchtest", "tuft"), SimpleBlockState.initial(Id.of("patchtest", "tuft"), List.of())));
        assertEquals(8, generateOres().size() - ores, "草の上の草花");

        for (String broken : new String[] {"brokenores", "unknownore", "brokenvein", "unknownvein", "brokenpatch"}) {
            assertEquals("CF2108", assertThrows(CrossForgeException.class, () -> runtime.initialize(broken, "2.0", mod)).code(), broken);
        }
    }

    private List<CrossBlockState> generateOres() {
        List<CrossBlockState> placed = new ArrayList<>();
        runtime.generateOres(new ChunkWriter() {
            @Override
            public boolean isStone(int x, int y, int z) {
                return true;
            }

            @Override
            public boolean isOpenGrass(int x, int y, int z) {
                return y == 64;
            }

            @Override
            public void set(int x, int y, int z, CrossBlockState state) {
                placed.add(state);
            }
        }, 1, 0, 0);
        return placed;
    }

    @Test
    void handleBindsOnce() {
        DeferredHandle<String> handle = new DeferredHandle<>(Id.of("examplemod", "x"));
        assertThrows(IllegalStateException.class, handle::get);
        handle.bind("value");
        assertEquals("value", handle.get());
        assertThrows(IllegalStateException.class, () -> handle.bind("again"));
    }

    static final class FakeWorld extends UnusedWorld {
        @Override
        public boolean isClient() {
            return true;
        }

        @Override
        public void playSound(Position pos, Handle<CrossSound> sound, SoundCategory category, float volume, float pitch) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<CrossBlockState> blockState(BlockPosition pos) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean setBlockState(BlockPosition pos, CrossBlockState state) {
            throw new UnsupportedOperationException();
        }

        @Override
        public int redstonePower(BlockPosition pos) {
            throw new UnsupportedOperationException();
        }

        @Override
        public int redstonePower(BlockPosition pos, Direction side) {
            throw new UnsupportedOperationException();
        }
    }

    static final class FakeBackend implements CrossForgeBackend, RegistryBackend, NetworkBackend {
        final List<String> calls = new ArrayList<>();
        final List<String> warnings = new ArrayList<>();
        final List<ItemDef> items = new ArrayList<>();
        final List<DeferredHandle<CrossBlock>> blocks = new ArrayList<>();
        boolean development;
        Side side = Side.DEDICATED_SERVER;
        /** 送る側のメインスレッドから呼ばれたことにするか。 */
        boolean mainThread = true;
        /** 最後に送り出したバイト列。 */
        byte[] sent;
        private final int spiLevel;

        FakeBackend(int spiLevel) {
            this.spiLevel = spiLevel;
        }

        @Override
        public Target target() {
            return Target.NEOFORGE_26_2;
        }

        @Override
        public int spiLevel() {
            return spiLevel;
        }

        @Override
        public Side physicalSide() {
            return side;
        }

        @Override
        public boolean isDevelopment() {
            return development;
        }

        @Override
        public void warn(String message) {
            warnings.add(message);
        }

        @Override
        public RegistryBackend registry() {
            return this;
        }

        @Override
        public StackBackend stacks() {
            return new StackBackend() {
                @Override
                public net.reiga7953.crossforge2.api.item.CrossItemStack wrap(Object nativeStack) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public Object unwrap(net.reiga7953.crossforge2.api.item.CrossItemStack stack) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public int maxStackSize(Id item) {
                    return item.toString().equals("minecraft:ender_pearl") ? 16 : item.toString().equals("minecraft:stick") ? 64 : 0;
                }
            };
        }

        @Override
        public NetworkBackend network() {
            return this;
        }

        @Override
        public boolean sendToServer(byte[] data) {
            sent = data;
            return mainThread;
        }

        @Override
        public boolean sendToPlayer(CrossPlayer player, byte[] data) {
            sent = data;
            return mainThread && player instanceof MessageTableTest.FakePlayer;
        }

        @Override
        public boolean sendToAll(byte[] data) {
            sent = data;
            return mainThread;
        }

        @Override
        public Handle<CrossItem> registerItem(Id id, ItemDef def) {
            calls.add("item " + id);
            items.add(def);
            return new DeferredHandle<>(id);
        }

        @Override
        public Handle<CrossBlock> registerBlock(Id id, BlockDef def) {
            calls.add("block " + id);
            blocks.add(new DeferredHandle<>(id));
            return blocks.get(blocks.size() - 1);
        }

        @Override
        public Handle<CrossSound> registerSound(Id id) {
            calls.add("sound " + id);
            return new DeferredHandle<>(id);
        }

        @Override
        public <T> DataKey<T> registerDataKey(Id id, DataType<T> type, T defaultValue) {
            calls.add("data " + id);
            return new SimpleDataKey<>(id, type, defaultValue);
        }
    }
}
