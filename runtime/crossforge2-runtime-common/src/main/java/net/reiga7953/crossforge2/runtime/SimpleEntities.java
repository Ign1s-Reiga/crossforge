package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.entity.CrossEffect;
import net.reiga7953.crossforge2.api.entity.CrossLiving;
import net.reiga7953.crossforge2.api.entity.DroppedItem;
import net.reiga7953.crossforge2.api.entity.Entities;
import net.reiga7953.crossforge2.api.entity.LivingKind;
import net.reiga7953.crossforge2.api.entity.LivingUseHandler;
import net.reiga7953.crossforge2.api.entity.PlayerHandler;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.registry.CrossItem;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.spi.EntityBackend;
import net.reiga7953.crossforge2.spi.EntityBackend.DroppedItemHost;
import net.reiga7953.crossforge2.spi.EntityBackend.LivingHost;
import net.reiga7953.crossforge2.spi.StackBackend;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;
import java.util.UUID;
import java.util.function.Function;

/** 生き物と、落ちているアイテム。ゲームが返す順はターゲットで違いうるので、範囲の判定と並べ替えはここで行う。 */
final class SimpleEntities implements Entities {
    private static final int MAX_RADIUS = 32;
    /** 1 回のダメージと回復の上限。 */
    private static final float MAX_AMOUNT = 1_000;

    private final EntityBackend backend;
    private final StackBackend stacks;
    private final CrossForgeRuntime runtime;
    private final Properties effects;

    SimpleEntities(CrossForgeRuntime runtime, EntityBackend backend) {
        this.runtime = runtime;
        this.backend = backend;
        this.stacks = runtime.backend().stacks();
        this.effects = BlockTable.read("effects", runtime.backend().target());
    }

    @Override
    public List<CrossLiving> living(CrossWorld world, BlockPosition center, int radius) {
        checkRadius(radius);
        if (world.isClient()) {
            return List.of();
        }
        EventScope scope = scope(world);
        return nearest(backend.living((CrossWorld) EventScope.unwrap(world), center, radius), center, radius, LivingHost::position, LivingHost::uuid)
                .stream().map(host -> runtime.living(scope, host)).toList();
    }

    @Override
    public List<DroppedItem> droppedItems(CrossWorld world, BlockPosition center, int radius) {
        checkRadius(radius);
        if (world.isClient()) {
            return List.of();
        }
        EventScope scope = scope(world);
        return nearest(backend.droppedItems((CrossWorld) EventScope.unwrap(world), center, radius), center, radius, DroppedItemHost::position,
                DroppedItemHost::uuid).stream().map(host -> scope.bind(DroppedItem.class, new Dropped(stacks, host, scope))).toList();
    }

    @Override
    public CrossLiving living(CrossPlayer player) {
        return runtime.living(scope(player), backend.living((CrossPlayer) EventScope.unwrap(player)));
    }

    @Override
    public Handle<CrossEffect> vanillaEffect(String cfId) {
        String id = effects.getProperty(String.valueOf(cfId), "");
        if (id.isEmpty()) {
            throw new CrossForgeException("CF2107", "vanillaEffect('" + cfId + "') は " + runtime.backend().target() + " で使えません",
                    "対応表 effects.toml にある効果を、cf: から始めて書きます。例: cf:speed");
        }
        Effect effect = new Effect(Id.parse(id));
        DeferredHandle<CrossEffect> handle = new DeferredHandle<>(effect.id());
        handle.bind(effect);
        return handle;
    }

    @Override
    public void onPlayerInterval(int ticks, PlayerHandler handler) {
        Objects.requireNonNull(handler, "handler");
        if (ticks < 20 || ticks > 1_200) {
            throw new IllegalArgumentException("プレイヤーの処理の間隔は 20 から 1200 です: " + ticks);
        }
        runtime.addPlayerInterval(ticks, handler);
    }

    @Override
    public void onItemUse(Handle<CrossItem> item, LivingUseHandler handler) {
        Objects.requireNonNull(handler, "handler");
        runtime.addLivingUse(item.id(), handler);
    }

    private record Effect(Id id) implements CrossEffect {
    }

    /** 渡された窓口と同じ範囲でだけ有効にする。 */
    private EventScope scope(Object wrapper) {
        return CrossForgeRuntime.scopeOf(wrapper);
    }

