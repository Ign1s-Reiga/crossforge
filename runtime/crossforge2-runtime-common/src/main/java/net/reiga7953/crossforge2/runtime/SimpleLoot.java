package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.loot.ChestLootContext;
import net.reiga7953.crossforge2.api.loot.ChestLootHandler;
import net.reiga7953.crossforge2.api.loot.Loot;
import net.reiga7953.crossforge2.spi.LootBackend;
import net.reiga7953.crossforge2.spi.LootCore;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/** チェストの戦利品に足す処理。すべての MOD の分を 1 つにまとめる。登録は起動中に終わる。 */
final class SimpleLoot implements Loot, LootCore {
    private final CrossForgeRuntime runtime;
    private final LootBackend backend;
    private final List<ChestLootHandler> handlers = new ArrayList<>();

    SimpleLoot(CrossForgeRuntime runtime, LootBackend backend) {
        this.runtime = runtime;
        this.backend = backend;
    }

    @Override
    public void onChestLoot(ChestLootHandler handler) {
        Objects.requireNonNull(handler, "handler");
        synchronized (runtime) {
            runtime.checkOpen("チェストの戦利品の処理");
            handlers.add(handler);
        }
    }

    boolean isUsed() {
        return !handlers.isEmpty();
    }

    /** 登録が締め切られたあとに 1 回だけ呼ぶ。 */
    void listen() {
        if (isUsed()) {
            backend.listen(this);
        }
    }

    @Override
    public List<CrossItemStack> chest(Id table, long seed) {
        List<CrossItemStack> added = new ArrayList<>();
        if (!table.path().startsWith("chests/")) {
            return added;
        }
        Random random = new Random(seed);
        for (ChestLootHandler handler : handlers) {
            try (EventScope scope = runtime.newScope()) {
                Context context = new Context(table, random);
                handler.fill(context);
                if (context.added != null && !context.added.isEmpty()) {
                    added.add(context.added);
                }
            }
        }
        return added;
    }

    private final class Context implements ChestLootContext {
        private final Id table;
        private final Random random;
        private CrossItemStack added;

        Context(Id table, Random random) {
            this.table = table;
            this.random = random;
        }

        @Override
        public Id table() {
            return table;
        }

        @Override
        public Random random() {
            return random;
        }

        @Override
        public void add(CrossItemStack stack) {
            if (added != null) {
                throw new IllegalStateException("チェストに足せるのは、処理 1 回につき 1 つまでです: " + stack);
            }
            CrossItemStack raw = (CrossItemStack) EventScope.unwrap(stack);
            added = runtime.backend().stacks().copy(raw, raw.count());
        }
    }
}
