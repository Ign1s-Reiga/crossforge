package net.reiga7953.crossforge.generator;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 生成するテキストの組み立て。 */
final class Templates {
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{(.*?)}}");

    private Templates() {
    }

    /**
     * {{名前}} を値に置き換える。引数は名前と値を交互に並べる。
     * ひな形を 1 回だけ走査するので、値に {{ が含まれていても、そのまま埋め込む。
     */
    static String fill(String template, String... namesAndValues) {
        Map<String, String> values = new HashMap<>();
        for (int i = 0; i < namesAndValues.length; i += 2) {
            values.put(namesAndValues[i], namesAndValues[i + 1]);
        }
        Set<String> unused = new HashSet<>(values.keySet());
        Matcher placeholder = PLACEHOLDER.matcher(template);
        StringBuilder text = new StringBuilder();
        while (placeholder.find()) {
            String value = values.get(placeholder.group(1));
            if (value == null) {
                throw new IllegalArgumentException("値を渡していない箇所があります: " + placeholder.group());
            }
            unused.remove(placeholder.group(1));
            placeholder.appendReplacement(text, Matcher.quoteReplacement(value));
        }
        placeholder.appendTail(text);
        if (!unused.isEmpty()) {
            throw new IllegalArgumentException("ひな形に {{" + unused.iterator().next() + "}} がありません");
        }
        return text.toString();
    }

    /** Kotlin の文字列リテラルの中に置ける形にする。 */
    static String kotlin(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$");
    }
}
