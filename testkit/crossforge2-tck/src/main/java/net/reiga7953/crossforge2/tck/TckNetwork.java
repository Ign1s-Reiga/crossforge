package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.network.MessageCodec;
import net.reiga7953.crossforge2.api.network.MessageContext;
import net.reiga7953.crossforge2.api.network.MessageReader;
import net.reiga7953.crossforge2.api.network.MessageToClient;
import net.reiga7953.crossforge2.api.network.MessageToServer;
import net.reiga7953.crossforge2.api.network.MessageWriter;
import net.reiga7953.crossforge2.api.network.Networking;
import net.reiga7953.crossforge2.runtime.CrossForgeException;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 実際のクライアントを dedicated server につなぎ、メッセージを往復させる手順。
 * クライアントがワールドに入ったら {@link #start} を呼ぶ。観測結果はすべてサーバーに集めて書き出し、最後にクライアントを終わらせる。
 */
public final class TckNetwork {
    /** true のとき、サーバーはふだんの手順を実行せず、クライアントを待つ。 */
    public static final boolean ENABLED = Boolean.getBoolean("crossforge.tck.network");
    /** クライアントを終了する処理。ターゲットごとのクライアント側が設定する。 */
    public static Runnable quit;

    private static final Map<String, Object> SEEN = new LinkedHashMap<>();
    private static Thread mainThread;
    private static MessageToServer<String> start;
    private static MessageToServer<String[]> report;
    private static MessageToServer<String> fail;
    private static MessageToServer<String> finish;
    private static MessageToClient<Sample> sample;
    private static MessageToClient<String> last;
    private static MessageToClient<String> bye;

    private TckNetwork() {
    }

    static void register(Networking net) {
        MessageCodec<String> text = MessageCodec.of((value, out) -> out.writeString(value), MessageReader::readString);
        start = net.toServer("start", text, TckNetwork::onStart);
        report = net.toServer("report", MessageCodec.of((value, out) -> {
            out.writeString(value[0]);
            out.writeString(value[1]);
        }, in -> new String[] {in.readString(), in.readString()}), (value, ctx) -> SEEN.put(value[0], value[1]));
        fail = net.toServer("fail", text, (value, ctx) -> {
            throw new IllegalStateException("適合性テストがわざと出した例外です: " + value);
        });
        finish = net.toServer("finish", text, TckNetwork::onFinish);
        sample = net.toClient("sample", new SampleCodec(), (value, ctx) -> {
            report.send(new String[] {"client.context", describe(ctx)});
            report.send(new String[] {"client.received", value.toString()});
            report.send(new String[] {"client.sendsToClient", code(() -> sample.send(ctx.player(), value))});
            report.send(new String[] {"client.sendsToAll", code(() -> sample.sendToAll(value))});
            report.send(new String[] {"client.sendsFromOtherThread", codeOnOtherThread(() -> report.send(new String[] {"client.sentFromOtherThread", ""}))});
        });
        last = net.toClient("last", text, TckNetwork::onLast);
        bye = net.toClient("bye", text, (value, ctx) -> quit.run());
    }

    /** クライアントのメインスレッドで、ワールドに入ったあとに 1 回呼ぶ。 */
    public static void start() {
        mainThread = Thread.currentThread();
        start.send("go");
    }

    /** サーバーのメインスレッドを覚えておく。 */
    public static void serverStarted() {
        mainThread = Thread.currentThread();
    }

    private static void onStart(String value, MessageContext ctx) {
        SEEN.put("server.received", value);
        SEEN.put("server.context", describe(ctx));
        SEEN.put("server.sendsToServer", code(() -> start.send("wrong side")));
        // シングルプレイでクライアントのスレッドから送るのと同じく、メインスレッドの外からは送らせない
        SEEN.put("server.sendsFromOtherThread", codeOnOtherThread(() -> last.sendToAll("from another thread")));
        sample.send(ctx.player(), Sample.create(16));
        last.sendToAll("everyone");
    }

    /** ここからは、正しくないものも送る。どれもサーバーを止めず、あとのメッセージは届く。 */
    private static void onLast(String value, MessageContext ctx) {
        report.send(new String[] {"client.receivedByAll", value});
        CrossForgeRuntime.get().backend().network().sendToServer(new byte[] {1, 2, 3});
        fail.send("boom");
        char[] longest = new char[29000];
        Arrays.fill(longest, 'x');
        report.send(new String[] {"client.longest", new String(longest)});
        finish.send("done");
    }

    private static void onFinish(String value, MessageContext ctx) {
        SEEN.computeIfPresent("client.longest", (key, text) -> text.toString().length());
        SEEN.put("server.finished", value);
        try {
            Path results = Files.createDirectories(Paths.get("tck-results"));
            TckScenario.write(results.resolve("network.json"), SEEN);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        bye.send(ctx.player(), "");
    }

    private static String describe(MessageContext ctx) {
        return ctx.player().name() + ", " + (ctx.world().isClient() ? "client" : "server") + " world, "
                + (Thread.currentThread() == mainThread ? "main" : "other") + " thread";
    }

    private static String code(Runnable action) {
        try {
            action.run();
            return "";
        } catch (CrossForgeException e) {
            return e.code();
        }
    }

    private static String codeOnOtherThread(Runnable action) {
        String[] result = {"not run"};
        Thread thread = new Thread(() -> result[0] = code(action), "crossforge2-tck-other");
        thread.start();
        try {
            thread.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
        return result[0];
    }

    /** すべての型を 1 つずつ持つメッセージ。 */
    private static final class Sample {
        private boolean flag;
        private int number;
        private long big;
        private float small;
        private double precise;
        private String text;
        private byte[] bytes;

        static Sample create(int size) {
            Sample sample = new Sample();
            sample.flag = true;
            sample.number = Integer.MIN_VALUE;
            sample.big = Long.MAX_VALUE;
            sample.small = 0.1f;
            sample.precise = 1.0 / 3;
            sample.text = "日本語 \uD83D\uDD14";
            sample.bytes = new byte[size];
            Arrays.fill(sample.bytes, (byte) -1);
            return sample;
        }

        @Override
        public String toString() {
            return flag + " " + number + " " + big + " " + small + " " + precise + " " + text + " " + Arrays.toString(bytes);
        }
    }

    private static final class SampleCodec implements MessageCodec<Sample> {
        @Override
        public void write(Sample message, MessageWriter out) {
            out.writeBoolean(message.flag);
            out.writeInt(message.number);
            out.writeLong(message.big);
            out.writeFloat(message.small);
            out.writeDouble(message.precise);
            out.writeString(message.text);
            out.writeBytes(message.bytes);
        }

        @Override
        public Sample read(MessageReader in) {
            Sample message = new Sample();
            message.flag = in.readBoolean();
            message.number = in.readInt();
            message.big = in.readLong();
            message.small = in.readFloat();
            message.precise = in.readDouble();
            message.text = in.readString();
            message.bytes = in.readBytes();
            return message;
        }
    }
}
