package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Side;
import net.reiga7953.crossforge2.api.network.MessageCodec;
import net.reiga7953.crossforge2.api.network.MessageReader;
import net.reiga7953.crossforge2.api.network.MessageToClient;
import net.reiga7953.crossforge2.api.network.MessageToServer;
import net.reiga7953.crossforge2.api.network.Networking;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.spi.CrossForgeBackend;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MessageTableTest {
    private static final MessageCodec<String> TEXT = MessageCodec.of((text, out) -> out.writeString(text), MessageReader::readString);

    private final CrossForgeRuntimeTest.FakeBackend backend = new CrossForgeRuntimeTest.FakeBackend(CrossForgeBackend.SPI_LEVEL);
    private final CrossForgeRuntime runtime = new CrossForgeRuntime(backend, false);
    private final CrossPlayer player = new FakePlayer();
    private final CrossWorld world = new CrossForgeRuntimeTest.FakeWorld();
    private final List<String> received = new ArrayList<>();
    private MessageToServer<String> toServer;
    private MessageToClient<String> toClient;

    @BeforeEach
    void register() {
        runtime.initialize("examplemod", "2.0", ctx -> {
            Networking net = ctx.module(Networking.class);
            toServer = net.toServer("up", TEXT, (text, use) -> received.add("up " + text + " from " + use.player().name()));
            toClient = net.toClient("down", TEXT, (text, use) -> received.add("down " + text + " " + use.world().isClient()));
            assertEquals("CF2102", assertThrows(CrossForgeException.class, () -> net.toClient("up", TEXT, (text, use) -> { })).code());
        });
    }

    private void receiveFromClient(byte[] data) {
        runtime.receiveFromClient(data, player, world);
    }

    @Test
    void deliversInBothDirections() {
        backend.side = Side.CLIENT;
        toServer.send("日本語");
        receiveFromClient(backend.sent);
        toClient.send(player, "hi");
        runtime.receiveFromServer(backend.sent, player, world);
        toClient.sendToAll("all");
        runtime.receiveFromServer(backend.sent, player, world);
        assertEquals(Arrays.asList("up 日本語 from tester", "down hi true", "down all true"), received);
    }

    @Test
    void roundTripsEveryType() {
        MessageBuffer.Writer out = new MessageBuffer.Writer();
        out.writeBoolean(true);
        out.writeInt(-7);
        out.writeLong(Long.MIN_VALUE);
        out.writeFloat(-0.0f);
        out.writeDouble(Math.PI);
        out.writeString("");
        out.writeBytes(new byte[] {1, -1});
        MessageBuffer.Reader in = new MessageBuffer.Reader(out.toBytes());
        assertEquals(true, in.readBoolean());
        assertEquals(-7, in.readInt());
        assertEquals(Long.MIN_VALUE, in.readLong());
        assertEquals(-0.0f, in.readFloat());
        assertEquals(Math.PI, in.readDouble());
        assertEquals("", in.readString());
        assertArrayEquals(new byte[] {1, -1}, in.readBytes());
        assertEquals(true, in.isFinished());
    }

    /** クライアントは何でも送ってこられる。どれも処理に渡さず、警告は 1 人につき 1 回にとどめる。 */
    @Test
    void dropsWhateverCannotBeRead() {
        toClient.send(player, "wrong direction");
        byte[] wrongDirection = backend.sent;
        backend.side = Side.CLIENT;
        toServer.send("hello");
        byte[] valid = backend.sent;
        MessageBuffer.Writer huge = new MessageBuffer.Writer();
        huge.writeString("examplemod:up");
        huge.writeInt(Integer.MAX_VALUE);
        MessageBuffer.Writer unknown = new MessageBuffer.Writer();
        unknown.writeString("examplemod:no_such");

        for (byte[] data : Arrays.asList(new byte[0], new byte[] {1, 2, 3}, wrongDirection, huge.toBytes(), unknown.toBytes(),
                Arrays.copyOf(valid, valid.length - 1), Arrays.copyOf(valid, valid.length + 1))) {
            receiveFromClient(data);
        }
        assertEquals(Collections.emptyList(), received);
        assertEquals(1, backend.warnings.size(), backend.warnings.toString());
        receiveFromClient(valid);
        assertEquals(1, received.size());
    }

    /** シングルプレイでは、サーバーとクライアントが同じプロセスにある。違うスレッドからは送らせない。 */
    @Test
    void refusesSendsFromAnotherThread() {
        backend.mainThread = false;
        assertEquals("CF2302", assertThrows(CrossForgeException.class, () -> toClient.sendToAll("x")).code());
        backend.side = Side.CLIENT;
        assertEquals("CF2302", assertThrows(CrossForgeException.class, () -> toServer.send("x")).code());
    }

    @Test
    void refusesWhatCannotBeSent() {
        assertEquals("CF2302", assertThrows(CrossForgeException.class, () -> toServer.send("x")).code());
        assertEquals("CF2302", assertThrows(CrossForgeException.class, () -> toClient.send(null, "x")).code());
        char[] text = new char[30000 - Integer.BYTES];
        Arrays.fill(text, 'a');
        toClient.sendToAll(new String(text));
        assertThrows(IllegalArgumentException.class, () -> toClient.sendToAll(new String(text) + "a"));
    }

    static final class FakePlayer extends UnusedPlayer {
        @Override
        public UUID uuid() {
            return new UUID(0, 0);
        }

        @Override
        public String name() {
            return "tester";
        }

        @Override
        public Position position() {
            return Position.of(0, 0, 0);
        }

        @Override
        public boolean mayEdit(BlockPosition pos) {
            return true;
        }
    }
}
