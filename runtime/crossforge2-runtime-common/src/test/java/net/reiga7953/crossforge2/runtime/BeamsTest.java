package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.blockentity.Beam;
import net.reiga7953.crossforge2.api.blockentity.BlockEntities;
import net.reiga7953.crossforge2.api.blockentity.BlockEntityDef;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntityType;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.CrossBlock;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.runtime.FakeGame.FakeBlock;
import net.reiga7953.crossforge2.spi.BeamQuads;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 光線の検査、送り方、描く形。 */
class BeamsTest {
    private static final BlockPosition POS = BlockPosition.of(-30_000_000, 64, 29_999_999);
    private static final Position MIDDLE = POS.center();

    private Handle<CrossBlock> lens;
    private Handle<CrossBlock> plain;
    private Handle<CrossBlockEntityType> lensType;
    private Handle<CrossBlockEntityType> plainType;
    private final FakeGame game = FakeGame.start("examplemod", ctx -> {
        Registrar registrar = ctx.module(Registrar.class);
        BlockEntities blockEntities = ctx.module(BlockEntities.class);
        lens = registrar.block("lens", BlockDef.create(BlockMaterial.METAL));
        plain = registrar.block("plain", BlockDef.create(BlockMaterial.METAL));
        lensType = blockEntities.attach(lens, BlockEntityDef.create().beams().copy());
        plainType = blockEntities.attach(plain, BlockEntityDef.create());
    });

    private static Position at(double x, double y, double z) {
        return Position.of(MIDDLE.x() + x, MIDDLE.y() + y, MIDDLE.z() + z);
    }

    private static Beam beam(double x, double y, double z, double width) {
        return new Beam(MIDDLE, at(x, y, z), 0xBFE0FF, width);
    }

    /** サーバーの内容を、クライアントの別の実体に渡す。 */
    private static void send(FakeBlock from, FakeBlock to) {
        FakeGame.Save packet = new FakeGame.Save();
        from.core.saveSynced(packet.writer());
        to.core.loadSynced(packet);
    }

    @Test
    void sendsOnlyWhatChanged() {
        FakeBlock server = game.place(lens, POS);
        CrossBlockEntity be = lensType.get().at(game.world, POS).get();
        FakeBlock client = game.place(lens, BlockPosition.of(0, 0, 0));
        int sends = server.sends;
        be.setBeams(List.of());
        assertEquals(sends, server.sends, "初めから無い");
        be.setBeams(List.of(beam(5, 0, 0, 0.1), beam(0, 3, 0, 0.5)));
        be.setBeams(List.of(beam(5, 0, 0, 0.1), beam(0, 3, 0, 0.5)));
        assertEquals(sends + 1, server.sends);
        send(server, client);
        List<BeamQuads> quads = client.core.beams();
        assertEquals(2, quads.size());
        assertEquals(0xBFE0FF, quads.get(0).rgb());
        send(server, client);
        assertSame(quads, client.core.beams(), "同じ内容なら作り直さない");
        be.setBeams(List.of());
        assertEquals(sends + 2, server.sends);
        FakeGame.Save packet = new FakeGame.Save();
        server.core.saveSynced(packet.writer());
        // backend は、内容が空だと何も送らない
        assertEquals("", packet.values.get("-beams"), "無くなったことも送る");
        client.core.loadSynced(packet);
        assertEquals(List.of(), client.core.beams());

        be.setBeams(List.of(beam(5, 0, 0, 0.1)));
        FakeGame.Save saved = new FakeGame.Save();
        server.core.save(saved.writer());
        assertFalse(saved.values.toString().contains("beams"), "保存しない");
    }

    @Test
    void refusesBadBeams() {
        game.place(lens, POS);
        CrossBlockEntity be = lensType.get().at(game.world, POS).get();
        be.setBeams(Collections.nCopies(16, beam(0, -32, 0, 1)));
        assertThrows(IllegalArgumentException.class, () -> be.setBeams(Collections.nCopies(17, beam(1, 0, 0, 1))));
        assertThrows(IllegalArgumentException.class, () -> be.setBeams(List.of(beam(32.01, 0, 0, 1))));
        assertThrows(IllegalArgumentException.class, () -> be.setBeams(List.of(beam(20, 20, 20, 1))));
        assertThrows(IllegalArgumentException.class, () -> be.setBeams(List.of(beam(Double.NaN, 0, 0, 1))));
        assertThrows(IllegalArgumentException.class, () -> be.setBeams(List.of(new Beam(at(0, 33, 0), MIDDLE, 0, 1))));
        for (double width : new double[] {0, 0.06, 1.01, Double.NaN}) {
            assertThrows(IllegalArgumentException.class, () -> beam(1, 0, 0, width));
        }
        assertThrows(IllegalArgumentException.class, () -> new Beam(MIDDLE, MIDDLE, -1, 1));
        assertThrows(IllegalArgumentException.class, () -> new Beam(MIDDLE, MIDDLE, 0x1000000, 1));

        game.place(plain, POS);
        CrossBlockEntity other = plainType.get().at(game.world, POS).get();
        assertEquals("CF2204", assertThrows(CrossForgeException.class, () -> other.setBeams(List.of())).code());
    }