    private static void checkRadius(int radius) {
        if (radius < 1 || radius > MAX_RADIUS) {
            throw new IllegalArgumentException("生き物を探す範囲は 1 から " + MAX_RADIUS + " です: " + radius);
        }
    }

    private static <T> List<T> nearest(List<T> found, BlockPosition center, int radius, Function<T, Position> position, Function<T, UUID> uuid) {
        Position middle = center.center();
        return found.stream()
                .filter(host -> {
                    Position at = position.apply(host);
                    return Math.abs(at.x() - middle.x()) <= radius && Math.abs(at.y() - middle.y()) <= radius && Math.abs(at.z() - middle.z()) <= radius;
                })
                .sorted(Comparator.comparingDouble((T host) -> distance(position.apply(host), middle)).thenComparing(uuid))
                .toList();
    }

    /** 距離の 2 乗。 */
    private static double distance(Position a, Position b) {
        double x = a.x() - b.x();
        double y = a.y() - b.y();
        double z = a.z() - b.z();
        return x * x + y * y + z * z;
    }

    static final class Living implements CrossLiving {
        final LivingHost host;
        private final Id typeId;
        private final CrossForgeRuntime runtime;
        private final EventScope scope;

        /** @param typeId {@code cf:} に直した種類の ID */
        Living(LivingHost host, Id typeId, CrossForgeRuntime runtime, EventScope scope) {
            this.host = host;
            this.typeId = typeId;
            this.runtime = runtime;
            this.scope = scope;
        }

        @Override
        public UUID uuid() {
            return host.uuid();
        }

        @Override
        public Id typeId() {
            return typeId;
        }

        @Override
        public LivingKind kind() {
            return host.kind();
        }

        @Override
        public Position position() {
            return host.position();
        }

        @Override
        public float health() {
            return host.health();
        }

        @Override
        public float maxHealth() {
            return host.maxHealth();
        }

        /** ゲームが返す値は版で意味が違うので、前後の差で決める。不死のトーテムが働くと、前より増えることがある。 */
        @Override
        public float damage(float amount) {
            checkAmount(amount);
            float before = host.health();
            if (before <= 0) {
                return 0;
            }
            host.damage(amount);
            return Math.max(0, before - host.health());
        }

        @Override
        public void heal(float amount) {
            checkAmount(amount);
            if (host.health() > 0) {
                host.heal(amount);
            }
        }

        @Override
        public void addEffect(CrossEffect effect, int ticks, int level) {
            if (!(effect instanceof Effect)) {
                throw new IllegalArgumentException("Entities.vanillaEffect の結果を渡します: " + effect);
            }
            if (ticks < 1 || ticks > 72_000 || level < 1 || level > 10) {
                throw new IllegalArgumentException("効果の長さは 1 から 72000、強さは 1 から 10 です: " + ticks + ", " + level);
            }
            if (host.health() > 0) {
                host.addEffect(effect.id(), ticks, level - 1);
            }
        }

        @Override
        public Optional<CrossLiving> attacker() {
            return host.attacker().filter(found -> found.health() > 0).map(found -> runtime.living(scope, found));
        }

        @Override
        public void ignite(int seconds) {
            if (seconds < 1 || seconds > 60) {
                throw new IllegalArgumentException("燃やす秒数は 1 から 60 です: " + seconds);
            }
            if (host.health() > 0) {
                host.ignite(seconds);
            }
        }

        static void checkAmount(float amount) {
            if (!(amount > 0 && amount <= MAX_AMOUNT)) {
                throw new IllegalArgumentException("ダメージと回復は 0 より大きく " + MAX_AMOUNT + " 以下です: " + amount);
            }
        }
    }

    private static final class Dropped extends SimpleItemPort implements DroppedItem {
        private final DroppedItemHost host;
        private final DroppedItemPort port;
        private final EventScope scope;

        Dropped(StackBackend stacks, DroppedItemHost host, EventScope scope) {
            this(stacks, host, new DroppedItemPort(stacks, host), scope);
        }

        private Dropped(StackBackend stacks, DroppedItemHost host, DroppedItemPort port, EventScope scope) {
            super(stacks, host::drop, port);
            this.host = host;
            this.port = port;
            this.scope = scope;
        }

        @Override
        public Position position() {
            return host.position();
        }

        @Override
        public CrossItemStack stack() {
            return scope.bind(CrossItemStack.class, port.get(0));
        }
    }
}
