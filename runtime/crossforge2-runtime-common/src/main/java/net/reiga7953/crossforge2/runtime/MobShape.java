package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.spi.MobPose;
import net.reiga7953.crossforge2.spi.VertexSink;

import java.util.ArrayList;
import java.util.List;

/**
 * 生き物の形。生成器が {@code entity_models/} の JSON を確かめて書いた、{@code mob_models.properties} の 1 行から作る。
 * 座標は 1/16 ブロックで、足元の中心が 0、上が +Y、前が -Z。回転は 3 行 3 列の行列を、行の順に 9 個並べて表す。
 *
 * @param textures 使える画像の名前。1 つ以上
 */
record MobShape(int textureWidth, int textureHeight, float shadow, List<String> textures, List<Part> parts) {
    /** 歩くときの振れ幅（ラジアン）と速さ。バニラの足と同じ。 */
    private static final float SWING = 1.4f;
    private static final float STEP = 0.6662f;
    /** 羽ばたきの振れ幅（ラジアン）と、1 tick に進む角度。 */
    private static final float FLAP = 0.8f;
    private static final float FLAP_SPEED = 1.2f;
    /** 大きな翼。地上で後ろへ畳む角度と、空中での上げ具合、振れ幅（ラジアン）、1 tick に進む角度。 */
    private static final float WING_FOLD = (float) Math.toRadians(80);
    private static final float WING_LIFT = (float) Math.toRadians(9);
    private static final float WING_SWING = (float) Math.toRadians(29);
    private static final float WING_SPEED = 0.35f;

    enum Motion { NONE, LOOK, WALK, FLAP, WING }

    /**
     * @param rotation 動かす前の回転
     * @param phase    歩くときのずれ。1 で 1 周
     */
    record Part(float x, float y, float z, float[] rotation, Motion motion, float phase, List<Box> boxes) {
    }

    /** @param x pivot から見た、いちばん小さい角 */
    record Box(float x, float y, float z, int width, int height, int depth, int u, int v) {
    }

    /**
     * 形: {@code 幅 高さ 影 画像,画像;部品;部品}。部品は {@code pivot 3 つ 回転 3 つ 動き ずれ:箱,箱}、箱は {@code 角 3 つ 大きさ 3 つ u v}。
     *
     * @throws RuntimeException 読めない形
     */
    static MobShape parse(String text) {
        String[] sections = text.split(";");
        String[] head = sections[0].split(" ");
        List<Part> parts = new ArrayList<>();
        for (int i = 1; i < sections.length; i++) {
            int colon = sections[i].indexOf(':');
            String[] part = sections[i].substring(0, colon).split(" ");
            List<Box> boxes = new ArrayList<>();
            for (String line : sections[i].substring(colon + 1).split(",")) {
                String[] box = line.split(" ");
                boxes.add(new Box(Float.parseFloat(box[0]), Float.parseFloat(box[1]), Float.parseFloat(box[2]), Integer.parseInt(box[3]),
                        Integer.parseInt(box[4]), Integer.parseInt(box[5]), Integer.parseInt(box[6]), Integer.parseInt(box[7])));
            }
            float[] rotation = times(aroundZ(radians(part[5])), times(aroundY(radians(part[4])), aroundX(radians(part[3]))));
            parts.add(new Part(Float.parseFloat(part[0]), Float.parseFloat(part[1]), Float.parseFloat(part[2]), rotation,
                    Motion.valueOf(part[6]), Float.parseFloat(part[7]), List.copyOf(boxes)));
        }
        return new MobShape(Integer.parseInt(head[0]), Integer.parseInt(head[1]), Float.parseFloat(head[2]), List.of(head[3].split(",")), List.copyOf(parts));
    }

    private static float radians(String degrees) {
        return (float) Math.toRadians(Float.parseFloat(degrees));
    }

    void draw(MobPose pose, VertexSink out) {
        // バニラと同じく、初めに速く、最後は横向きになるまで倒れる
        float fall = Math.min(1, (float) Math.sqrt(pose.dying() * 1.6f)) * (float) (Math.PI / 2);
        float[] body = times(aroundY((float) Math.toRadians(180 - pose.bodyYaw())), aroundZ(fall));
        float scale = (pose.baby() ? 0.5f : 1) * pose.scale() / 16;
        for (Part part : parts) {
            float[] turn = times(body, times(motion(part, pose), part.rotation()));
            float[] pivot = apply(body, part.x() * scale, part.y() * scale, part.z() * scale);
            for (Box box : part.boxes()) {
                draw(box, turn, pivot, scale, out);
            }
        }
    }

