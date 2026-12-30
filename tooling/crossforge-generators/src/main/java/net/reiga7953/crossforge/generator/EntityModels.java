package net.reiga7953.crossforge.generator;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.reiga7953.crossforge.generator.NeutralResources.Kind;
import net.reiga7953.crossforge.generator.NeutralResources.Resource;
import net.reiga7953.crossforge.project.Diagnostic;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** 生き物のモデル。どのターゲットでも同じ一覧にし、CrossForge のランタイムが読んで頂点を計算する。1 行の形は、ランタイムの MobShape と同じ。画像は {@link Models} が写す。 */
final class EntityModels implements Generator {
    private static final int MAX_PARTS = 32;
    private static final int MAX_BOXES = 128;
    /** 座標の上限。16 ブロック。 */
    private static final BigDecimal FAR = BigDecimal.valueOf(256);
    private static final String EXAMPLE = "例: { \"texture_size\": [64, 32], \"textures\": [\"white\"], \"shadow\": 0.3, "
            + "\"parts\": [{ \"pivot\": [0, 9, -3], \"motion\": \"look\", \"boxes\": [{ \"from\": [-1.5, -1, -2], \"to\": [1.5, 5, 1], \"uv\": [0, 12] }] }] }";

    @Override
    public void generate(Generation gen) throws IOException {
        StringBuilder list = new StringBuilder();
        for (Resource model : gen.resources().all(Kind.ENTITY_MODEL)) {
            list.append(model.name()).append('=').append(new Reader(gen, model).read()).append('\n');
        }
        if (!list.isEmpty()) {
            gen.files().write(gen.metaInf("mob_models.properties"), "# 生き物=画像の幅 高さ 影 画像;部品:箱,箱;部品:箱\n" + list);
        }
    }

    /** 1 つのファイル。誤りがあっても読み進めて、まとめて知らせる。 */
    private record Reader(Generation gen, Resource model) {
        String read() throws IOException {
            JsonObject json = model.json();
            onlyKeys(json, "$", "texture_size", "textures", "shadow", "parts");
            List<Integer> size = integers(json, "$", "texture_size", 2, 1, 4096, "画像の幅と高さ（点）");
            StringBuilder line = new StringBuilder(spaced(size)).append(' ').append(number(json, "$", "shadow", BigDecimal.ZERO, BigDecimal.valueOf(8), "影の半径（ブロック）"))
                    .append(' ').append(String.join(",", textures(json, size)));
            if (!(json.get("parts") instanceof JsonArray parts) || parts.isEmpty() || parts.size() > MAX_PARTS) {
                problem("$.parts", "parts には、1 から " + MAX_PARTS + " 個の部品を [ ] で並べます");
                return line.toString();
            }
            int boxes = 0;
            for (int i = 0; i < parts.size(); i++) {
                if (!(parts.get(i) instanceof JsonObject part)) {
                    problem("$.parts[" + i + "]", "部品は { } で書きます");
                    continue;
                }
                boxes += part.get("boxes") instanceof JsonArray array ? array.size() : 0;
                line.append(';').append(part(part, "$.parts[" + i + "]", size));
            }
            if (boxes > MAX_BOXES) {
                problem("$.parts", "箱は、全部で " + MAX_BOXES + " 個までです: " + boxes);
            }
            return line.toString();
        }

        private List<String> textures(JsonObject json, List<Integer> size) throws IOException {
            List<String> names = new ArrayList<>();
            if (json.get("textures") instanceof JsonArray array) {
                array.forEach(name -> names.add(name instanceof JsonPrimitive text && text.isString() ? text.getAsString() : ""));
            }
            if (names.isEmpty() || !names.stream().allMatch(name -> name.matches("[a-z0-9_]+"))) {
                problem("$.textures", "textures には、画像の名前を 1 つ以上並べます。使えるのは、小文字、数字、アンダースコアだけです");
                return names;
            }
            for (int i = 0; i < names.size(); i++) {
                String path = "entity/" + model.name() + "/" + names.get(i);
                Resource texture = gen.resources().all(Kind.TEXTURE).stream().filter(found -> found.name().equals(path)).findFirst().orElse(null);
                String at = "$.textures[" + i + "]";
                if (texture == null) {
                    problem(at, "画像 " + names.get(i) + " がありません。src/common/resources/crossforge/textures/" + path + ".png に置きます");
                } else if (!fits(Files.readAllBytes(texture.file()), size)) {
                    problem(at, "画像 " + names.get(i) + " の大きさが、texture_size の整数倍ではありません");
                }
            }
            return names;
        }

        /** PNG の幅と高さは、どのファイルでも 16 バイト目から並んでいる。 */
        private static boolean fits(byte[] png, List<Integer> size) {
            if (png.length < 24) {
                return false;
            }
            int width = ByteBuffer.wrap(png).getInt(16);
            int height = ByteBuffer.wrap(png).getInt(20);
            int scale = width / size.get(0);
            return scale > 0 && width == scale * size.get(0) && height == scale * size.get(1);
        }

