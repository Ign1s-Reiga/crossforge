package net.reiga7953.crossforge.content;

import org.tomlj.Toml;
import org.tomlj.TomlParseResult;
import org.tomlj.TomlTable;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * コンテンツID対応表（設計書 9 章）。中立ID "cf:..." から各ターゲットでの表現を引く。
 * ターゲットは表の列なので、増えてもこのクラスは変わらない。
 */
public final class ContentDb {
    /** 表の種類。 */
    public enum Kind {
        ITEM("items"), GROUP("groups"), SOUND("sounds");

        private final String file;

        Kind(String file) {
            this.file = file;
        }
    }

    /** @param meta 平坦化前のメタデータ値。種類を分けていないアイテムと、平坦化後のターゲットでは null */
    public record ItemRef(String item, Long meta) {
    }

    /**
     * 素材の総称。鉱石辞書名とタグのうち、そのターゲットが使う方だけを持つ。
     *
     * @param vanilla バニラに該当するアイテムがあるか。無ければ、ほかの MOD が登録したときだけ使える
     */
    public record GroupRef(String oredict, String tag, boolean vanilla) {
        /** ターゲットでの名前。 */
        public String name() {
            return oredict != null ? oredict : tag;
        }
    }

    private final Map<Kind, TomlTable> tables = new EnumMap<>(Kind.class);

    public ContentDb() {
        for (Kind kind : Kind.values()) {
            tables.put(kind, read(kind.file));
        }
    }

    private static TomlTable read(String name) {
        try (InputStream in = ContentDb.class.getResourceAsStream("/crossforge/content/" + name + ".toml")) {
            TomlParseResult toml = Toml.parse(in);
            if (toml.hasErrors()) {
                throw new IllegalStateException(name + ".toml を読み込めません: " + toml.errors());
            }
            return toml;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public Optional<ItemRef> item(String neutralId, String target) {
        return find(Kind.ITEM, neutralId, target).map(t -> new ItemRef(t.getString("item"), t.getLong("meta")));
    }

    public Optional<GroupRef> group(String neutralId, String target) {
        return find(Kind.GROUP, neutralId, target)
                .map(t -> new GroupRef(t.getString("oredict"), t.getString("tag"), t.getBoolean("vanilla", () -> true)));
    }

    public Optional<String> sound(String neutralId, String target) {
        return find(Kind.SOUND, neutralId, target).map(t -> t.getString("sound"));
    }

    /** ターゲットを問わず、表に行があるか。無い ID と、片方に無い ID の診断を分けるために使う。 */
    public boolean knows(String neutralId, Set<Kind> kinds) {
        return kinds.stream().anyMatch(kind -> row(kind, neutralId) != null);
    }

    /**
     * 表に無い ID の代わりに書くべき中立ID。"minecraft:planks" や "c:ingots/iron" のようにどれかのターゲットでの ID なら
     * それに当たる行を、そうでなければつづりの近い行を返す。
     */
    public Optional<String> suggest(String id, Set<Kind> kinds) {
        for (Kind kind : kinds) {
            Optional<String> exact = tables.get(kind).keySet().stream()
                    .filter(neutralId -> cells(kind, neutralId).anyMatch(cell -> id.equals(name(kind, cell))))
                    // 1 つの ID を meta で分けている場合は、基本の種類にあたる小さい値を選ぶ
                    .min(Comparator.comparingLong(neutralId -> cells(kind, neutralId)
                            .mapToLong(cell -> cell.getLong("meta", () -> 0)).max().orElse(0)));
            if (exact.isPresent()) {
                return exact;
            }
        }
        String path = id.substring(id.indexOf(':') + 1);
        record Candidate(String neutralId, int distance) {
        }
        return kinds.stream().flatMap(kind -> tables.get(kind).keySet().stream())
                .map(neutralId -> new Candidate(neutralId, distance(path, neutralId.substring(neutralId.indexOf(':') + 1))))
                .filter(candidate -> candidate.distance() <= Math.max(1, path.length() / 4))
                .min(Comparator.comparingInt(Candidate::distance)).map(Candidate::neutralId);
    }

    /** 1 文字の追加、削除、置き換えを 1 と数えた編集距離。 */
    private static int distance(String a, String b) {
        int[] row = IntStream.rangeClosed(0, b.length()).toArray();
        for (int i = 1; i <= a.length(); i++) {
            int diagonal = row[0];
            row[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int replaced = diagonal + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1);
                diagonal = row[j];
                row[j] = Math.min(replaced, Math.min(row[j], row[j - 1]) + 1);
            }
        }
        return row[b.length()];
    }

    private TomlTable row(Kind kind, String neutralId) {
        return tables.get(kind).getTable(List.of(neutralId));
    }

    private Stream<TomlTable> cells(Kind kind, String neutralId) {
        TomlTable row = row(kind, neutralId);
        return row.keySet().stream().map(target -> row.getTable(List.of(target)));
    }

    private Optional<TomlTable> find(Kind kind, String neutralId, String target) {
        return Optional.ofNullable(row(kind, neutralId)).map(row -> row.getTable(List.of(target)))
                .filter(cell -> !cell.getBoolean("unsupported", () -> false));
    }

    /** ターゲットでの ID。そのターゲットに無ければ null。 */
    private static String name(Kind kind, TomlTable cell) {
        return switch (kind) {
            case ITEM -> cell.getString("item");
            case GROUP -> cell.contains("tag") ? cell.getString("tag") : cell.getString("oredict");
            case SOUND -> cell.getString("sound");
        };
    }

    Map<Kind, TomlTable> tables() {
        return tables;
    }

    /**
     * 適合性テストが実物と照合するための一覧を、ターゲットごとに書き出す。1 行は「種類、中立ID、ターゲットでの ID、meta」のタブ区切り。
     * バニラに無いものは含めない。引数: 出力先のリソースフォルダ
     */
    public static void main(String[] args) throws IOException {
        ContentDb db = new ContentDb();
        Map<String, StringBuilder> lists = new TreeMap<>();
        db.tables.forEach((kind, table) -> table.keySet().forEach(neutralId -> {
            TomlTable row = db.row(kind, neutralId);
            row.keySet().forEach(target -> db.find(kind, neutralId, target).filter(cell -> cell.getBoolean("vanilla", () -> true))
                    .ifPresent(cell -> lists.computeIfAbsent(target, t -> new StringBuilder()).append(String.join("\t", kind.name(), neutralId,
                            name(kind, cell), Objects.toString(cell.getLong("meta"), ""))).append('\n')));
        }));
        Path dir = Files.createDirectories(Path.of(args[0], "crossforge", "content"));
        for (Map.Entry<String, StringBuilder> list : lists.entrySet()) {
            Files.writeString(dir.resolve(list.getKey() + ".tsv"), list.getValue());
        }
    }
}
