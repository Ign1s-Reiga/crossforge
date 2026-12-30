package net.reiga7953.crossforge2.runtime;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 機械のレシピの JSON の読み取り。オブジェクトは Map、配列は List、整数は Long、ほかの数は Double、残りは String、Boolean、null になる。
 * ゲームに入っている Gson は、版によって受け付ける書き方が違うので使わない（設計書 26 章）。
 */
final class JsonText {
    private static final int MAX_DEPTH = 16;
    private static final Pattern NUMBER = Pattern.compile("-?(0|[1-9][0-9]*)(\\.[0-9]+)?([eE][+-]?[0-9]+)?");

    private final String text;
    private int at;

    private JsonText(String text) {
        this.text = text;
    }

    static Object parse(byte[] utf8) throws RecipeProblem {
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(utf8)).toString();
        } catch (CharacterCodingException e) {
            throw new RecipeProblem("UTF-8 として読めません");
        }
        JsonText json = new JsonText(text);
        if (text.startsWith("\uFEFF")) {
            json.at = 1;
        }
        Object value = json.value(1);
        if (json.next() != 0) {
            throw json.problem("値のあとに余分な文字があります");
        }
        return value;
    }

    private RecipeProblem problem(String message) {
        int line = 1;
        for (int i = 0; i < Math.min(at, text.length()); i++) {
            line += text.charAt(i) == '\n' ? 1 : 0;
        }
        return new RecipeProblem(line + " 行目: " + message);
    }

    /** 空白を飛ばした、次の文字。終わりなら 0。まだ読み進めない。 */
    private char next() {
        while (at < text.length() && " \t\r\n".indexOf(text.charAt(at)) >= 0) {
            at++;
        }
        return at < text.length() ? text.charAt(at) : 0;
    }

    private boolean skip(char expected) {
        if (next() != expected) {
            return false;
        }
        at++;
        return true;
    }

    private void expect(char expected) throws RecipeProblem {
        if (!skip(expected)) {
            throw problem("'" + expected + "' が必要です");
        }
    }

    private Object value(int depth) throws RecipeProblem {
        char first = next();
        if (first == '{' || first == '[') {
            if (depth > MAX_DEPTH) {
                throw problem("入れ子は " + MAX_DEPTH + " 段までです");
            }
            at++;
            return first == '{' ? object(depth) : array(depth);
        }
        if (first == '"') {
            return string();
        }
        for (String word : new String[] {"true", "false", "null"}) {
            if (text.startsWith(word, at)) {
                at += word.length();
                return first == 'n' ? null : (Object) (first == 't');
            }
        }
        Matcher number = NUMBER.matcher(text).region(at, text.length());
        if (!number.lookingAt()) {
            throw problem("値が必要です");
        }
        at = number.end();
        if (number.group(2) == null && number.group(3) == null) {
            try {
                return Long.parseLong(number.group());
            } catch (NumberFormatException e) {
                // long に入らない整数は、どの項目でも範囲の外になる
            }
        }
        return Double.parseDouble(number.group());
    }

    private Map<String, Object> object(int depth) throws RecipeProblem {
        Map<String, Object> object = new LinkedHashMap<>();
        if (skip('}')) {
            return object;
        }
        do {
            if (next() != '"') {
                throw problem("項目の名前を \" で囲んで書きます");
            }
            String key = string();
            if (object.containsKey(key)) {
                throw problem("項目 \"" + key + "\" が 2 つあります");
            }
            expect(':');
            object.put(key, value(depth + 1));
        } while (skip(','));
        expect('}');
        return object;
    }

    private List<Object> array(int depth) throws RecipeProblem {
        List<Object> array = new ArrayList<>();
        if (skip(']')) {
            return array;
        }
        do {
            array.add(value(depth + 1));
        } while (skip(','));
        expect(']');
        return array;
    }

    /** 開きの引用符の位置から読む。 */
    private String string() throws RecipeProblem {
        StringBuilder string = new StringBuilder();
        for (at++; at < text.length(); at++) {
            char c = text.charAt(at);
            if (c == '"') {
                at++;
                return string.toString();
            }
            if (c < ' ') {
                break;
            }
            string.append(c == '\\' ? escaped() : c);
        }
        throw problem("文字列が閉じていません");
    }

    /** \ の位置から読み、その記法の最後の文字で止まる。 */
    private char escaped() throws RecipeProblem {
        at++;
        char c = at < text.length() ? text.charAt(at) : 0;
        int simple = "\"\\/bfnrt".indexOf(c);
        if (simple >= 0) {
            return "\"\\/\b\f\n\r\t".charAt(simple);
        }
        String digits = c == 'u' && at + 5 <= text.length() ? text.substring(at + 1, at + 5) : "";
        if (!digits.matches("[0-9a-fA-F]{4}")) {
            throw problem("\\ のあとの書き方が違います");
        }
        at += 4;
        return (char) Integer.parseInt(digits, 16);
    }
}
