package dev.crossforge.runtime;

import dev.crossforge.api.CapabilityStatus;
import dev.crossforge.api.Handle;
import dev.crossforge.api.Id;
import dev.crossforge.api.ModContext;
import dev.crossforge.api.Side;
import dev.crossforge.api.Target;
import dev.crossforge.api.item.DataKey;
import dev.crossforge.api.item.DataType;
import dev.crossforge.api.registry.BlockDef;
import dev.crossforge.api.registry.BlockMaterial;
import dev.crossforge.api.registry.CrossBlock;
import dev.crossforge.api.registry.CrossItem;
import dev.crossforge.api.registry.ItemDef;
import dev.crossforge.api.registry.Registrar;
import dev.crossforge.api.world.CrossSound;
import dev.crossforge.spi.CrossForgeBackend;
import dev.crossforge.spi.RegistryBackend;
import dev.crossforge.spi.StackBackend;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CrossForgeRuntimeTest {
    private final FakeBackend backend = new FakeBackend(CrossForgeBackend.SPI_LEVEL);
    private final CrossForgeRuntime runtime = new CrossForgeRuntime(backend);

    @Test
    void registersUnderTheModNamespace() {
        runtime.initialize("examplemod", "1.0", ctx -> {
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

    @Test
    void rejectsDuplicateAndLateRegistration() {
        AtomicReference<ModContext> leaked = new AtomicReference<>();
        runtime.initialize("examplemod", "1.0", ctx -> {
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
        runtime.initialize("examplemod", "1.0", ctx -> {
            Registrar r = ctx.module(Registrar.class);
            r.block("bell", BlockDef.create(BlockMaterial.METAL));
            assertEquals("CF2102", assertThrows(CrossForgeException.class, () -> r.item("bell", ItemDef.create())).code());
            r.item("hammer", ItemDef.create());
            assertEquals("CF2102", assertThrows(CrossForgeException.class,
                    () -> r.block("hammer", BlockDef.create(BlockMaterial.METAL))).code());
        });
        assertEquals(Arrays.asList("block examplemod:bell", "item examplemod:hammer"), backend.calls);
    }

    @Test
    void checksVersions() {
        assertEquals("CF2001", assertThrows(CrossForgeException.class,
                () -> new CrossForgeRuntime(new FakeBackend(CrossForgeBackend.SPI_LEVEL + 1))).code());
        assertEquals("CF2002", assertThrows(CrossForgeException.class,
                () -> runtime.initialize("examplemod", "2.0", ctx -> { })).code());
        assertTrue(CrossForgeRuntime.isCompatible("1.0", "1.2"));
        assertFalse(CrossForgeRuntime.isCompatible("1.10", "1.2"));
    }

    @Test
    void handleBindsOnce() {
        DeferredHandle<String> handle = new DeferredHandle<>(Id.of("examplemod", "x"));
        assertThrows(IllegalStateException.class, handle::get);
        handle.bind("value");
        assertEquals("value", handle.get());
        assertThrows(IllegalStateException.class, () -> handle.bind("again"));
    }

    private static final class FakeBackend implements CrossForgeBackend, RegistryBackend {
        final List<String> calls = new ArrayList<>();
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
            return Side.DEDICATED_SERVER;
        }

        @Override
        public RegistryBackend registry() {
            return this;
        }

        @Override
        public StackBackend stacks() {
            throw new UnsupportedOperationException();
        }

        @Override
        public <S> Optional<S> service(String modId, Class<S> type) {
            return Optional.empty();
        }

        @Override
        public Handle<CrossItem> registerItem(Id id, ItemDef def) {
            calls.add("item " + id);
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
