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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * 実際のクライアントを dedicated server につなぎ、メッセージを往復させる手順。
 * クライアントがワールドに入ったら {@link #start} を呼ぶ。観測結果はすべてサーバーに集めて書き出し、最後にクライアントを終わらせる。
 */
public final class TckNetwork {
    /** true のとき、サーバーはふだんの手順を実行せず、クライアントを待つ。 */
    public static final boolean ENABLED = Boolean.getBoolean("crossforge.tck.network");

    private static final Map<String, Object> SEEN = new LinkedHashMap<>();
    /** {@link TckClientLiving} の結果。 */
    private static final Map<String, Object> LIVING = new LinkedHashMap<>();
    /** クライアント側だけで使う。{@link #opened} が届いたときに開いていた画面。 */
    private static final List<String> OPENED = new ArrayList<>();
    /** {@link TckClientNature} の結果。 */
    private static final Map<String, Object> NATURE = new LinkedHashMap<>();
    /** {@link TckClientMobs} の結果。 */
    private static final Map<String, Object> MOBS = new LinkedHashMap<>();
    /** {@link TckClientGear} の結果。 */
    private static final Map<String, Object> GEAR = new LinkedHashMap<>();
    /** {@link TckClientProjectiles} の結果。 */
    private static final Map<String, Object> PROJECTILES = new LinkedHashMap<>();
    /** {@link TckClientEquipment} の結果。 */
    private static final Map<String, Object> EQUIPMENT = new LinkedHashMap<>();
    private static Thread mainThread;
    /** サーバー側だけにある。 */
    private static TckHost host;
    /** クライアント側だけにある。 */
    private static TckClient client;
    /** クライアントの tick をまたぐ手順。始まる前と終わったあとは null。 */
    private static TckSteps steps;
    /** サーバーの返事が届いたら呼ぶ処理。 */
    private static Runnable answered;
    private static MessageToServer<String> start;
    private static MessageToServer<String[]> report;
    private static MessageToServer<String> fail;
    private static MessageToServer<String> screens;
    private static MessageToServer<String> machines;
    private static MessageToServer<String> ping;
    private static MessageToServer<String> living;
    private static MessageToServer<String[]> reportLiving;
    private static MessageToServer<String> nature;
    private static MessageToServer<String[]> reportNature;
    private static MessageToServer<String> mobs;
    private static MessageToServer<String[]> reportMobs;
    private static MessageToServer<String> gear;
    private static MessageToServer<String[]> reportGear;
    private static MessageToServer<String> projectiles;
    private static MessageToServer<String[]> reportProjectiles;
    private static MessageToServer<String> equipment;
    private static MessageToServer<String[]> reportEquipment;
    private static MessageToServer<String> ride;
    private static MessageToServer<String> catalogue;
    private static MessageToServer<String> finish;
    private static MessageToClient<Sample> sample;
    private static MessageToClient<String> last;
    private static MessageToClient<String> pong;
    private static MessageToClient<String> opened;
    private static MessageToClient<String> bye;
    /** サーバー側だけにある。次に抜けるクライアントは、つなぎ直す。 */
    static boolean rejoins;
    /** {@link TckClientMachines} が、サーバーの地形を待つのに使う。 */
    static MessageToClient<String> settled;

    private TckNetwork() {
    }

    static void register(Networking net) {
        MessageCodec<String> text = MessageCodec.of((value, out) -> out.writeString(value), MessageReader::readString);
        start = net.toServer("start", text, TckNetwork::onStart);
        MessageCodec<String[]> pair = MessageCodec.of((value, out) -> {
            out.writeString(value[0]);
            out.writeString(value[1]);
        }, in -> new String[] {in.readString(), in.readString()});
        report = net.toServer("report", pair, (value, ctx) -> SEEN.put(value[0], value[1]));
        reportLiving = net.toServer("report_living", pair, (value, ctx) -> LIVING.put(value[0], value[1]));
        living = net.toServer("living", text, (value, ctx) -> TckClientLiving.answer(host, LIVING, value, ctx));
        reportNature = net.toServer("report_nature", pair, (value, ctx) -> NATURE.put(value[0], value[1]));
        nature = net.toServer("nature", text, (value, ctx) -> TckClientNature.answer(host, NATURE, value, ctx));
        reportMobs = net.toServer("report_mobs", pair, (value, ctx) -> MOBS.put(value[0], value[1]));
        mobs = net.toServer("mobs", text, (value, ctx) -> TckClientMobs.answer(host, NATURE, value, ctx));
        reportGear = net.toServer("report_gear", pair, (value, ctx) -> GEAR.put(value[0], value[1]));
        gear = net.toServer("gear", text, (value, ctx) -> TckClientGear.answer(host, GEAR, value, ctx));
        reportProjectiles = net.toServer("report_projectiles", pair, (value, ctx) -> PROJECTILES.put(value[0], value[1]));
        projectiles = net.toServer("projectiles", text, (value, ctx) -> TckClientProjectiles.answer(host, PROJECTILES, value, ctx));
        reportEquipment = net.toServer("report_equipment", pair, (value, ctx) -> EQUIPMENT.put(value[0], value[1]));
        equipment = net.toServer("equipment", text, (value, ctx) -> TckClientEquipment.answer(host, EQUIPMENT, value, ctx));
        ride = net.toServer("ride", text, (value, ctx) -> TckClientRide.answer(host, MOBS, value, ctx));
        catalogue = net.toServer("catalogue", text, (value, ctx) -> TckClientCatalogue.answer(host, SEEN, value, ctx));
        fail = net.toServer("fail", text, (value, ctx) -> {
            throw new IllegalStateException("適合性テストがわざと出した例外です: " + value);
        });
        screens = net.toServer("screens", text, (value, ctx) -> {
            if (TckSuite.FOUND != null) {
                TckSuite.FOUND.on(host, SEEN).answer(value, ctx.player().name());
            } else {
                TckClientScreens.answer(host, SEEN, value, ctx);
            }
        });
        machines = net.toServer("machines", text, (value, ctx) -> TckClientMachines.answer(host, SEEN, value, ctx));
        ping = net.toServer("ping", text, (value, ctx) -> pong.send(ctx.player(), value));
        finish = net.toServer("finish", text, TckNetwork::onFinish);
        sample = net.toClient("sample", new SampleCodec(), (value, ctx) -> {
            report.send(new String[] {"client.context", describe(ctx)});
            report.send(new String[] {"client.received", value.toString()});
            report.send(new String[] {"client.sendsToClient", code(() -> sample.send(ctx.player(), value))});
            report.send(new String[] {"client.sendsToAll", code(() -> sample.sendToAll(value))});
            report.send(new String[] {"client.sendsFromOtherThread", codeOnOtherThread(() -> report.send(new String[] {"client.sentFromOtherThread", ""}))});
        });
        last = net.toClient("last", text, TckNetwork::onLast);
        pong = net.toClient("pong", text, (value, ctx) -> answered.run());
        settled = net.toClient("settled", text, (value, ctx) -> TckClientMachines.settled = true);
        opened = net.toClient("opened", text, (value, ctx) -> OPENED.add(client.screenTitle()));
        bye = net.toClient("bye", text, (value, ctx) -> client.quit());
    }

    /** クライアントの tick ごとに、ワールドに入ってから呼ぶ。 */
    public static void clientTick(Supplier<TckClient> game) {
        if (client == null) {
            client = game.get();
            mainThread = Thread.currentThread();
            if (TckSuite.FOUND != null) {
                steps = clientSteps();
                TckSuite.FOUND.client(steps, client, screens::send, TckNetwork::report);
                steps.then(() -> finish.send("done"));
            } else {
                start.send("go");
            }
        }
        // 画面が閉じるたびに、ゲームがつかみ直す
        client.releaseMouse();
        try {
            if (steps != null && steps.tick()) {
                steps = null;
            }
        } catch (IllegalStateException e) {
            // 進まなかったときに、何が画面に出ていたかを残す
            client.screenshot("stuck.png");
            throw e;
        }
    }

    /** サーバーのメインスレッドで、起動したときに呼ぶ。 */
    public static void serverStarted(TckHost started) {
        host = started;
        TckScenario.stopSpawning(host);
        mainThread = Thread.currentThread();
    }

    /** クライアントが抜けたときに、サーバーのメインスレッドで呼ぶ。 @return サーバーを止めるか */
    public static boolean ends() {
        boolean ends = !rejoins;
        rejoins = false;
        return ends;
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
        steps = clientSteps();
        TckClientScreens opener = new TckClientScreens(client, screens::send, TckNetwork::report);
        opener.steps(steps);
        TckClientMachines blocks = new TckClientMachines(client, opener, machines::send, TckNetwork::report);
        blocks.steps(steps);
        if (client.checksLiving()) {
            new TckClientLiving(client, opener, living::send, (key, seen) -> reportLiving.send(new String[] {key, seen})).steps(steps);
        }
        new TckClientNature(client, opener, blocks, nature::send, (key, seen) -> reportNature.send(new String[] {key, seen})).steps(steps);
        new TckClientMobs(client, blocks, mobs::send, (key, seen) -> reportMobs.send(new String[] {key, seen})).steps(steps);
        new TckClientGear(client, opener, gear::send, (key, seen) -> reportGear.send(new String[] {key, seen})).steps(steps);
        new TckClientProjectiles(client, projectiles::send, (key, seen) -> reportProjectiles.send(new String[] {key, seen})).steps(steps);
        new TckClientEquipment(client, opener, equipment::send, (key, seen) -> reportEquipment.send(new String[] {key, seen})).steps(steps);
        new TckClientCatalogue(client, opener, catalogue::send, TckNetwork::report, (key, seen) -> reportMobs.send(new String[] {key, seen})).steps(steps);
        new TckClientRide(client, blocks, ride::send, (key, seen) -> reportMobs.send(new String[] {key, seen})).steps(steps);
        steps.then(() -> finish.send("done"));
    }

    private static TckSteps clientSteps() {
        return new TckSteps(then -> {
            answered = then;
            ping.send("");
        });
    }

    /** サーバーで、画面を開いた直後に呼ぶ。 */
    static void sendOpened(MessageContext ctx) {
        opened.send(ctx.player(), "");
    }

    /** クライアントで、{@link #sendOpened} が届くたびに開いていた画面。 */
    static String opened() {
        return String.join(", ", OPENED);
    }

    private static void report(String key, String value) {
        report.send(new String[] {key, value});
    }

    private static void onFinish(String value, MessageContext ctx) {
        SEEN.computeIfPresent("client.longest", (key, text) -> text.toString().length());
        SEEN.put("server.finished", value);
        try {
            Path results = Files.createDirectories(Paths.get("tck-results"));
            // 液体と画面の部品は、まだ使えないターゲットがあるので分ける
            Map<String, Object> fluids = new LinkedHashMap<>(SEEN);
            fluids.keySet().removeIf(key -> !key.contains(".mixer."));
            SEEN.keySet().removeAll(fluids.keySet());
            TckScenario.write(results.resolve("network.json"), SEEN);
            TckScenario.write(results.resolve("network-fluids.json"), fluids);
            TckScenario.write(results.resolve("living-network.json"), LIVING);
            TckScenario.write(results.resolve("nature-network.json"), NATURE);
            TckScenario.write(results.resolve("mobs-network.json"), MOBS);
            TckScenario.write(results.resolve("gear-network.json"), GEAR);
            TckScenario.write(results.resolve("projectiles-network.json"), PROJECTILES);
            TckScenario.write(results.resolve("equipment-network.json"), EQUIPMENT);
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
