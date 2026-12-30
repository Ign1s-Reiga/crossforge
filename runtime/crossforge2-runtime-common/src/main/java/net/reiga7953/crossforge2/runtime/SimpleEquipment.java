package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.entity.CrossLiving;
import net.reiga7953.crossforge2.api.equipment.BonusKind;
import net.reiga7953.crossforge2.api.equipment.BreakingHandler;
import net.reiga7953.crossforge2.api.equipment.Equipment;
import net.reiga7953.crossforge2.api.equipment.EquipmentBonus;
import net.reiga7953.crossforge2.api.equipment.EquipmentKind;
import net.reiga7953.crossforge2.api.equipment.EquipmentSlot;
import net.reiga7953.crossforge2.api.equipment.KillHandler;
import net.reiga7953.crossforge2.api.equipment.SpawnHandler;
import net.reiga7953.crossforge2.api.equipment.StrikeHandler;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.spi.EntityBackend;
import net.reiga7953.crossforge2.spi.EquipmentBackend;
import net.reiga7953.crossforge2.spi.EquipmentCore;
import net.reiga7953.crossforge2.spi.EquipmentEvent;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

/** 装備の力と、戦いの通知。すべての MOD の分を 1 つにまとめる。登録は起動中に終わる。 */
final class SimpleEquipment implements Equipment, EquipmentCore {
    private final CrossForgeRuntime runtime;
    private final EquipmentBackend backend;
    private final List<Function<CrossItemStack, List<EquipmentBonus>>> bonuses = new ArrayList<>();
    private final List<Line> lines = new ArrayList<>();
    private final List<StrikeHandler> strikes = new ArrayList<>();
    private final List<BreakingHandler> breakings = new ArrayList<>();
    private final List<KillHandler> kills = new ArrayList<>();
    private final List<SpawnHandler> spawns = new ArrayList<>();
    /** {@code mineAlso} で掘っている間か。サーバーのスレッドだけが使う。 */
    private boolean mining;

    private record Line(String key, Function<CrossItemStack, List<Object>> values) {
    }

    SimpleEquipment(CrossForgeRuntime runtime, EquipmentBackend backend) {
        this.runtime = runtime;
        this.backend = backend;
    }

    /** 登録が締め切られたあとに 1 回だけ呼ぶ。使う MOD が無ければ、ゲームのイベントを 1 つも聞かない。 */
    void listen() {
        Set<EquipmentEvent> needs = EnumSet.noneOf(EquipmentEvent.class);
        need(needs, EquipmentEvent.BONUS, bonuses);
        need(needs, EquipmentEvent.TOOLTIP, lines);
        need(needs, EquipmentEvent.STRIKE, strikes);
        need(needs, EquipmentEvent.BREAKING, breakings);
        need(needs, EquipmentEvent.KILL, kills);
        need(needs, EquipmentEvent.SPAWN, spawns);
        if (!needs.isEmpty()) {
            backend.listen(needs, this);
        }
    }

    private static void need(Set<EquipmentEvent> needs, EquipmentEvent event, List<?> handlers) {
        if (!handlers.isEmpty()) {
            needs.add(event);
        }
    }

    private <T> void add(List<T> handlers, T handler) {
        Objects.requireNonNull(handler, "handler");
        synchronized (runtime) {
            runtime.checkOpen("装備の処理");
            handlers.add(handler);
        }
    }

    @Override
    public Optional<EquipmentKind> kind(CrossItemStack stack) {
        CrossItemStack raw = (CrossItemStack) EventScope.unwrap(stack);
        return raw.isEmpty() ? Optional.empty() : backend.kind(raw);
    }

    @Override
    public void bonuses(Function<CrossItemStack, List<EquipmentBonus>> function) {
        add(bonuses, function);
    }

    @Override
    public void tooltip(String key, Function<CrossItemStack, List<Object>> values) {
        Objects.requireNonNull(values, "values");
        add(lines, new Line(new TranslatedText(key, List.of()).key(), values));
    }

    @Override
    public void onStrike(StrikeHandler handler) {
        add(strikes, handler);
    }

    @Override
    public void onBreaking(BreakingHandler handler) {
        add(breakings, handler);
    }

    @Override
    public void onKill(KillHandler handler) {
        add(kills, handler);
    }

    @Override
    public void onHostileSpawn(SpawnHandler handler) {
        add(spawns, handler);
    }

    static EquipmentSlot slot(EquipmentKind kind) {
        switch (kind) {
            case HELMET: return EquipmentSlot.HEAD;
            case CHESTPLATE: return EquipmentSlot.CHEST;
            case LEGGINGS: return EquipmentSlot.LEGS;
            case BOOTS: return EquipmentSlot.FEET;
            default: return EquipmentSlot.MAIN_HAND;
        }
    }

    @Override
    public Map<BonusKind, Double> bonuses(EquipmentSlot slot, CrossItemStack stack) {
        Map<BonusKind, Double> total = total(slot, stack);
        total.remove(BonusKind.MINING_SPEED);
        return total;
    }

