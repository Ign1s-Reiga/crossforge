package net.reiga7953.crossforge2.api;

import java.util.regex.Pattern;

/**
 * 名前空間つきの識別子。ほかの MOD の ID も表せるように、Minecraft が許す文字（小文字、数字、{@code _ . -} と、パスの {@code /}）を受け付ける。
 * この MOD が登録するときに使える名前は、もっと狭い（{@code Registrar} を参照）。
 */
public final class Id {
    private static final Pattern NAMESPACE = Pattern.compile("[a-z0-9_.-]+");
    private static final Pattern PATH = Pattern.compile("[a-z0-9_./-]+");

    private final String namespace;
    private final String path;

    private Id(String namespace, String path) {
        this.namespace = namespace;
        this.path = path;
    }

    /** @throws IllegalArgumentException 使えない文字を含む場合 */
    public static Id of(String namespace, String path) {
        if (namespace == null || !NAMESPACE.matcher(namespace).matches()) {
            throw new IllegalArgumentException("名前空間が不正です: " + namespace);
        }
        if (path == null || !PATH.matcher(path).matches()) {
            throw new IllegalArgumentException("パスが不正です: " + path);
        }
        return new Id(namespace, path);
    }

    /**
     * "namespace:path" 形式の文字列を解釈する。
     *
     * @throws IllegalArgumentException 形式が違うか、使えない文字を含む場合
     */
    public static Id parse(String text) {
        int colon = text == null ? -1 : text.indexOf(':');
        if (colon < 0) {
            throw new IllegalArgumentException("\"namespace:path\" の形式ではありません: " + text);
        }
        return of(text.substring(0, colon), text.substring(colon + 1));
    }

    public String namespace() {
        return namespace;
    }

    public String path() {
        return path;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof Id)) return false;
        Id that = (Id) other;
        return namespace.equals(that.namespace) && path.equals(that.path);
    }

    @Override
    public int hashCode() {
        return 31 * namespace.hashCode() + path.hashCode();
    }

    @Override
    public String toString() {
        return namespace + ":" + path;
    }
}
