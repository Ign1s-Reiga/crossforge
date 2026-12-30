package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.spi.MobPose;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 頂点の計算。面は外から見て反時計回りで、向きは体の動きに付いて行く。 */
class MobShapeTest {
    /** 北を向いて立っている大人。モデルの座標と、ワールドの向きが同じになる。 */
    private static final MobPose NORTH = pose(180, 0, 0, 0, false);
    /** 幅 2、高さ 4、奥行き 6。画像の左上は (8, 0)。 */
    private static final String BOX = "0 0 0 0 0 0 %s:-1 0 -3 2 4 6 8 0";

    private static MobPose pose(float bodyYaw, float headYaw, float headPitch, float dying, boolean baby) {
        return new MobPose(bodyYaw, headYaw, headPitch, 0, 1, 0, dying, baby, true, 1);
    }

    /** x、y、z、u、v、法線の 8 個を、1/16 ブロックと画像の点の単位に直したもの。 */
    private static List<float[]> draw(String parts, MobPose pose) {
        List<float[]> vertices = new ArrayList<>();
        MobShape.parse("64 32 0.3 a;" + parts).draw(pose, (x, y, z, u, v, nx, ny, nz) ->
                vertices.add(new float[] {x * 16, y * 16, z * 16, u * 64, v * 32, nx, ny, nz}));
        return vertices;
    }

    /** 真ん中の点。 */
    private static float[] middle(List<float[]> vertices) {
        float[] middle = new float[3];
        vertices.forEach(vertex -> {
            for (int i = 0; i < 3; i++) {
                middle[i] += vertex[i] / vertices.size();
            }
        });
        return middle;
    }

    private static void assertAt(float x, float y, float z, float[] vertex) {
        assertArrayEquals(new float[] {x, y, z}, new float[] {vertex[0], vertex[1], vertex[2]}, 0.01f);
    }

    @Test
    void windsEveryFaceCounterClockwise() {
        for (MobPose pose : List.of(NORTH, pose(37, 20, 30, 0.2f, true))) {
            List<float[]> vertices = draw(BOX.formatted("LOOK 0") + ";3 9 1 10 20 30 FLAP 0:0 -2 -1 1 3 2 0 0", pose);
            assertEquals(2 * 6 * 4, vertices.size());
            for (int face = 0; face < vertices.size(); face += 4) {
                float[] a = vertices.get(face);
                float[] b = vertices.get(face + 1);
                float[] c = vertices.get(face + 2);
                float[] cross = {
                        (b[1] - a[1]) * (c[2] - b[2]) - (b[2] - a[2]) * (c[1] - b[1]),
                        (b[2] - a[2]) * (c[0] - b[0]) - (b[0] - a[0]) * (c[2] - b[2]),
                        (b[0] - a[0]) * (c[1] - b[1]) - (b[1] - a[1]) * (c[0] - b[0])};
                float length = (float) Math.sqrt(cross[0] * cross[0] + cross[1] * cross[1] + cross[2] * cross[2]);
                assertArrayEquals(new float[] {cross[0] / length, cross[1] / length, cross[2] / length}, new float[] {a[5], a[6], a[7]}, 0.001f, "面 " + face / 4);
            }
        }
    }

    /** 展開図の並べ方。前の面の左上は、向かって左、つまり東の上の角。 */
    @Test
    void unfoldsLikeVanilla() {
        List<float[]> vertices = draw(BOX.formatted("NONE 0"), NORTH);
        String[] corners = new String[6];
        for (int face = 0; face < 6; face++) {
            float left = 99;
            float top = 99;
            float right = 0;
            float bottom = 0;
            for (float[] vertex : vertices.subList(face * 4, face * 4 + 4)) {
                left = Math.min(left, vertex[3]);
                right = Math.max(right, vertex[3]);
                top = Math.min(top, vertex[4]);
                bottom = Math.max(bottom, vertex[4]);
            }
            corners[face] = Math.round(left) + "," + Math.round(top) + "-" + Math.round(right) + "," + Math.round(bottom);
        }
        assertArrayEquals(new String[] {"8,6-14,10", "14,6-16,10", "16,6-22,10", "22,6-24,10", "14,0-16,6", "16,0-18,6"}, corners, "東、北、西、南、上、下");
        float[] front = vertices.get(4);
        assertAt(1, 4, -3, front);
        assertEquals(14, front[3], 0.01f);
        assertEquals(6, front[4], 0.01f);
        for (float[] vertex : vertices.subList(16, 24)) {
            assertEquals(vertex[2] < 0 ? 6 : 0, vertex[4], 0.01f, "上と下の面は、前の側が画像の下");
            assertEquals(vertex[0] > 0, vertex[3] == 14 || vertex[1] == 0 && vertex[3] == 16, "東が画像の左");
        }
    }

