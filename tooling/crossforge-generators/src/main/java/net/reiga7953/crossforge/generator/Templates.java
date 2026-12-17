package net.reiga7953.crossforge.generator;

/** 生成するテキストの組み立て。 */
final class Templates {
    private Templates() {
    }

    /** {{名前}} を値に置き換える。引数は名前と値を交互に並べる。 */
    static String fill(String template, String... namesAndValues) {
        String text = template;
        for (int i = 0; i < namesAndValues.length; i += 2) {
            String placeholder = "{{" + namesAndValues[i] + "}}";
            if (!text.contains(placeholder)) {
                throw new IllegalArgumentException("ひな形に " + placeholder + " がありません");
            }
            text = text.replace(placeholder, namesAndValues[i + 1]);
        }
        if (text.contains("{{")) {
            throw new IllegalArgumentException("値を渡していない箇所があります: " + text.substring(text.indexOf("{{")));
        }
        return text;
    }

    /** Kotlin の文字列リテラルの中に置ける形にする。 */
    static String kotlin(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$");
    }
}
