package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.network.MessageContext;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Direction;

import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** 実際のクライアントで、光線と、独自の液体の画面を見る手順。見た目は、beams-*.png と brine-tank.png を人が見る。 */
final class TckClientNature {
    /** ブロックを置く場所の x。{@link TckClientMachines} のブロックに続けて並べる。 */
    private static final int LENS = 18;
    private static final int MIXER = 22;
    /** mixer の画面の、水のタンクの下のほう。 */
    private static final int TANK_X = 16;
    private static final int TANK_Y = 60;
    /** 検査用の MOD が onPlayerInterval に渡した間隔。 */
    private static final int INTERVAL = 20;
    /** 前に回数を読んだ時刻。サーバー側だけ。 */
    private static long asked;

    private final TckClient client;
    private final TckClientScreens screens;
    private final TckClientMachines machines;
    private final Consumer<String> ask;
    private final BiConsumer<String, String> report;
    private BlockPosition lens;

    /** @param ask サーバーの {@link #answer} に命令を送る */
    TckClientNature(TckClient client, TckClientScreens screens, TckClientMachines machines, Consumer<String> ask, BiConsumer<String, String> report) {
        this.client = client;
        this.screens = screens;
        this.machines = machines;
        this.ask = ask;
        this.report = report;
    }

    // ---- クライアント

    void steps(TckSteps steps) {
        if (!TckNature.has("render.beam") && !TckNature.has("registry.fluid") && !TckNature.has("player.interval")) {
            return;
        }
        steps.then(() -> {
            // クライアントは世界の底の高さを知らないので、サーバーと同じ、立っている地面から数える
            lens = BlockPosition.of(LENS, (int) Math.floor(client.position().y()), 0);
            ask.accept("prepare");
            screens.aim(LENS);
        });
        steps.ticks(40);
        if (TckNature.has("player.interval")) {
            steps.then(() -> ask.accept("interval"));
            steps.ticks(200);
            steps.then(() -> ask.accept("interval client.interval.still"));
        }
        if (TckNature.has("render.beam")) {
            beams(steps);
        }
        if (TckNature.has("registry.fluid")) {
            brine(steps);
        }
        if (TckNature.has("player.interval")) {
            steps.then(() -> ask.accept("interval client.interval.moved"));
        }
        machines.settle(steps);
    }

    private void beams(TckSteps steps) {
        beams(steps, "none");
        steps.then(() -> ask.accept("shine 2"));
        beams(steps, "two");
        // 前と同じものを、もう 1 度渡しても変わらない
        steps.then(() -> ask.accept("shine 2"));
        beams(steps, "again");
        steps.then(() -> ask.accept("shine 16"));
        beams(steps, "sixteen");
        // 光線だけが見える向き。ブロックが画面の外に出ても、光線は消えない
        steps.then(() -> ask.accept("up"));
        steps.ticks(20);
        steps.then(() -> client.screenshot("beams-up.png"));
        // 離れている間に変えた分は、チャンクと一緒に届く
        steps.then(() -> ask.accept("leave"));
        machines.settle(steps);
        steps.ticks(20);
        steps.then(() -> ask.accept("shine 3"));
        steps.then(() -> screens.aim(LENS));
        steps.ticks(80);
        beams(steps, "back");
        steps.then(() -> ask.accept("shine 0"));
        beams(steps, "gone");
    }

    private void brine(TckSteps steps) {
        screens.open(steps, "brine", MIXER, "Sample Mixer");
        steps.then(() -> client.hover(TANK_X, TANK_Y));
        steps.ticks(5);
        // 待つ間に本物のマウスが動くと、カーソルがタンクから外れる。1.12.2 では、動かした位置は次の描画で届く
        steps.until("液体の説明が出る", () -> {
            client.hover(TANK_X, TANK_Y);
            return !client.screenTooltip().isEmpty();
        });
        steps.then(() -> {
            client.screenshot("brine-tank.png");
            report.accept("client.brine.tooltip", client.screenTooltip());
            client.closeScreen();
        });
        steps.ticks(5);
    }

    private void beams(TckSteps steps, String name) {
        steps.ticks(10);
        steps.then(() -> {
            client.screenshot("beams-" + name + ".png");
            report.accept("client.beams." + name, String.valueOf(client.beams(lens)));
        });
    }

    // ---- サーバー

    static void answer(TckHost host, Map<String, Object> seen, String question, MessageContext ctx) {
        TckWorld world = host.world();
        String[] words = question.split(" ");
        BlockPosition lens = BlockPosition.of(LENS, world.ground(), 0);
        BlockPosition mixer = BlockPosition.of(MIXER, world.ground(), 0);
        switch (words[0]) {
            case "prepare":
                // 暗い所でも明るく見えるか
                world.command("time set 18000");
                world.command("setblock " + TckWand.words(lens) + " " + TckWand.MOD + ":lens");
                world.command("setblock " + TckWand.words(mixer) + " " + TckWand.MOD + ":mixer");
                if (TckNature.has("registry.fluid")) {
                    world.fluidPort(mixer, Direction.UP).get().insert(TckWand.MOD + ":brine", 1500, true);
                }
                // 光線は保存しないので、離れている間も読み込んでおく
                world.force(lens, true);
                break;
            case "leave":
                world.command("tp " + ctx.player().name() + " 2000.5 " + world.ground() + " 3 180 30");
                break;
            case "up":
                world.command("tp " + ctx.player().name() + " " + LENS + ".5 " + world.ground() + " 3 180 -50");
                break;
            case "interval":
                interval(host, seen, words.length == 1 ? "" : words[1], ctx.player().name());
                break;
            default:
                new TckWand(host).ask("shine", lens, words[1]);
        }
    }

    /**
     * 前に読んでからの回数が、過ぎた tick と合うか。moved は、多すぎないことだけを見る。離れた所の地形を読み込んでいる間は、体が動かない版があるため。
     * 止まった体で何度も呼ぶ不具合は、20 回に 1 回しか起きないので、moved が通っても、無いことの証明にはならない。それは EntitiesTest が調べる。
     *
     * @param name 結果の名前。空なら、数え始めるだけ
     */
    private static void interval(TckHost host, Map<String, Object> seen, String name, String player) {
        int calls = Integer.parseInt(new TckWand(host).ask("called", BlockPosition.of(0, 0, 0), player));
        long ticks = host.world().gameTime() - asked;
        asked += ticks;
        if (!name.isEmpty()) {
            boolean enough = name.endsWith("moved") || calls * INTERVAL >= ticks - INTERVAL;
            seen.put(name, calls > 0 && enough && calls * INTERVAL <= ticks + INTERVAL ? "in step" : calls + " calls in " + ticks + " ticks");
        }
    }
}
