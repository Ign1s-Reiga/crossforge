package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.spi.SaveReader;
import net.reiga7953.crossforge2.spi.SaveWriter;
import net.reiga7953.crossforge2.spi.WorldDataCore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 1 つのワールドの、持ち主ごとの値と、チャンクごとの値。保存の形は {@code {<ID>: {<UUID>: 値}}}（設計書 26 章）と
 * {@code {<ID>: {<次元>: {"<チャンクの x>,<チャンクの z>": 値}}}}（設計書 42 章）。
 */
final class OwnerValues implements WorldDataCore {
    private static final Pattern CHUNK = Pattern.compile("(0|-?[1-9][0-9]{0,8}),(0|-?[1-9][0-9]{0,8})");

    private final Map<Id, DataType<?>> types;
    private final Map<Id, DataType<?>> chunkTypes;
    private final Runnable changed;
    private final RuntimeWarnings warnings;
    private final Map<String, Map<UUID, Object>> values = new TreeMap<>();
    private final Map<String, Map<Chunk, Object>> chunks = new TreeMap<>();
    /** 外した MOD の値。入れ直したときのために、そのまま書き戻す。 */
    private final Map<String, SaveReader> unknown = new TreeMap<>();
    private final List<String> problems = new ArrayList<>();

    record Chunk(String dimension, int x, int z) {
    }

    /**
     * @param types      登録した、持ち主ごとのデータ。読み込むときには、登録は終わっている
     * @param chunkTypes 登録した、チャンクごとのデータ
     */
    OwnerValues(Map<Id, DataType<?>> types, Map<Id, DataType<?>> chunkTypes, Runnable changed, RuntimeWarnings warnings) {
        this.types = types;
        this.chunkTypes = chunkTypes;
        this.changed = changed;
        this.warnings = warnings;
    }

    @Override
    public void load(SaveReader in) {
        Map<String, DataType<?>> known = new HashMap<>();
        types.forEach((id, type) -> known.put(id.toString(), type));
        Map<String, DataType<?>> knownChunks = new HashMap<>();
        chunkTypes.forEach((id, type) -> knownChunks.put(id.toString(), type));
        for (String name : in.names()) {
            SaveReader owners = in.child(name).orElse(null);
            if (owners == null) {
                problems.add(name + " の値すべて");
            } else if (known.containsKey(name)) {
                owners.names().forEach(owner -> read(name, known.get(name), owner, owners));
            } else if (knownChunks.containsKey(name)) {
                owners.names().forEach(dimension -> readDimension(name, knownChunks.get(name), dimension, owners));
            } else {
                unknown.put(name, owners);
            }
        }
    }

    private void readDimension(String name, DataType<?> type, String dimension, SaveReader dimensions) {
        SaveReader in = dimensions.child(dimension).orElse(null);
        if (in == null) {
            problems.add(name + " の " + dimension + " の値すべて");
            return;
        }
        for (String chunk : in.names()) {
            Matcher at = CHUNK.matcher(chunk);
            Object value = at.matches() ? BlockEntityInstance.read(type, chunk, in) : null;
            if (value == null) {
                problems.add(name + " の " + dimension + " の " + chunk + " の値");
            } else {
                setChunk(name, new Chunk(dimension, Integer.parseInt(at.group(1)), Integer.parseInt(at.group(2))), value);
            }
        }
    }

    private void read(String name, DataType<?> type, String owner, SaveReader owners) {
        UUID uuid = uuid(owner);
        Object value = uuid == null ? null : BlockEntityInstance.read(type, owner, owners);
        if (value == null) {
            problems.add(name + " の " + owner + " の値");
        } else {
            values.computeIfAbsent(name, key -> new HashMap<>()).put(uuid, value);
        }
    }

    /** {@code UUID.fromString} は短い書き方も受け付けるので、書き出す形と同じものだけを読む。 */
    private static UUID uuid(String text) {
        try {
            UUID uuid = UUID.fromString(text);
            return uuid.toString().equals(text) ? uuid : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** 直したことを知らせる。strict では例外になるので、読み込みの途中では呼ばない。そこで投げると、ゲームは保存を捨てて作り直す。 */
    void reportProblems() {
        if (!problems.isEmpty()) {
            String text = String.join("、", problems);
            problems.clear();
            warnings.warn("CF2402", "ワールドに保存された、持ち主かチャンクごとの値を読めないので捨てました: " + text,
                    "MOD の版を戻したときや、保存を書き換えたときに起きます。覚えが無ければ、ワールドのバックアップと比べます");
        }
    }

    @Override
    public void save(SaveWriter out) {
        values.forEach((name, owners) -> {
            SaveWriter to = out.child(name);
            owners.forEach((owner, value) -> BlockEntityInstance.write(to, owner.toString(), value));
        });
        chunks.forEach((name, values) -> {
            if (values.isEmpty()) {
                return;
            }
            SaveWriter to = out.child(name);
            Map<String, SaveWriter> dimensions = new HashMap<>();
            values.forEach((chunk, value) -> BlockEntityInstance.write(dimensions.computeIfAbsent(chunk.dimension(), to::child),
                    chunk.x() + "," + chunk.z(), value));
        });
        unknown.forEach((name, owners) -> out.child(name).copy(owners));
    }

    /** 未設定なら null。 */
    Object get(Id id, UUID owner) {
        return values.getOrDefault(id.toString(), Map.of()).get(owner);
    }

    void set(Id id, UUID owner, Object value) {
        if (!value.equals(values.computeIfAbsent(id.toString(), key -> new HashMap<>()).put(owner, value))) {
            changed.run();
        }
    }

    /** 未設定なら null。 */
    Object getChunk(Id id, Chunk chunk) {
        return chunks.getOrDefault(id.toString(), Map.of()).get(chunk);
    }

    /** @param value null なら、記録を消す */
    void setChunk(Id id, Chunk chunk, Object value) {
        if (!Objects.equals(value, setChunk(id.toString(), chunk, value))) {
            changed.run();
        }
    }

    private Object setChunk(String name, Chunk chunk, Object value) {
        Map<Chunk, Object> values = chunks.computeIfAbsent(name, key -> new HashMap<>());
        return value == null ? values.remove(chunk) : values.put(chunk, value);
    }
}