        private String part(JsonObject part, String at, List<Integer> size) {
            onlyKeys(part, at, "pivot", "rotation", "motion", "phase", "boxes");
            String pivot = spaced(numbers(part, at, "pivot"));
            String rotation = part.has("rotation") ? spaced(numbers(part, at, "rotation")) : "0 0 0";
            String motion = part.has("motion") ? part.get("motion").toString().replace("\"", "") : "none";
            if (!motion.matches("none|look|walk|flap|wing") || motion.equals("none") && part.has("motion")) {
                problem(at + ".motion", "motion は look、walk、flap、wing のどれかにします。動かないなら書きません: " + part.get("motion"));
            }
            if (part.has("phase") && !motion.equals("walk")) {
                problem(at + ".phase", "phase は、motion が walk の部品にだけ書けます");
            }
            String phase = part.has("phase") ? number(part, at, "phase", BigDecimal.ZERO, BigDecimal.ONE, "歩くときのずれ") : "0";
            List<String> boxes = new ArrayList<>();
            if (part.get("boxes") instanceof JsonArray array && !array.isEmpty()) {
                for (int i = 0; i < array.size(); i++) {
                    if (array.get(i) instanceof JsonObject box) {
                        boxes.add(box(box, at + ".boxes[" + i + "]", size));
                    } else {
                        problem(at + ".boxes[" + i + "]", "箱は { } で書きます");
                    }
                }
            } else {
                problem(at + ".boxes", "boxes には、箱を 1 つ以上並べます");
            }
            return pivot + " " + rotation + " " + motion.toUpperCase(Locale.ROOT) + " " + phase + ":" + String.join(",", boxes);
        }

        private String box(JsonObject box, String at, List<Integer> size) {
            onlyKeys(box, at, "from", "to", "uv");
            List<BigDecimal> from = numbers(box, at, "from");
            List<BigDecimal> to = numbers(box, at, "to");
            List<Integer> uv = integers(box, at, "uv", 2, 0, 4096, "展開図の左上");
            int[] sizes = new int[3];
            for (int axis = 0; axis < 3; axis++) {
                BigDecimal length = to.get(axis).subtract(from.get(axis));
                if (length.signum() <= 0 || length.stripTrailingZeros().scale() > 0) {
                    problem(at, "箱の大きさは、x、y、z とも 1 以上の整数にします: " + spaced(from) + " から " + spaced(to));
                    return "";
                }
                sizes[axis] = length.intValueExact();
            }
            int right = uv.get(0) + 2 * (sizes[0] + sizes[2]);
            int bottom = uv.get(1) + sizes[1] + sizes[2];
            if (right > size.get(0) || bottom > size.get(1)) {
                problem(at + ".uv", "箱の展開図が画像の外に出ます。右下は " + right + ", " + bottom + " です");
            }
            return spaced(from) + " " + sizes[0] + " " + sizes[1] + " " + sizes[2] + " " + spaced(uv);
        }

        // ---- 値の読み取り。誤りなら、知らせてから、続けられる値を返す

        private List<BigDecimal> numbers(JsonObject json, String at, String key) {
            if (json.get(key) instanceof JsonArray array && array.size() == 3 && array.asList().stream().allMatch(value -> decimal(value, FAR.negate(), FAR) != null)) {
                return array.asList().stream().map(JsonElement::getAsBigDecimal).toList();
            }
            problem(at + "." + key, key + " には、-256 から 256 の数を 3 つ（x、y、z）並べます: " + json.get(key));
            return List.of(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        }

        private List<Integer> integers(JsonObject json, String at, String key, int count, int min, int max, String meaning) {
            if (json.get(key) instanceof JsonArray array && array.size() == count && array.asList().stream()
                    .map(value -> decimal(value, BigDecimal.valueOf(min), BigDecimal.valueOf(max))).allMatch(value -> value != null && value.stripTrailingZeros().scale() <= 0)) {
                return array.asList().stream().map(value -> value.getAsBigDecimal().intValueExact()).toList();
            }
            problem(at + "." + key, key + " には、" + meaning + "を、" + min + " から " + max + " の整数で " + count + " つ並べます: " + json.get(key));
            // 続きの検査で、別の誤りを作らない値
            return Collections.nCopies(count, min == 0 ? 0 : max);
        }

        private String number(JsonObject json, String at, String key, BigDecimal min, BigDecimal max, String meaning) {
            BigDecimal value = decimal(json.get(key), min, max);
            if (value == null) {
                problem(at + "." + key, key + " には、" + meaning + "を、" + min + " から " + max + " の数で書きます: " + json.get(key));
                return "0";
            }
            return plain(value);
        }

        private static BigDecimal decimal(JsonElement element, BigDecimal min, BigDecimal max) {
            if (!(element instanceof JsonPrimitive value) || !value.isNumber()) {
                return null;
            }
            BigDecimal number = value.getAsBigDecimal();
            return number.compareTo(min) >= 0 && number.compareTo(max) <= 0 ? number : null;
        }

        private static String spaced(List<? extends Number> numbers) {
            return numbers.stream().map(number -> plain(new BigDecimal(number.toString()))).collect(Collectors.joining(" "));
        }

        private static String plain(BigDecimal number) {
            return number.signum() == 0 ? "0" : number.stripTrailingZeros().toPlainString();
        }

        private void onlyKeys(JsonObject json, String at, String... supported) {
            for (String key : json.keySet()) {
                if (!List.of(supported).contains(key)) {
                    problem(at + "." + key, "項目 \"" + key + "\" には対応していません。使える項目: " + String.join(", ", supported));
                }
            }
        }

        private void problem(String at, String message) {
            gen.diagnostics().add(Diagnostic.error("CF1307", message, model.atPath(at), EXAMPLE));
        }
    }
}