    /** 届いたものは、描く前に同じ範囲で調べる。 */
    @Test
    void checksWhatTheServerSent() {
        assertEquals(1, Beams.read("-8064 8320 0 0 0 0 256 16777215").size());
        assertEquals(1, Beams.read("0 0 0 0 0 1 16 0").size());
        assertEquals(List.of(), Beams.read("5 5 5 5 5 5 16 0"), "長さが無い");
        for (String bad : new String[] {" ", "1", "0 0 0 0 0 1 16", "0 0 0 0 0 1 16 0 0", "0 0 0 0 0 1 15 0", "0 0 0 0 0 1 257 0", "0 0 0 0 0 1 16 -1",
                "0 0 0 0 0 1 16 16777216", "-8065 0 0 0 0 0 16 0", "0 0 0 0 0 8321 16 0", "0 0 0 0 0 a 16 0", "0 0 0 0 0 99999999999 16 0",
                String.join(" ", Collections.nCopies(17, "0 0 0 0 0 1 16 0")), " ".repeat(5_000)}) {
            assertNull(Beams.read(bad), bad);
        }
        FakeBlock client = game.place(lens, POS);
        FakeGame.Save packet = new FakeGame.Save();
        packet.writer().putString("-beams", "broken");
        assertThrows(CrossForgeException.class, () -> client.core.loadSynced(packet));
        assertEquals(List.of(), client.core.beams());
    }

    /** どの向きでも、閉じた四角い柱になり、面は外を向く。 */
    @Test
    void drawsAClosedPrismFacingOutwards() {
        List<Position> ends = new ArrayList<>(List.of(Position.of(3, 4, 5), Position.of(-7, 0.5, 2), Position.of(0.01, 20, 0.01), Position.of(1, 7, 0), Position.of(1, 7.2, 0)));
        for (Direction side : Direction.values()) {
            BlockPosition unit = BlockPosition.of(0, 0, 0).offset(side);
            ends.add(Position.of(unit.x() * 4, unit.y() * 4, unit.z() * 4));
        }
        for (Position end : ends) {
            for (double width : new double[] {1 / 16.0, 0.1, 1}) {
                List<BeamQuads> quads = Beams.read(Beams.write(POS, List.of(beam(end.x(), end.y(), end.z(), width))));
                float[] xyz = quads.get(0).xyz();
                assertEquals(72, xyz.length);
                double length = Math.sqrt(end.x() * end.x() + end.y() * end.y() + end.z() * end.z());
                double area = 0;
                double volume = 0;
                for (int quad = 0; quad < 6; quad++) {
                    double[][] p = new double[4][3];
                    for (int i = 0; i < 12; i++) {
                        p[i / 3][i % 3] = xyz[quad * 12 + i] - 0.5;
                    }
                    double[] normal = cross(minus(p[1], p[0]), minus(p[2], p[1]));
                    assertEquals(0, dot(normal, minus(p[3], p[0])), 1e-3, "4 つの角が同じ平面にある");
                    area += Math.sqrt(dot(normal, normal));
                    // 外を向いた面だけで囲まれていれば、原点からの符号付きの体積が、柱の体積になる
                    volume += dot(normal, p[0]) / 3;
                    double[] middle = {(p[0][0] + p[2][0]) / 2 - end.x() / 2, (p[0][1] + p[2][1]) / 2 - end.y() / 2, (p[0][2] + p[2][2]) / 2 - end.z() / 2};
                    assertTrue(dot(normal, middle) > 0, end + " の " + quad + " 枚目が内を向いている");
                }
                double real = Math.round(width * 256) / 256.0;
                assertEquals(4 * real * length + 2 * real * real, area, 0.05, end.toString());
                assertEquals(real * real * length, volume, 0.05, end.toString());
            }
        }
    }

    /** 横に伸びる光線は、面がブロックの面とそろう。 */
    @Test
    void alignsHorizontalBeamsWithBlocks() {
        float[] xyz = Beams.read(Beams.write(POS, List.of(beam(4, 0, 0, 0.5)))).get(0).xyz();
        for (int i = 0; i < xyz.length; i++) {
            float value = xyz[i];
            assertTrue(i % 3 == 0 ? value == 0.5 || value == 4.5 : value == 0.25 || value == 0.75, i + " " + value);
        }
    }

    private static double[] minus(double[] a, double[] b) {
        return new double[] {a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }
}