    private static float[] motion(Part part, MobPose pose) {
        switch (part.motion()) {
            case LOOK:
                return times(aroundY((float) -Math.toRadians(pose.headYaw())), aroundX((float) -Math.toRadians(pose.headPitch())));
            case WALK:
                return aroundX((float) Math.cos(pose.walkPosition() * STEP + part.phase() * 2 * Math.PI) * SWING * pose.walkSpeed());
            case FLAP:
                return aroundZ(pose.onGround() ? 0 : Math.signum(part.x()) * FLAP * (1 + (float) Math.sin(pose.age() * FLAP_SPEED)));
            case WING:
                return pose.onGround() ? aroundY(-Math.signum(part.x()) * WING_FOLD)
                        : aroundZ(Math.signum(part.x()) * (WING_LIFT + WING_SWING * (float) Math.sin(pose.age() * WING_SPEED)));
            default:
                return aroundX(0);
        }
    }

    /** 画像の並べ方はバニラと同じ。下の段が東、北、西、南、上の段が、北の上に上の面、その右に下の面。 */
    private void draw(Box box, float[] turn, float[] pivot, float scale, VertexSink out) {
        float x0 = box.x() * scale;
        float y0 = box.y() * scale;
        float z0 = box.z() * scale;
        float x1 = x0 + box.width() * scale;
        float y1 = y0 + box.height() * scale;
        float z1 = z0 + box.depth() * scale;
        int u = box.u();
        int v = box.v();
        int w = box.width();
        int h = box.height();
        int d = box.depth();
        Face face = new Face(turn, pivot, out);
        face.quad(u, v + d, d, h, 1, 0, 0, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0);
        face.quad(u + d, v + d, w, h, 0, 0, -1, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0);
        face.quad(u + d + w, v + d, d, h, -1, 0, 0, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1);
        face.quad(u + 2 * d + w, v + d, w, h, 0, 0, 1, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1);
        face.quad(u + d, v, w, d, 0, 1, 0, x1, y1, z1, x1, y1, z0, x0, y1, z0, x0, y1, z1);
        // 下の面だけは、画像が裏返しになる。上から透かして見た向き
        face.quad(u + d + w, v + d, w, -d, 0, -1, 0, x1, y0, z0, x1, y0, z1, x0, y0, z1, x0, y0, z0);
    }

    private final class Face {
        private final float[] turn;
        private final float[] pivot;
        private final VertexSink out;

        Face(float[] turn, float[] pivot, VertexSink out) {
            this.turn = turn;
            this.pivot = pivot;
            this.out = out;
        }

        /** @param xyz 画像の左上、左下、右下、右上にあたる角 */
        void quad(int u, int v, int width, int height, float nx, float ny, float nz, float... xyz) {
            float[] normal = apply(turn, nx, ny, nz);
            for (int i = 0; i < 4; i++) {
                float[] at = apply(turn, xyz[i * 3], xyz[i * 3 + 1], xyz[i * 3 + 2]);
                out.vertex(at[0] + pivot[0], at[1] + pivot[1], at[2] + pivot[2],
                        (float) (i < 2 ? u : u + width) / textureWidth, (float) (i == 0 || i == 3 ? v : v + height) / textureHeight,
                        normal[0], normal[1], normal[2]);
            }
        }
    }

    // ---- 回転

    private static float[] aroundX(float angle) {
        float s = (float) Math.sin(angle);
        float c = (float) Math.cos(angle);
        return new float[] {1, 0, 0, 0, c, -s, 0, s, c};
    }

    private static float[] aroundY(float angle) {
        float s = (float) Math.sin(angle);
        float c = (float) Math.cos(angle);
        return new float[] {c, 0, s, 0, 1, 0, -s, 0, c};
    }

    private static float[] aroundZ(float angle) {
        float s = (float) Math.sin(angle);
        float c = (float) Math.cos(angle);
        return new float[] {c, -s, 0, s, c, 0, 0, 0, 1};
    }

    /** b のあとに a で回す。 */
    private static float[] times(float[] a, float[] b) {
        float[] product = new float[9];
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                product[row * 3 + column] = a[row * 3] * b[column] + a[row * 3 + 1] * b[3 + column] + a[row * 3 + 2] * b[6 + column];
            }
        }
        return product;
    }

    private static float[] apply(float[] turn, float x, float y, float z) {
        return new float[] {turn[0] * x + turn[1] * y + turn[2] * z, turn[3] * x + turn[4] * y + turn[5] * z, turn[6] * x + turn[7] * y + turn[8] * z};
    }
}
