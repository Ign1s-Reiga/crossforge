package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.blockentity.Beam;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.spi.BeamQuads;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 光線の検査、送る形、描く形。送る形は、1 本につき 8 つの整数を空白で区切ったもの。
 * 初めの 6 つはブロックの角から両端までの差、次が太さで、どれも 1/256 ブロック単位。最後が色。
 */
final class Beams {
    private static final int MAX_BEAMS = 16;
    private static final double RANGE = 32;
    private static final int UNIT = 256;
    private static final int NUMBERS = 8;
    /** 送る形の長さの上限。数は符号を入れて 8 文字まで。 */
    private static final int MAX_LENGTH = MAX_BEAMS * NUMBERS * 9;

    private Beams() {
    }

    static String write(BlockPosition pos, List<Beam> beams) {
        if (beams.size() > MAX_BEAMS) {
            throw new IllegalArgumentException("1 つのブロックが出せる光線は " + MAX_BEAMS + " 本までです: " + beams.size());
        }
        return beams.stream().map(beam -> end(pos, beam.from()) + " " + end(pos, beam.to()) + " " + Math.round(beam.width() * UNIT) + " " + beam.rgb())
                .collect(Collectors.joining(" "));
    }

    private static String end(BlockPosition pos, Position end) {
        double x = end.x() - pos.x();
        double y = end.y() - pos.y();
        double z = end.z() - pos.z();
        double distance = Math.sqrt((x - 0.5) * (x - 0.5) + (y - 0.5) * (y - 0.5) + (z - 0.5) * (z - 0.5));
        if (!(distance <= RANGE)) {
            throw new IllegalArgumentException("光線の端は、ブロックの中心から " + RANGE + " ブロックまでです: " + end);
        }
        return Math.round(x * UNIT) + " " + Math.round(y * UNIT) + " " + Math.round(z * UNIT);
    }

    /** @return サーバーから届いたものが {@link #write} の形でなければ null */
    static List<BeamQuads> read(String text) {
        if (text.isEmpty()) {
            return List.of();
        }
        String[] parts = text.length() > MAX_LENGTH ? new String[0] : text.split(" ");
        if (parts.length == 0 || parts.length % NUMBERS != 0 || parts.length > MAX_BEAMS * NUMBERS) {
            return null;
        }
        int[] numbers = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            int kind = i % NUMBERS;
            int min = kind < 6 ? (int) ((0.5 - RANGE) * UNIT) : kind == 6 ? UNIT / 16 : 0;
            int max = kind < 6 ? (int) ((0.5 + RANGE) * UNIT) : kind == 6 ? UNIT : 0xFFFFFF;
            try {
                numbers[i] = Integer.parseInt(parts[i]);
            } catch (NumberFormatException e) {
                return null;
            }
            if (numbers[i] < min || numbers[i] > max) {
                return null;
            }
        }
        List<BeamQuads> quads = new ArrayList<>();
        for (int i = 0; i < numbers.length; i += NUMBERS) {
            double[] from = {numbers[i], numbers[i + 1], numbers[i + 2]};
            double[] to = {numbers[i + 3], numbers[i + 4], numbers[i + 5]};
            // 長さの無いものは向きが決まらないので、描かない
            if (from[0] != to[0] || from[1] != to[1] || from[2] != to[2]) {
                quads.add(new BeamQuads(prism(from, to, numbers[i + 6]), numbers[i + 7]));
            }
        }
        return List.copyOf(quads);
    }

    /** 四角い柱の 6 面。単位は 1/256 ブロックで受け取り、ブロックに直して返す。 */
    private static float[] prism(double[] from, double[] to, int width) {
        double[] along = scaled(new double[] {to[0] - from[0], to[1] - from[1], to[2] - from[2]}, 1);
        // 横に伸びる光線の面を、ブロックの面とそろえる。ほぼ真上と真下では、上を基準にできない
        double[] right = scaled(cross(along, Math.abs(along[1]) > 0.99 ? new double[] {1, 0, 0} : new double[] {0, 1, 0}), width / 2.0);
        double[] up = cross(along, right);
        // 進む向きから見て反時計回りの、4 つの角
        double[][] corners = new double[8][];
        for (int i = 0; i < 4; i++) {
            int r = i < 2 ? 1 : -1;
            int u = i == 1 || i == 2 ? 1 : -1;
            for (int end = 0; end < 2; end++) {
                double[] base = end == 0 ? from : to;
                corners[end * 4 + i] = new double[] {base[0] + r * right[0] + u * up[0], base[1] + r * right[1] + u * up[1], base[2] + r * right[2] + u * up[2]};
            }
        }
        int[] order = {0, 1, 5, 4, 1, 2, 6, 5, 2, 3, 7, 6, 3, 0, 4, 7, 4, 5, 6, 7, 3, 2, 1, 0};
        float[] xyz = new float[order.length * 3];
        for (int i = 0; i < xyz.length; i++) {
            xyz[i] = (float) (corners[order[i / 3]][i % 3] / UNIT);
        }
        return xyz;
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double[] scaled(double[] a, double length) {
        double scale = length / Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]);
        return new double[] {a[0] * scale, a[1] * scale, a[2] * scale};
    }
}
