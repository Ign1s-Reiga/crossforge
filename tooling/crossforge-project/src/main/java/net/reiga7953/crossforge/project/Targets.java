package net.reiga7953.crossforge.project;

import org.tomlj.Toml;
import org.tomlj.TomlParseResult;
import org.tomlj.TomlTable;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * gradle/targets.toml のターゲットの一覧と規則（設計書 25 章）。範囲の書き方を読むのは、ツールではここだけ。
 * 同じ書き方を runtime/settings.gradle.kts も読むので、変えるときは両方を直す。
 */
public final class Targets {
    private static final Pattern KEY = Pattern.compile("(?:([a-z]+) )?(\\d+(?:\\.\\d+)*)(?:(\\+)|-(\\d+(?:\\.\\d+)*))?");
    private static final TomlTable TABLE = read();
    private static final List<String> IDS = List.copyOf(TABLE.getTable("targets").keySet());

    private Targets() {
    }

    private static TomlTable read() {
        try (InputStream in = Targets.class.getResourceAsStream("/crossforge/targets.toml")) {
            TomlParseResult toml = Toml.parse(in);
            if (toml.hasErrors()) {
                throw new IllegalStateException("targets.toml を読み込めません: " + toml.errors());
            }
            return toml;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** 使えるターゲット。targets.toml に書いた順。 */
    public static List<String> ids() {
        return IDS;
    }

    /** ローダーの版。例: 43.5.2 */
    public static String version(String target) {
        return TABLE.getTable("targets").getTable(List.of(target)).getString("version");
    }

    /**
     * ターゲットに合う規則の値。文字列、真偽値、Long のどれか。
     *
     * @throws IllegalStateException 合う規則が、ちょうど 1 つでない場合
     */
    public static Object rule(String name, String target) {
        return pick(TABLE.getTable("rules." + name).toMap(), target)
                .orElseThrow(() -> new IllegalStateException("targets.toml の rules." + name + " に、" + target + " に合う規則がありません"));
    }

    /**
     * 範囲をキーに持つ表の 1 行から、ターゲットに合う値を選ぶ。キー "*" は、ほかのキーに合わないターゲットすべてに当たる。
     *
     * @throws IllegalStateException 2 つ以上のキーに合う場合
     */
    public static <T> Optional<T> pick(Map<String, T> cells, String target) {
        List<String> keys = cells.keySet().stream().filter(key -> !key.equals("*") && contains(key, target)).toList();
        if (keys.size() > 1) {
            throw new IllegalStateException(target + " に合う範囲が 2 つ以上あります: " + keys);
        }
        return Optional.ofNullable(cells.get(keys.isEmpty() ? "*" : keys.get(0)));
    }

    /** "neoforge 1.20.5+" のようなキーに、ターゲットが入るか。どのターゲットにも合わない書き間違いを見逃さないよう、形が違えば例外にする。 */
    public static boolean contains(String key, String target) {
        Matcher matcher = KEY.matcher(key);
        if (!matcher.matches() || matcher.group(1) != null && IDS.stream().noneMatch(id -> id.startsWith(matcher.group(1) + "-"))
                || matcher.group(4) != null && compare(matcher.group(2), matcher.group(4)) >= 0) {
            throw new IllegalStateException("範囲の書き方が違います: \"" + key + "\"。例: \"1.18-1.20.4\"、\"26.1+\"、\"1.17.1\"、\"neoforge 1.20.5+\"");
        }
        int dash = target.indexOf('-');
        String minecraft = target.substring(dash + 1);
        String from = matcher.group(2);
        String to = matcher.group(4) == null ? from : matcher.group(4);
        return (matcher.group(1) == null || matcher.group(1).equals(target.substring(0, dash)))
                && compare(minecraft, from) >= 0 && (matcher.group(3) != null || compare(minecraft, to) <= 0);
    }

    /** 数字ごとに比べる。1.19 は 1.19.1 より前。 */
    private static int compare(String a, String b) {
        return Arrays.compare(numbers(a), numbers(b));
    }

    private static int[] numbers(String version) {
        return Arrays.stream(version.split("\\.")).mapToInt(Integer::parseInt).toArray();
    }
}
