package dev.crossforge.content;

import org.tomlj.Toml;
import org.tomlj.TomlParseResult;
import org.tomlj.TomlTable;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * コンテンツID対応表（設計書 9 章）。中立ID "cf:..." から各ターゲットでの表現を引く。
 * ターゲットは表の列なので、増えてもこのクラスは変わらない。
 */
public final class ContentDb {
    /** @param meta 平坦化前のメタデータ値。使わないターゲットでは null */
    public record ItemRef(String item, Long meta) {
    }

    /** 素材の総称。鉱石辞書名とタグのうち、そのターゲットが使う方だけを持つ。 */
    public record GroupRef(String oredict, String tag) {
    }

    private final TomlTable items = read("items");
    private final TomlTable groups = read("groups");
    private final TomlTable sounds = read("sounds");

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
        return find(items, neutralId, target).map(t -> new ItemRef(t.getString("item"), t.getLong("meta")));
    }

    public Optional<GroupRef> group(String neutralId, String target) {
        return find(groups, neutralId, target).map(t -> new GroupRef(t.getString("oredict"), t.getString("tag")));
    }

    public Optional<String> sound(String neutralId, String target) {
        return find(sounds, neutralId, target).map(t -> t.getString("sound"));
    }

    /** ターゲットを問わず、表に行があるか。無い ID と、片方に無い ID の診断を分けるために使う。 */
    public boolean knows(String neutralId) {
        return List.of(items, groups, sounds).stream().anyMatch(table -> table.contains(List.of(neutralId)));
    }

    private static Optional<TomlTable> find(TomlTable table, String neutralId, String target) {
        return Optional.ofNullable(table.getTable(List.of(neutralId))).map(row -> row.getTable(List.of(target)));
    }

    Map<String, TomlTable> tables() {
        return Map.of("items", items, "groups", groups, "sounds", sounds);
    }
}
