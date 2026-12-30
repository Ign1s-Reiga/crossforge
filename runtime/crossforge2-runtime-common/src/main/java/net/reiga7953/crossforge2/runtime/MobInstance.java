package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.mob.CrossMob;
import net.reiga7953.crossforge2.api.mob.MobHandler;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.spi.MobCore;
import net.reiga7953.crossforge2.spi.MobFactory;
import net.reiga7953.crossforge2.spi.MobHost;
import net.reiga7953.crossforge2.spi.SaveReader;
import net.reiga7953.crossforge2.spi.SaveWriter;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** 生き物 1 体の中身。保存の形は設計書 36 章。 */
final class MobInstance implements MobCore {
    /** 送る文字列の長さの上限。 */
    static final int MAX_SYNCED = 64;
    /** 最初の設定が済んだ印。MOD が使えない名前にしてある。 */
    private static final String READY = "-ready";
    static final Order ROAM = new Order(false, Optional.empty(), 0);
    private static final Order STILL = new Order(true, Optional.empty(), 0);
    /** 段を上がるために跳んでから、着くまで。 */
    private static final int HOP = 12;
    /** 空中で降りた人を、落下のダメージから守る長さ。 */
    private static final int SOFT = 200;
    /** 降りた人が空中にいることは、その人の最初の通信が届くまで分からない。 */
    private static final int LATE = 20;

    final MobType type;
    final MobHost host;
    private final Map<DataField<?>, Object> values = new LinkedHashMap<>();
    private boolean ready;
    Order order = ROAM;
    /** 人が乗ってから、降りて着地するまで。 */
    private boolean carrying;
    /** 作られるか読み込まれるかしてから、まだ落ちても着地してもいない。carrying は保存しないので、飛べる生き物が落ち始めたら、降りる途中とみなす。 */
    private boolean loaded = true;
    private int hop;
    /** 最後に乗っていた人。着地したら null。 */
    private UUID rider;
    private int soft;
    private boolean fell;

    MobInstance(MobType type, MobHost host) {
        this.type = type;
        this.host = host;
        type.def.dataFields().forEach(field -> values.put(field, field.defaultValue()));
    }

    static boolean fits(DataField<?> field, Object value) {
        return !field.isSynced() || !(value instanceof String text) || text.length() <= MAX_SYNCED;
    }

    // ---- 保存と送信

    @Override
    public void load(SaveReader in) {
        List<String> problems = new ArrayList<>();
        values.replaceAll((field, old) -> {
            Object value = BlockEntityInstance.read(field, in, problems);
            if (fits(field, value) && type.allows(field, value)) {
                return value;
            }
            problems.add("データ " + field + " を既定値に戻しました");
            return field.defaultValue();
        });
        ready = in.getLong(READY).orElse(0) == 1;
        host.syncedChanged();
        applyStage();
        if (!problems.isEmpty()) {
            type.warnings.warn("CF2402", "生き物 " + type.id + " に保存された内容を直しました: " + String.join("、", problems),
                    "MOD の版を戻したときや、コマンドで書き換えたときに起きます。覚えが無ければ、ワールドのバックアップと比べます");
        }
    }

    @Override
    public void save(SaveWriter out) {
        out.putLong(READY, ready ? 1 : 0);
        values.forEach((field, value) -> BlockEntityInstance.write(out, field.name(), value));
    }

    /** 送る値を、{@code <文字数>:<値>} でつないだもの。 */
    @Override
    public String synced() {
        StringBuilder text = new StringBuilder();
        for (DataField<?> field : type.synced) {
            String value = values.get(field).toString();
            text.append(value.length()).append(':').append(value);
        }
        return text.toString();
    }

    /** {@link #synced} の index 番目の値。壊れていれば空。 */
    static Optional<String> read(String sent, int index) {
        int from = 0;
        for (int i = 0; ; i++) {
            int colon = sent.indexOf(':', from);
            // 送る値の長さは、2 桁か、long の 20 桁まで
            if (colon < 0 || !sent.substring(from, colon).matches("[0-9]{1,2}")) {
                return Optional.empty();
            }
            int end = colon + 1 + Integer.parseInt(sent.substring(from, colon));
            if (end > sent.length()) {
                return Optional.empty();
            }
            if (i == index) {
                return Optional.of(sent.substring(colon + 1, end));
            }
            from = end;
        }
    }

    // ---- MOD の処理

    @Override
    public void serverTick() {
        if (!ready) {
            ready = true;
            call(type.def.spawnHandler());
        }
        if (type.def.ride() != null) {
            watchRider();
        }
        call(type.def.serverTickHandler());
    }

