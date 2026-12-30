package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/** 手順と期待値に書く 26.2 でのアイテムの ID と、このターゲットでの ID の対応。コンテンツID対応表から引き、表に無ければ同じとみなす。 */
final class TckNames {
    private static final Map<String, String> LOCAL = new HashMap<>();
    private static final Map<String, String> MODERN = new HashMap<>();

    static {
        String resource = "/crossforge/content/" + CrossForgeRuntime.get().backend().target() + ".tsv";
        try (BufferedReader rows = new BufferedReader(new InputStreamReader(
                TckNames.class.getResourceAsStream(resource), StandardCharsets.UTF_8))) {
            for (String row = rows.readLine(); row != null; row = rows.readLine()) {
                String[] cells = row.split("\t", -1);
                if (cells[0].equals("ITEM")) {
                    String modern = cells[1].replaceFirst("^cf:", "minecraft:");
                    // CrossItemStack.itemId() は、メタデータ値が 0 なら付けない
                    String local = cells[2].replaceFirst("/0$", "");
                    LOCAL.put(modern, local);
                    MODERN.put(local, modern);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private TckNames() {
    }

    /** 対応表のアイテムのうち、このターゲットにあるもの。中立ID を、このターゲットでの ID に対応させる。 */
    static Map<String, String> items() {
        Map<String, String> items = new TreeMap<>();
        LOCAL.forEach((modern, local) -> items.put(modern.replaceFirst("^minecraft:", "cf:"), local));
        return items;
    }

    static String local(String modern) {
        return LOCAL.getOrDefault(modern, modern);
    }

    static String modern(String local) {
        return MODERN.getOrDefault(local, local);
    }
}
