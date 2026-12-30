package net.reiga7953.crossforge.capability;

import net.reiga7953.crossforge.project.Targets;
import net.reiga7953.crossforge2.api.CapabilityStatus;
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
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

/** Capability Matrix（設計書 13 章）。行の中のキーは、ターゲットの範囲（{@link Targets#pick}）。 */
public final class CapabilityDb {
    public record Entry(CapabilityStatus status, List<String> notes) {
    }

    private final Map<String, Map<String, Entry>> entries = new TreeMap<>();
    private final Map<String, String> descriptions = new TreeMap<>();
    private final Map<String, String> since = new TreeMap<>();

    private CapabilityDb() {
    }

    /** 指定した API バージョンの表を読む。各版のファイルには増えた機能だけがあるので、同じ世代の古い版から重ねる。表が無ければ空を返す。 */
    public static Optional<CapabilityDb> load(String apiVersion) {
        if (CapabilityDb.class.getResource(resource(apiVersion)) == null) {
            return Optional.empty();
        }
        int dot = apiVersion.indexOf('.');
        CapabilityDb db = new CapabilityDb();
        for (int minor = 0; minor <= Integer.parseInt(apiVersion.substring(dot + 1)); minor++) {
            try (InputStream in = CapabilityDb.class.getResourceAsStream(resource(apiVersion.substring(0, dot + 1) + minor))) {
                db.add(Toml.parse(in));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return Optional.of(db);
    }

    private static String resource(String apiVersion) {
        return "/crossforge/capabilities/api-" + apiVersion + ".toml";
    }

    private void add(TomlParseResult toml) {
        if (toml.hasErrors()) {
            throw new IllegalStateException("Capability Matrix を読み込めません: " + toml.errors());
        }
        for (Map.Entry<String, Object> row : toml.entrySet()) {
            Map<String, TomlTable> cells = new HashMap<>();
            for (Map.Entry<String, Object> cell : ((TomlTable) row.getValue()).entrySet()) {
                if (cell.getValue() instanceof TomlTable table) {
                    cells.put(cell.getKey(), table);
                }
            }
            Map<String, Entry> targets = new HashMap<>();
            for (String target : Targets.ids()) {
                TomlTable cell = Targets.pick(cells, target)
                        .orElseThrow(() -> new IllegalStateException("Capability " + row.getKey() + " に " + target + " の状態がありません"));
                targets.put(target, new Entry(status(cell.getString("status")), notes(cell.getArray("notes"))));
            }
            entries.put(row.getKey(), targets);
            descriptions.put(row.getKey(), ((TomlTable) row.getValue()).getString("description", () -> ""));
            since.put(row.getKey(), ((TomlTable) row.getValue()).getString("since", () -> ""));
        }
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

    /** 使えるようになった API の版。 */
    public String since(String capability) {
        return since.get(capability);
    }

    /** 文書に載せる短い説明。 */
    public String description(String capability) {
        return descriptions.getOrDefault(capability, "");
    }

    /** 表に無い名前は unsupported として扱う。行にターゲットの書き忘れがあれば、読み込むときに止まる。 */
    public Entry find(String capability, String targetId) {
        return entries.getOrDefault(capability, Map.of())
                .getOrDefault(targetId, new Entry(CapabilityStatus.UNSUPPORTED, List.of()));
    }

    /** 表に書いてある形の状態名。 */
    public static String name(CapabilityStatus status) {
        return status.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /**
     * ランタイムに同梱する形へ書き出す。ランタイムは TOML の読み込みに依存しないので、ターゲットごとの properties にする。
     * 1.12.2 では全 MOD の資源が 1 つの場所に見えるので、API 1 の前提MOD（crossforge/capabilities/）とフォルダを分ける。
     * 引数: API バージョン、出力先のリソースフォルダ
     */
    public static void main(String[] args) throws IOException {
        CapabilityDb db = load(args[0]).orElseThrow(() -> new IllegalArgumentException("API " + args[0] + " の表がありません"));
        Path dir = Files.createDirectories(Path.of(args[1], "crossforge2", "capabilities"));
        for (String target : Targets.ids()) {
            StringBuilder text = new StringBuilder("api=").append(args[0]).append('\n');
            for (String capability : db.capabilities()) {
                text.append(capability).append('=').append(db.find(capability, target).status()).append('\n');
            }
            Files.writeString(dir.resolve(target + ".properties"), text);
        }
    }
}
