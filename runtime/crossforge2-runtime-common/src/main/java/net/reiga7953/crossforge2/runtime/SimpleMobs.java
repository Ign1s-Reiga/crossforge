package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.entity.CrossLiving;
import net.reiga7953.crossforge2.api.mob.CrossMob;
import net.reiga7953.crossforge2.api.mob.CrossMobType;
import net.reiga7953.crossforge2.api.mob.MobDef;
import net.reiga7953.crossforge2.api.mob.MobHandler;
import net.reiga7953.crossforge2.api.mob.Mobs;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.spi.MobBackend;
import net.reiga7953.crossforge2.spi.MobFactory.Spawn;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 1 つの MOD から見た、独自の生き物の入口。 */
final class SimpleMobs implements Mobs {
    /** 生成器が MOD の JAR に書く、モデルの一覧と湧きの一覧。 */
    static final String MODELS = "META-INF/crossforge/%s/mob_models.properties";
    static final String SPAWNS = "META-INF/crossforge/%s/spawns.properties";
    /** {@link #SPAWNS} の値。生き物、場所、重み、1 度に出る数の下限と上限、まれさ。まれさは、1 なら書かれていない。 */
    private static final Pattern SPAWN = Pattern.compile("(\\S+) (plains|mountains|snowy) ([0-9]{1,3}) ([0-9]) ([0-9])(?: ([0-9]{1,4}))?");

    private final CrossForgeRuntime runtime;
    private final MobBackend backend;
    private final RuntimeWarnings warnings;
    private final Map<String, String> models;
    /** 生き物ごとの湧き。登録したら取り除く。 */
    private final Map<Id, List<Spawn>> spawns = new HashMap<>();
    private final Function<String, Id> claim;

    /** @param claim 登録名を確かめて、使ったことにする */
    SimpleMobs(CrossForgeRuntime runtime, MobBackend backend, RuntimeWarnings warnings, Map<String, String> models, Map<String, String> spawnList,
               Function<String, Id> claim) {
        this.runtime = runtime;
        this.backend = backend;
        this.warnings = warnings;
        this.models = models;
        this.claim = claim;
        spawnList.values().forEach(value -> {
            // 読めない行は飛ばす。後の版の CLI が項目を足しても、起動は止めない
            Matcher line = SPAWN.matcher(value);
            if (line.matches()) {
                spawns.computeIfAbsent(Id.parse(line.group(1)), mob -> new ArrayList<>()).add(new Spawn(line.group(2),
                        Integer.parseInt(line.group(3)), Integer.parseInt(line.group(4)), Integer.parseInt(line.group(5)),
                        line.group(6) == null ? 1 : Integer.parseInt(line.group(6))));
            }
        });
    }

    @Override
    public Handle<CrossMobType> mob(String path, MobDef def) {
        Objects.requireNonNull(def, "def");
        synchronized (runtime) {
            Id id = claim.apply(path);
            List<Spawn> found = spawns.remove(id);
            MobType type = new MobType(id, def.copy(), shape(id), found == null ? List.of() : found, runtime, warnings);
            backend.register(id, type);
            DeferredHandle<CrossMobType> handle = new DeferredHandle<>(id);
            handle.bind(type);
            return handle;
        }
    }

    private MobShape shape(Id id) {
        String model = models.get(id.path());
        try {
            if (model != null) {
                return MobShape.parse(model);
            }
        } catch (RuntimeException e) {
            // 手で書き換えた JAR か、形の違う版の CLI。無いときと同じように知らせる
        }
        throw MobType.problem(id, model == null ? "のモデルがありません" : "のモデルを読めません",
                "src/common/resources/crossforge/entity_models/" + id.path() + ".json を書いて、ビルドし直します");
    }

    /** MOD の初期化が終わったら呼ぶ。 */
    void checkSpawns() {
        spawns.keySet().forEach(id -> {
            throw MobType.problem(id, "を湧かせようとしましたが、登録されていません",
                    "src/common/resources/crossforge/spawns/ の JSON の mob を、Mobs.mob に渡した名前と同じにして、ビルドし直します");
        });
    }

    @Override
    public Optional<CrossMob> of(CrossLiving living) {
        if (!(EventScope.unwrap(living) instanceof SimpleEntities.Living found) || found.health() <= 0) {
            return Optional.empty();
        }
        return backend.core(found.host).map(core -> ((MobInstance) core).open(CrossForgeRuntime.scopeOf(living)));
    }

    @Override
    public boolean spawn(CrossWorld world, CrossMobType type, Position feet, MobHandler init) {
        Objects.requireNonNull(init, "init");
        Arguments.position(feet);
        if (!(type instanceof MobType)) {
            throw new IllegalArgumentException("Mobs.mob の結果を渡します: " + type);
        }
        return !world.isClient() && backend.spawn((CrossWorld) EventScope.unwrap(world), type.id(), feet, core -> ((MobInstance) core).spawned(init));
    }
}
