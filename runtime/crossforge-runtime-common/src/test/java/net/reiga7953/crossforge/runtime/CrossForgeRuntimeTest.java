package net.reiga7953.crossforge.runtime;

import net.reiga7953.crossforge.api.CapabilityStatus;
import net.reiga7953.crossforge.api.Handle;
import net.reiga7953.crossforge.api.Id;
import net.reiga7953.crossforge.api.ModContext;
import net.reiga7953.crossforge.api.Side;
import net.reiga7953.crossforge.api.Target;
import net.reiga7953.crossforge.api.event.Hand;
import net.reiga7953.crossforge.api.event.ItemUseHandler;
import net.reiga7953.crossforge.api.event.UseResult;
import net.reiga7953.crossforge.api.item.DataKey;
import net.reiga7953.crossforge.api.item.DataType;
import net.reiga7953.crossforge.api.modern.Attachments;
import net.reiga7953.crossforge.api.registry.BlockDef;
import net.reiga7953.crossforge.api.registry.BlockMaterial;
import net.reiga7953.crossforge.api.registry.CrossBlock;
import net.reiga7953.crossforge.api.registry.CrossItem;
import net.reiga7953.crossforge.api.registry.ItemDef;
import net.reiga7953.crossforge.api.registry.Registrar;
import net.reiga7953.crossforge.api.world.CrossPlayer;
import net.reiga7953.crossforge.api.world.CrossSound;
import net.reiga7953.crossforge.api.world.CrossWorld;
import net.reiga7953.crossforge.api.world.Position;
import net.reiga7953.crossforge.api.world.SoundCategory;
import net.reiga7953.crossforge.spi.CrossForgeBackend;
import net.reiga7953.crossforge.spi.NetworkBackend;
import net.reiga7953.crossforge.spi.RegistryBackend;
import net.reiga7953.crossforge.spi.StackBackend;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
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
            assertEquals(CapabilityStatus.EMULATED, ctx.capabilities().status("itemdata.default-on-item"));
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
    void modulesOfOtherTargetsAreRefused() {
        runtime.initialize("examplemod", "2.0", ctx -> {
            assertFalse(ctx.capabilities().isUsable("modern.data-attachment"));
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

    @Test
    void handleBindsOnce() {
        DeferredHandle<String> handle = new DeferredHandle<>(Id.of("examplemod", "x"));
        assertThrows(IllegalStateException.class, handle::get);
        handle.bind("value");
        assertEquals("value", handle.get());
        assertThrows(IllegalStateException.class, () -> handle.bind("again"));
    }

    static final class FakeWorld implements CrossWorld {
        @Override
        public boolean isClient() {
            return true;
        }

        @Override
        public void playSound(Position pos, Handle<CrossSound> sound, SoundCategory category, float volume, float pitch) {
            throw new UnsupportedOperationException();
        }
    }

    static final class FakeBackend implements CrossForgeBackend, RegistryBackend, NetworkBackend {
        final List<String> calls = new ArrayList<>();
        final List<String> warnings = new ArrayList<>();
        final List<ItemDef> items = new ArrayList<>();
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
            return Target.FORGE_1_12_2;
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
                public net.reiga7953.crossforge.api.item.CrossItemStack wrap(Object nativeStack) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public Object unwrap(net.reiga7953.crossforge.api.item.CrossItemStack stack) {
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
            return new DeferredHandle<>(id);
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