    @Test
    void turnsWithTheBodyAndTheHead() {
        String nose = "0 8 0 0 0 0 LOOK 0:-1 -1 -9 2 2 2 0 0";
        assertAt(0, 8, -8, middle(draw(nose, NORTH)));
        assertAt(0, 8, 8, middle(draw(nose, pose(0, 0, 0, 0, false))));
        assertAt(-8, 8, 0, middle(draw(nose, pose(90, 0, 0, 0, false))));
        assertAt(8, 8, 0, middle(draw(nose, pose(180, 90, 0, 0, false))));
        assertAt(0, 0, 0, middle(draw(nose, pose(180, 0, 90, 0, false))));
        assertAt(0, 4, -4, middle(draw(nose, pose(180, 0, 0, 0, true))));
    }

    @Test
    void growsWithTheStage() {
        String nose = "0 8 0 0 0 0 LOOK 0:-1 -1 -9 2 2 2 0 0";
        assertAt(0, 20, -20, middle(draw(nose, new MobPose(180, 0, 0, 0, 0, 0, 0, false, true, 2.5f))));
        assertAt(0, 10, -10, middle(draw(nose, new MobPose(180, 0, 0, 0, 0, 0, 0, true, true, 2.5f))));
    }

    @Test
    void swingsFlapsAndFalls() {
        String leg = "2 8 0 0 0 0 WALK %s:-1 -8 -1 2 2 2 0 0";
        float forward = middle(draw(leg.formatted("0"), NORTH))[2];
        assertTrue(Math.abs(forward) > 6);
        assertEquals(-forward, middle(draw(leg.formatted("0.5"), NORTH))[2], 0.01f, "半周ずれた足は、逆に出る");

        MobPose flying = new MobPose(180, 0, 0, 0, 0, 0, 0, false, false, 1);
        assertTrue(middle(draw("2 8 0 0 0 0 FLAP 0:0 -6 -1 1 6 2 0 0", flying))[0] > 3);
        assertTrue(middle(draw("-2 8 0 0 0 0 FLAP 0:-1 -6 -1 1 6 2 0 0", flying))[0] < -3);
        assertAt(2.5f, 5, 0, middle(draw("2 8 0 0 0 0 FLAP 0:0 -6 -1 1 6 2 0 0", NORTH)));

        // 翼の先は、地上では後ろ、空中では外と少し上。左右で逆になる
        for (int side : new int[] {1, -1}) {
            String wing = 2 * side + " 8 0 0 0 0 WING 0:" + (side > 0 ? "9" : "-11") + " -1 -1 2 2 2 0 0";
            float angle = (float) Math.toRadians(80);
            assertAt(side * (2 + 10 * (float) Math.cos(angle)), 8, 10 * (float) Math.sin(angle), middle(draw(wing, NORTH)));
            float lift = (float) Math.toRadians(9);
            assertAt(side * (2 + 10 * (float) Math.cos(lift)), 8 + 10 * (float) Math.sin(lift), 0, middle(draw(wing, flying)));
        }

        assertAt(-8, 0, 0, middle(draw("0 8 0 0 0 0 NONE 0:-1 -1 -1 2 2 2 0 0", pose(180, 0, 0, 1, false))));
        assertAt(8, 0, 0, middle(draw("0 0 0 0 0 -90 NONE 0:-1 7 -1 2 2 2 0 0", NORTH)));
    }
}