    @Override
    public float miningSpeed(CrossItemStack stack, float speed) {
        // 遅くしすぎて、向きが逆にならないようにする
        return speed * (float) Math.max(0, 1 + total(EquipmentSlot.MAIN_HAND, stack).getOrDefault(BonusKind.MINING_SPEED, 0.0));
    }

    private Map<BonusKind, Double> total(EquipmentSlot slot, CrossItemStack stack) {
        Map<BonusKind, Double> total = new EnumMap<>(BonusKind.class);
        if (kind(stack).filter(kind -> slot(kind) == slot).isEmpty()) {
            return total;
        }
        for (Function<CrossItemStack, List<EquipmentBonus>> function : bonuses) {
            runtime.readStack(stack.itemId(), "Equipment.bonuses", stack, shown -> {
                List<EquipmentBonus> found = List.copyOf(function.apply(shown));
                // 一覧の中の null も、関数の中で起きた例外と同じに扱う。Java 8 と 16 向けに下げた copyOf は、null を通す
                found.forEach(Objects::requireNonNull);
                return found;
            }).orElse(List.of()).forEach(bonus -> total.merge(bonus.kind(), bonus.amount(), Double::sum));
        }
        total.values().removeIf(amount -> amount == 0);
        return total;
    }

    /** アイテムの説明に足す行。どのアイテムでも聞かれる。 */
    List<TranslatedText> tooltip(CrossItemStack stack) {
        List<TranslatedText> shown = new ArrayList<>();
        for (Line line : lines) {
            runtime.readStack(stack.itemId(), "Equipment.tooltip", stack,
                    found -> Optional.ofNullable(line.values().apply(found)).map(values -> new TranslatedText(line.key(), values)))
                    .flatMap(text -> text).ifPresent(shown::add);
        }
        return shown;
    }

    @Override
    public void strike(CrossPlayer player, CrossItemStack stack, EntityBackend.LivingHost target, float damage) {
        float dealt = Math.min(damage, target.health());
        if (!(dealt > 0)) {
            return;
        }
        for (StrikeHandler handler : strikes) {
            try (EventScope scope = runtime.newScope()) {
                handler.strike(new EquipmentContexts.Strike(scope.bind(CrossPlayer.class, player), scope.bind(CrossItemStack.class, stack), runtime.living(scope, target), dealt));
            }
        }
    }

    @Override
    public void breaking(CrossPlayer player, CrossItemStack stack, CrossWorld world, BlockPosition position, CrossBlockState state, EquipmentBackend.BreakHost host) {
        if (mining) {
            return;
        }
        // 剣は、ブロックを 1 つ壊すと 2 減る
        int wear = kind(stack).filter(kind -> kind == EquipmentKind.SWORD).isPresent() ? 2 : 1;
        for (BreakingHandler handler : breakings) {
            try (EventScope scope = runtime.newScope()) {
                handler.breaking(new EquipmentContexts.Breaking(scope.bind(CrossPlayer.class, player), scope.bind(CrossItemStack.class, stack), scope.bind(CrossWorld.class, world),
                        position, state, at -> mineAlso(player, world, position, at, 2 * wear, host)));
            }
        }
    }

    private boolean mineAlso(CrossPlayer player, CrossWorld world, BlockPosition origin, BlockPosition at, int uses, EquipmentBackend.BreakHost host) {
        // 元のブロックの分の耐久を残す
        if (host.isCreative() || !near(origin, at) || !player.mayEdit(at) || host.usesLeft() < uses
                || world.blockState(at).filter(state -> !isAir(state)).isEmpty()) {
            return false;
        }
        mining = true;
        try {
            return host.mine(at);
        } finally {
            mining = false;
        }
    }

    static boolean near(BlockPosition origin, BlockPosition at) {
        int distance = Math.max(Math.abs(at.x() - origin.x()), Math.max(Math.abs(at.y() - origin.y()), Math.abs(at.z() - origin.z())));
        return distance > 0 && distance <= 16;
    }

    private static boolean isAir(CrossBlockState state) {
        String id = state.block().toString();
        return id.equals("minecraft:air") || id.equals("minecraft:cave_air") || id.equals("minecraft:void_air");
    }

    @Override
    public void kill(CrossPlayer player, CrossItemStack stack, EntityBackend.LivingHost target, EquipmentBackend.KillHost host) {
        for (KillHandler handler : kills) {
            try (EventScope scope = runtime.newScope()) {
                handler.kill(new EquipmentContexts.Kill(scope.bind(CrossPlayer.class, player), scope.bind(CrossItemStack.class, stack), runtime.living(scope, target), host));
            }
        }
    }

    @Override
    public void spawn(EntityBackend.LivingHost living, CrossWorld world, EquipmentBackend.SpawnHost host) {
        UUID uuid = living.uuid();
        for (SpawnHandler handler : spawns) {
            try (EventScope scope = runtime.newScope()) {
                CrossLiving target = runtime.living(scope, living);
                // ほかの MOD が引いた回数で変わらないように、MOD ごとに初めから引く
                handler.spawn(new EquipmentContexts.Spawn(scope, runtime.backend().stacks(), target, scope.bind(CrossWorld.class, world),
                        uuid.getMostSignificantBits() ^ uuid.getLeastSignificantBits(), host));
            }
        }
    }
}
