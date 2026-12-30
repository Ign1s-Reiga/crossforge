package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.projectile.CrossProjectile;
import net.reiga7953.crossforge2.api.projectile.ProjectileHandler;
import net.reiga7953.crossforge2.api.world.BlockHit;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.spi.ProjectileBackend;
import net.reiga7953.crossforge2.spi.SaveReader;
import net.reiga7953.crossforge2.spi.SaveWriter;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** 弾 1 つの中身。保存の形は設計書 41 章。 */
final class ProjectileInstance implements ProjectileBackend.Core {
    /** 弾の種類と残りの寿命。MOD が使えない名前にしてある。 */
    private static final String KIND = "-kind";
    private static final String LEFT = "-left";

    private final CrossForgeRuntime runtime;
    private final RuntimeWarnings warnings;
    private final ProjectileBackend.Host host;
    /** 決まる前と、知らない種類なら null。 */
    private ProjectileType type;
    private final Map<DataField<?>, Object> values = new LinkedHashMap<>();
    private int left;

    ProjectileInstance(CrossForgeRuntime runtime, RuntimeWarnings warnings, ProjectileBackend.Host host) {
        this.runtime = runtime;
        this.warnings = warnings;
        this.host = host;
    }

    private void become(ProjectileType type) {
        this.type = type;
        left = type.def.lifetimeTicks();
        values.clear();
        type.def.dataFields().forEach(field -> values.put(field, field.defaultValue()));
    }

    /** {@code Projectiles.launch} で出すとき、ワールドに入れる前に呼ぶ。 */
    void launched(ProjectileType type, ProjectileHandler init) {
        become(type);
        try (EventScope scope = runtime.newScope()) {
            init.handle(open(scope));
        }
    }

    @Override
    public String kind() {
        return type == null ? "" : type.id.toString();
    }

    // ---- 保存

    @Override
    public void load(SaveReader in) {
        type = in.getString(KIND).map(runtime::projectileType).orElse(null);
        if (type == null) {
            return;
        }
        become(type);
        left = (int) Math.max(0, Math.min(left, in.getLong(LEFT).orElse(0)));
        List<String> problems = new ArrayList<>();
        values.replaceAll((field, old) -> BlockEntityInstance.read(field, in, problems));
        if (!problems.isEmpty()) {
            warnings.warn("CF2402", "弾 " + type.id + " に保存された内容を直しました: " + String.join("、", problems),
                    "MOD か CrossForge の版を戻したときや、コマンドで書き換えたときに起きます。覚えが無ければ、ワールドのバックアップと比べます");
        }
    }

    @Override
    public void save(SaveWriter out) {
        out.putString(KIND, kind());
        out.putLong(LEFT, left);
        values.forEach((field, value) -> BlockEntityInstance.write(out, field.name(), value));
    }

    // ---- 動き

    /** 動いていないチャンクの手前では、寿命も減らさずに待つ。寿命を先に見ないと、道の終わりのすぐ外が動いていないとき、いつまでも残る。 */
    @Override
    public void serverTick() {
        if (type == null || left <= 0) {
            host.remove();
            return;
        }
        if (!host.canAdvance()) {
            return;
        }
        Optional<BlockHit> hit = host.clip();
        if (!hit.isPresent()) {
            host.advance();
            left--;
            return;
        }
        host.remove();
        if (type.def.hitHandler() != null) {
            try (EventScope scope = runtime.newScope()) {
                type.def.hitHandler().hit(open(scope), hit.get());
            }
        }
    }

    // ---- MOD から使うもの

    private CrossProjectile open(EventScope scope) {
        return scope.bind(CrossProjectile.class, new CrossProjectile() {
            @Override
            public CrossWorld world() {
                return scope.bind(CrossWorld.class, host.world());
            }

            @Override
            public <T> T get(DataField<T> field) {
                Object value = values.get(field);
                if (value == null) {
                    throw undefined(field);
                }
                return field.type().javaType().cast(value);
            }

            @Override
            public <T> void set(DataField<T> field, T value) {
                if (!values.containsKey(field)) {
                    throw undefined(field);
                }
                SimpleDataKey.check(type.id, value);
                values.put(field, value);
            }
        });
    }

    private CrossForgeException undefined(DataField<?> field) {
        return new CrossForgeException("CF2204", "弾 " + type.id + " の定義に無いデータを使おうとしました: " + field,
                "ProjectileDef.data に渡したものと同じ実体を使います");
    }
}
