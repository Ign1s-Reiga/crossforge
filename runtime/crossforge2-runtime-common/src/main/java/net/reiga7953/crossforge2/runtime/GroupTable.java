package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Target;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Locale;
import java.util.Properties;

/** 素材の総称（{@code cf:ingots/tin}）と、実行中のターゲットでの名前の対応。対応表（tooling/crossforge-content-db の groups.toml）から作って同梱したものを読む。 */
final class GroupTable {
    private final Target target;
    private final Properties table = new Properties();

    GroupTable(Target target) {
        this.target = target;
        try (InputStream in = GroupTable.class.getResourceAsStream("/crossforge2/groups/" + target + ".properties")) {
            if (in == null) {
                throw new CrossForgeException("CF2003", "ターゲット " + target + " の素材の総称の表が同梱されていません",
                        "gradle/targets.toml にこのターゲットを足し、ランタイムをビルドし直します");
            }
            table.load(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** @return タグの ID。1.12.2 では、鉱石辞書の名前 */
    String resolve(String group) {
        String name = table.getProperty(group);
        if (name == null) {
            int slash = group.indexOf('/');
            String rest = group.substring(slash + 1);
            String family = slash < 0 || rest.indexOf('/') >= 0 ? null : table.getProperty(group.substring(0, slash) + "/*");
            name = family == null ? null : family.replace("*", family.indexOf(':') < 0 ? camel(rest) : rest);
        }
        if (name == null || name.isEmpty()) {
            throw new CrossForgeException("CF2107", "総称 '" + group + "' は " + target + (name == null ? " の対応表にありません" : " で使えません"),
                    "レシピの素材に使えるものと同じ名前にします。例: cf:ingots/tin");
        }
        return name;
    }

    /** {@code red_alloy} を、鉱石辞書の書き方の {@code RedAlloy} にする。 */
    private static String camel(String name) {
        StringBuilder camel = new StringBuilder();
        for (String word : name.split("_")) {
            camel.append(word.isEmpty() ? "" : word.substring(0, 1).toUpperCase(Locale.ROOT) + word.substring(1));
        }
        return camel.toString();
    }
}
