package net.reiga7953.crossforge.capability;

import net.reiga7953.crossforge.api.CapabilityStatus;
import org.tomlj.Toml;
import org.tomlj.TomlArray;
import org.tomlj.TomlParseResult;
import org.tomlj.TomlTable;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Capability Matrix（設計書 13 章）。ターゲットは表の列なので、増えてもこのクラスは変わらない。 */
public final class CapabilityDb {
    public record Entry(CapabilityStatus status, List<String> notes) {
    }

    private final Map<String, Map<String, Entry>> entries;

    private CapabilityDb(Map<String, Map<String, Entry>> entries) {
        this.entries = entries;
    }

    /** 指定した API バージョンの表を読む。表が無ければ空を返す。 */
    public static Optional<CapabilityDb> load(String apiVersion) {
        try (InputStream in = CapabilityDb.class.getResourceAsStream("/crossforge/capabilities/api-" + apiVersion + ".toml")) {
            return in == null ? Optional.empty() : Optional.of(parse(Toml.parse(in)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static CapabilityDb parse(TomlParseResult toml) {
        if (toml.hasErrors()) {
            throw new IllegalStateException("Capability Matrix を読み込めません: " + toml.errors());
        }
        Map<String, Map<String, Entry>> entries = new TreeMap<>();
        for (Map.Entry<String, Object> row : toml.entrySet()) {
            Map<String, Entry> targets = new TreeMap<>();
            for (Map.Entry<String, Object> cell : ((TomlTable) row.getValue()).entrySet()) {
                if (cell.getValue() instanceof TomlTable table) {
                    targets.put(cell.getKey(), new Entry(status(table.getString("status")), notes(table.getArray("notes"))));
                }
            }
            entries.put(row.getKey(), targets);
        }
        return new CapabilityDb(entries);
    }

    private static CapabilityStatus status(String text) {
        return CapabilityStatus.valueOf(text.toUpperCase(Locale.ROOT).replace('-', '_'));
    }

    private static List<String> notes(TomlArray array) {
        return array == null ? List.of() : array.toList().stream().map(String::valueOf).toList();
    }

    public Set<String> capabilities() {
        return Collections.unmodifiableSet(entries.keySet());
    }

    /** 表のどこかに列があるターゲット。 */
    public Set<String> targets() {
        Set<String> targets = new TreeSet<>();
        entries.values().forEach(row -> targets.addAll(row.keySet()));
        return targets;
    }

    /** 表に無い組み合わせは unsupported として扱う。 */
    public Entry find(String capability, String targetId) {
        return entries.getOrDefault(capability, Map.of())
                .getOrDefault(targetId, new Entry(CapabilityStatus.UNSUPPORTED, List.of()));
    }

    /**
     * ランタイムに同梱する形へ書き出す。ランタイムは Java 8 で TOML を読めないため、ターゲットごとの properties にする。
     * 引数: API バージョン、出力先のリソースフォルダ
     */
    public static void main(String[] args) throws IOException {
        CapabilityDb db = load(args[0]).orElseThrow(() -> new IllegalArgumentException("API " + args[0] + " の表がありません"));
        Path dir = Files.createDirectories(Path.of(args[1], "crossforge", "capabilities"));
        for (String target : db.targets()) {
            StringBuilder text = new StringBuilder("api=").append(args[0]).append('\n');
            for (String capability : db.capabilities()) {
                text.append(capability).append('=').append(db.find(capability, target).status()).append('\n');
            }
            Files.writeString(dir.resolve(target + ".properties"), text);
        }
    }
}
