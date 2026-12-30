package net.reiga7953.crossforge.content;

import net.reiga7953.crossforge.project.Targets;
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
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * コンテンツID対応表（設計書 9 章）。中立ID "cf:..." から各ターゲットでの表現を引く。
 * 行には、"cf:" をターゲットの名前空間に替えただけでは済まない範囲だけが書いてある。
 */
public final class ContentDb {
    /** 表の種類。 */
    public enum Kind {
        ITEM("items", "item"), GROUP("groups", "tag"), SOUND("sounds", "sound"), BLOCK("blocks", "block"), EFFECT("effects", "effect"),
        ENTITY("entities", "entity");

        private final String file;
        private final String key;

        Kind(String file, String key) {
            this.file = file;
            this.key = key;
        }
    }

    /** @param meta 種類を分けるメタデータ値。1.12.2 で種類の分かれているアイテムだけが持ち、ほかは null */
    public record ItemRef(String item, Long meta) {
        /** 種類まで含めた ID。CrossItemStack.itemId() と同じで、メタデータ値が 0 でなければ "minecraft:planks/4" のように付ける。 */
        public String id() {
            return meta == null || meta == 0 ? item : item + "/" + meta;
        }
    }

    /**
     * 素材の総称。ターゲットでのタグの名前を持つ。1.12.2 では鉱石辞書の名前。
     *
     * @param vanilla バニラに当てはまるアイテムがあるか。無ければ、ほかの MOD が登録したときだけ使える
     */
    public record GroupRef(String tag, boolean vanilla) {
        /** 名前空間の付いた ID。鉱石辞書の名前は大文字を含むので、小文字にして "ore:ingotiron" と書く。 */
        public String id() {
            return tag.contains(":") ? tag : "ore:" + tag.toLowerCase(Locale.ROOT);
        }
    }

    /**
     * バニラのブロック。
     *
     * @param states 同じ ID の別のブロックと区別する、状態の名前と値。1.12.2 で種類の分かれているブロックだけが持ち、ほかは空
     */
    public record BlockRef(String block, Map<String, String> states) {
        /** ID と状態を空白で区切った 1 行。例: {@code minecraft:stonebrick variant=stonebrick} */
        public String text() {
            return states.entrySet().stream().map(state -> " " + state.getKey() + "=" + state.getValue()).sorted().collect(Collectors.joining("", block, ""));
        }
    }