    @Override
    public void born(MobCore first, MobCore second) {
        ready = true;
        if (type.def.breedHandler() != null) {
            try (EventScope scope = type.runtime.newScope()) {
                type.def.breedHandler().breed(((MobInstance) first).open(scope), ((MobInstance) second).open(scope), open(scope));
            }
        }
    }

    /** {@code Mobs.spawn} で出すとき、ワールドに入れる前に呼ぶ。 */
    void spawned(MobHandler init) {
        ready = true;
        try (EventScope scope = type.runtime.newScope()) {
            init.handle(open(scope));
        }
    }

    @Override
    public Order order() {
        return carrying ? STILL : order;
    }

    // ---- 乗る

    boolean mount(CrossPlayer player) {
        return type.def.ride() != null && host.living().health() > 0 && host.age() >= 0 && !host.rider().isPresent() && fitsRider(0, 0, 0) && host.mount(player);
    }

    @Override
    public Optional<Move> move(Motion now, Optional<RideInput> input) {
        if (type.def.ride() == null) {
            return Optional.empty();
        }
        // 重力の無い生き物（NoGravity）は落ちないので、浮いたままにする
        if (loaded && (now.onGround() || now.vy() < 0)) {
            carrying |= type.def.ride().flySpeed() > 0;
            loaded = false;
        }
        if (!input.isPresent() || host.living().health() <= 0) {
            hop = 0;
            carrying = carrying && !now.onGround() && !now.inWater();
            return carrying ? Optional.of(MobFlight.glide(now)) : Optional.empty();
        }
        carrying = true;
        Move move = MobFlight.ride(now, input.get(), type.def.ride(), hop > 0, this::fitsRider);
        hop = now.onGround() ? move.vy() == MobFlight.STEP ? HOP : 0 : Math.max(0, hop - 1);
        return Optional.of(move);
    }

    /**
     * 体より上に出る人の体が、いまの場所から動く間、ブロックに当たらないか。体はバニラが止める。
     * 一部の向きだけ止められても当たらないように、通る所の全部を調べる。降りた人は背の上に立つので、その目の高さまで入れる。
     */
    private boolean fitsRider(double vx, double vy, double vz) {
        MobFactory.Body body = type.body(synced());
        return host.hasRoom(vx / 2, body.height() + Math.min(vy, 0), vz / 2, 0.6 + Math.max(Math.abs(vx), Math.abs(vz)),
                Math.max(1.7, body.seat() + 1.2 - body.height()) + Math.abs(vy));
    }

    private void watchRider() {
        Optional<CrossPlayer> now = host.rider();
        if (now.isPresent()) {
            rider = now.get().uuid();
            soft = SOFT;
            fell = false;
        } else if (rider != null) {
            boolean falling = host.softenFall(rider);
            fell |= falling;
            soft--;
            if (soft <= 0 || !falling && (fell || soft < SOFT - LATE)) {
                rider = null;
            }
        }
    }

    @Override
    public void dropped() {
        if (type.def.dropsHandler() != null) {
            try (EventScope scope = type.runtime.newScope()) {
                type.def.dropsHandler().handle(open(scope));
            }
        }
    }

    /** 前の処理が倒したか消していたら、呼ばない。 */
    private void call(MobHandler handler) {
        if (handler != null && host.living().health() > 0) {
            try (EventScope scope = type.runtime.newScope()) {
                handler.handle(open(scope));
            }
        }
    }

    CrossMob open(EventScope scope) {
        return scope.bind(CrossMob.class, new SimpleMob(this, scope));
    }

    // ---- MOD から使うもの

    <T> T get(DataField<T> field) {
        Object value = values.get(field);
        if (value == null) {
            throw undefined(field);
        }
        return field.type().javaType().cast(value);
    }

    <T> void set(DataField<T> field, T value) {
        if (!values.containsKey(field)) {
            throw undefined(field);
        }
        SimpleDataKey.check(type.id, value);
        if (!fits(field, value)) {
            throw new IllegalArgumentException(type.id + " の " + field + " は synced() を付けた文字列なので、" + MAX_SYNCED + " 文字までです");
        }
        if (!type.allows(field, value)) {
            throw new IllegalArgumentException(type.id + " に段 " + value + " はありません");
        }
        if (!value.equals(values.put(field, value)) && field.isSynced()) {
            host.syncedChanged();
            if (field == type.def.stageField()) {
                applyStage();
            }
        }
    }

    /** 体の大きさは、送る値から backend が読む。 */
    private void applyStage() {
        if (type.def.stageField() != null) {
            host.setMaxHealth(type.def.stageList().get((Integer) values.get(type.def.stageField())).health());
        }
    }

    private CrossForgeException undefined(DataField<?> field) {
        return new CrossForgeException("CF2204", "生き物 " + type.id + " の定義に無いデータを使おうとしました: " + field,
                "MobDef.data に渡したものと同じ実体を使います");
    }
}
