package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.Target;
import net.reiga7953.crossforge2.api.registry.CrossBlock;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/** バニラのブロックの中立ID（{@code cf:stone_bricks}）と、実行中のターゲットでの表現の対応。対応表（tooling/crossforge-content-db の blocks.toml）から作って同梱したものを読む。 */
final class BlockTable {
    private final Target target;
    private final Properties table;

    BlockTable(Target target) {
        this.target = target;
        this.table = read("blocks", target);
    }

    /** @param kind 対応表のファイル名 */
    static Properties read(String kind, Target target) {
        Properties table = new Properties();
        try (InputStream in = BlockTable.class.getResourceAsStream("/crossforge2/" + kind + "/" + target + ".properties")) {
            if (in == null) {
                throw new CrossForgeException("CF2003", "ターゲット " + target + " の表 " + kind + " が同梱されていません",
                        "gradle/targets.toml にこのターゲットを足し、ランタイムをビルドし直します");
            }
            table.load(in);
            return table;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** 値の形は {@code minecraft:stonebrick variant=stonebrick}。ID のあとに、種類を決める項目が付くことがある。 */
    CrossBlock resolve(String cfId) {
        String value = table.getProperty(String.valueOf(cfId), "");
        if (value.isEmpty()) {
            throw new CrossForgeException("CF2107", "vanillaBlock('" + cfId + "') は " + target + " で使えません",
                    "対応表 blocks.toml にあるブロックを、cf: から始めて書きます。例: cf:stone_bricks。水と溶岩は使えません");
        }
        String[] parts = value.split(" ");
        Map<String, String> properties = new HashMap<>();
        for (int i = 1; i < parts.length; i++) {
            int equals = parts[i].indexOf('=');
            properties.put(parts[i].substring(0, equals), parts[i].substring(equals + 1));
        }
        Id id = Id.parse(parts[0]);
        return new SimpleBlock(id, SimpleBlockState.foreign(id, properties));
    }
}