    /** {@link #family} に当てはめる総称。材料の名前は、Id のパスの 1 区切りと同じ形。 */
    private static final Pattern FAMILY = Pattern.compile("cf:[a-z0-9_]+/[a-z0-9_]+");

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
        return find(Kind.ITEM, neutralId, target)
                .map(id -> new ItemRef(id, cell(Kind.ITEM, neutralId, target).map(cell -> cell.getLong("meta")).orElse(null)));
    }

    public Optional<GroupRef> group(String neutralId, String target) {
        if (row(Kind.GROUP, neutralId) == null || neutralId.endsWith("*")) {
            return family(neutralId).flatMap(family -> find(Kind.GROUP, family, target))
                    .map(tag -> new GroupRef(tag.replace("*", tag.contains(":") ? material(neutralId) : camel(material(neutralId))), false));
        }
        return find(Kind.GROUP, neutralId, target)
                .map(tag -> new GroupRef(tag, cell(Kind.GROUP, neutralId, target).map(cell -> cell.getBoolean("vanilla")).orElse(true)));
    }

    /** 表に無い材料の総称に当てはまる、"cf:ingots/*" のような行。無ければ空。 */
    private Optional<String> family(String neutralId) {
        return Optional.of(neutralId).filter(id -> FAMILY.matcher(id).matches())
                .map(id -> id.substring(0, id.indexOf('/')) + "/*").filter(family -> row(Kind.GROUP, family) != null);
    }

    private static String material(String neutralId) {
        return neutralId.substring(neutralId.indexOf('/') + 1);
    }

    /** red_alloy を、鉱石辞書の書き方の RedAlloy にする。 */
    private static String camel(String name) {
        return Stream.of(name.split("_")).filter(word -> !word.isEmpty())
                .map(word -> word.substring(0, 1).toUpperCase(Locale.ROOT) + word.substring(1)).collect(Collectors.joining());
    }

    /** 総称の行の、ターゲットでの名前。"cf:ingots/*" の行なら、* を材料に替える前の形。 */
    Optional<String> template(String neutralId, String target) {
        return find(Kind.GROUP, neutralId, target);
    }

    public Optional<String> sound(String neutralId, String target) {
        return find(Kind.SOUND, neutralId, target);
    }

    public Optional<String> effect(String neutralId, String target) {
        return find(Kind.EFFECT, neutralId, target);
    }

    public Optional<String> entity(String neutralId, String target) {
        return find(Kind.ENTITY, neutralId, target);
    }

    public Optional<BlockRef> block(String neutralId, String target) {
        return find(Kind.BLOCK, neutralId, target).map(id -> {
            Map<String, String> states = new TreeMap<>();
            cell(Kind.BLOCK, neutralId, target).map(cell -> cell.getTable("states"))
                    .ifPresent(table -> table.keySet().forEach(name -> states.put(name, table.getString(name))));
            return new BlockRef(id, states);
        });
    }

    /** ターゲットを問わず、表に行があるか。無い ID と、片方に無い ID の診断を分けるために使う。 */
    public boolean knows(String neutralId, Set<Kind> kinds) {
        return kinds.stream().anyMatch(kind -> row(kind, neutralId) != null && !neutralId.endsWith("*")) || kinds.contains(Kind.GROUP) && family(neutralId).isPresent();
    }

    /**
     * 表に無い ID の代わりに書くべき中立ID。"minecraft:stick" や "c:ingots/iron" のようにどれかのターゲットでの ID なら
     * それに当たる行を、そうでなければつづりの近い行を返す。
     */
    public Optional<String> suggest(String id, Set<Kind> kinds) {
        for (Kind kind : kinds) {
            Optional<String> exact = tables.get(kind).keySet().stream()
                    .filter(neutralId -> Targets.ids().stream().anyMatch(target -> find(kind, neutralId, target).filter(id::equals).isPresent()))
                    .findFirst();
            if (exact.isPresent()) {
                return exact;
            }
        }
        String path = id.substring(id.indexOf(':') + 1);
        record Candidate(String neutralId, int distance) {
        }
        return kinds.stream().flatMap(kind -> tables.get(kind).keySet().stream()).filter(neutralId -> !neutralId.endsWith("*"))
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

    /** ターゲットに合う範囲に書いてあるもの。 */
    private Optional<TomlTable> cell(Kind kind, String neutralId, String target) {
        return Targets.pick(row(kind, neutralId).toMap(), target).map(TomlTable.class::cast);
    }

    /** ターゲットでの ID。行が無いか、そのターゲットに無ければ空。 */
    private Optional<String> find(Kind kind, String neutralId, String target) {
        if (row(kind, neutralId) == null) {
            return Optional.empty();
        }
        TomlTable cell = cell(kind, neutralId, target).orElse(null);
        if (cell == null) {
            Object namespace = kind == Kind.GROUP ? Targets.rule("tag-namespace", target) : "minecraft";
            return Optional.of(namespace + neutralId.substring(neutralId.indexOf(':')));
        }
        if (cell.getBoolean("unsupported", () -> false)) {
            return Optional.empty();
        }
        return Optional.of(cell.getString(cell.contains("oredict") ? "oredict" : kind.key, () -> {
            throw new IllegalStateException(kind.file + ".toml の " + neutralId + " に " + kind.key + " も unsupported もありません");
        }));
    }

    /** すべての中立ID。テストで使う。 */
    Map<Kind, TomlTable> tables() {
        return tables;
    }

    /**
     * 適合性テストが実物と照合するための一覧を、ターゲットごとに書き出す。1 行は「種類、中立ID、ターゲットでの ID」のタブ区切り。
     * バニラに無いものは含めない。引数: 出力先のリソースフォルダ
     */
    public static void main(String[] args) throws IOException {
        ContentDb db = new ContentDb();
        Path dir = Files.createDirectories(Path.of(args[0], "crossforge", "content"));
        for (String target : Targets.ids()) {
            StringBuilder list = new StringBuilder();
            db.tables.forEach((kind, table) -> table.keySet().forEach(neutralId -> (switch (kind) {
                // 種類の分かれているアイテムは、0 でもメタデータ値を付ける。照合で、分かれていないアイテムと区別するため
                case ITEM -> db.item(neutralId, target).map(item -> item.meta() == null ? item.item() : item.item() + "/" + item.meta());
                case GROUP -> db.group(neutralId, target).filter(GroupRef::vanilla).map(GroupRef::tag);
                case SOUND -> db.sound(neutralId, target);
                case BLOCK -> db.block(neutralId, target).map(BlockRef::text);
                case EFFECT -> db.effect(neutralId, target);
                case ENTITY -> db.entity(neutralId, target);
            }).ifPresent(id -> list.append(String.join("\t", kind.name(), neutralId, id)).append('\n'))));
            Files.writeString(dir.resolve(target + ".tsv"), list);
        }
    }
}
