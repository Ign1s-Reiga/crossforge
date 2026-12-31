package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.network.MessageContext;
import net.reiga7953.crossforge2.api.world.BlockPosition;

import java.util.Arrays;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** 実際のクライアントで、全機能の目録と、全アイテムの受け取り口の画面を見る手順。 */
final class TckClientCatalogue {
    /** ブロックを置く場所の x。ほかの手順のブロックから離す。 */
    private static final int CATALOGUE = 64;
    private static final int COUNTER = 66;
    /** 目録の、行のボタンの中央の x と、1 行目の中央の y と、ページのボタン。 */
    private static final int ROW_X = 120;
    private static final int ROW_Y = 26;
    private static final int NEXT_X = 282;
    private static final int PREVIOUS_X = 38;
    private static final int TURN_Y = 214;
    /** 届いた値の並び。10 行の状態、文字、試し方の 1 行目と 2 行目、ページの順に始まる。 */
    private static final int HINT = 10;
    private static final int CHOSEN = 11;
    private static final int PAGE = 14;
    /** 受け取り口の在庫の一覧の、列の数。 */
    private static final int COLUMNS = 16;
    /** 受け取り口が並べるアイテムの数。 */
    private static final int SAMPLES = 38;
    /** 受け取り口に届いた値のうち、選んだ枠。 */
    private static final int PICKED = 3;

    private final TckClient client;
    private final TckClientScreens screens;
    private final Consumer<String> ask;
    private final BiConsumer<String, String> report;
    private final BiConsumer<String, String> reportMobs;

    /**
     * @param ask        サーバーの {@link #answer} に命令を送る
     * @param reportMobs 独自の生き物の状態だけは、使えないターゲットがあるので、期待値も分かれているほうに書く
     */
    TckClientCatalogue(TckClient client, TckClientScreens screens, Consumer<String> ask, BiConsumer<String, String> report, BiConsumer<String, String> reportMobs) {
        this.client = client;
        this.screens = screens;
        this.ask = ask;
        this.report = report;
        this.reportMobs = reportMobs;
    }

    // ---- クライアント

    void steps(TckSteps steps) {
        steps.then(() -> ask.accept("prepare"));
        catalogue(steps);
        counter(steps);
    }

    private void catalogue(TckSteps steps) {
        screens.open(steps, "catalogue", CATALOGUE, "Catalogue");
        steps.then(() -> {
            report.accept("client.catalogue", values());
            client.click(ROW_X, ROW_Y + 3 * 16);
        });
        steps.until("試し方が届く", () -> client.screenValues()[CHOSEN] == 3);
        steps.ticks(5);
        steps.then(() -> {
            client.screenshot("catalogue-chosen.png");
            report.accept("client.catalogue.chosen", values());
            ask.accept("sounds");
        });
        turn(steps, NEXT_X, 2);
        steps.then(() -> report.accept("client.catalogue.next", values()));
        turn(steps, PREVIOUS_X, 1);
        turn(steps, PREVIOUS_X, 10);
        // 最後のページは 7 行。空の行は押しても選ばれない
        steps.then(() -> client.click(ROW_X, ROW_Y + 9 * 16));
        steps.ticks(10);
        steps.then(() -> {
            client.screenshot("catalogue-last.png");
            // 状態は版で違うので、行の数だけを見る
            report.accept("client.catalogue.last", values().replaceAll("[012](?=\\S*-)", "x"));
        });
        turn(steps, PREVIOUS_X, 9);
        steps.then(() -> {
            client.screenshot("catalogue-mobs.png");
            // 一部だけの版もあるので、使えないかどうかだけを見る。最後の行はエンチャント
            reportMobs.accept("client.catalogue.mobs", Arrays.stream(client.screenValues(), 0, HINT)
                    .mapToObj(state -> state == 2 ? "not usable" : "usable").collect(Collectors.joining(", ")));
            client.closeScreen();
        });
        steps.ticks(5);
    }

    private void turn(TckSteps steps, int x, int page) {
        steps.then(() -> client.click(x, TURN_Y));
        steps.until(page + " ページ目が届く", () -> client.screenValues()[PAGE] == page);
        steps.ticks(2);
    }

    /** 行の状態（- は空の行）、どの文を出しているか、ページ。 */
    private String values() {
        long[] values = client.screenValues();
        return Arrays.stream(values, 0, HINT).mapToObj(state -> state < 0 ? "-" : "" + state).collect(Collectors.joining())
                + " " + values[HINT] + " " + values[CHOSEN] + " " + values[CHOSEN + 1] + " | " + values[PAGE] + "/" + values[PAGE + 1];
    }

    /** クリエイティブモードの人だけに渡す。断る文は TckLiving が見る。 */
    private void counter(TckSteps steps) {
        steps.then(() -> screens.aim(COUNTER));
        steps.ticks(20);
        steps.then(client::rightClick);
        steps.ticks(10);
        steps.then(() -> {
            client.screenshot("counter-refused.png");
            report.accept("client.counter.survival", client.screenTitle());
            ask.accept("gamemode creative");
        });
        screens.open(steps, "counter", COUNTER, "Sample Counter");
        // 持ち物は 36 枠なので、2 回に分けて全部を受け取る
        for (int sample = 0; sample < SAMPLES; sample++) {
            order(steps, sample);
            if (sample == SAMPLES / 2 - 1) {
                steps.ticks(10);
                steps.then(() -> {
                    report.accept("client.counter.about", client.tooltip(0).stream().filter(line -> line.startsWith("about.")).collect(Collectors.joining()));
                    ask.accept("samples first");
                });
            }
        }
        steps.ticks(10);
        steps.then(() -> {
            client.screenshot("counter-taken.png");
            ask.accept("samples second");
            // 開いている間にサバイバルになったら、もう渡さない
            ask.accept("gamemode survival");
        });
        order(steps, 0);
        steps.ticks(10);
        steps.then(() -> {
            ask.accept("samples survival");
            client.closeScreen();
        });
        steps.ticks(5);
    }

    private void order(TckSteps steps, int sample) {
        steps.then(() -> client.click(16 + sample % COLUMNS * 18, 39 + sample / COLUMNS * 27));
        steps.until((sample + 1) + " 個目が選ばれる", () -> client.screenValues()[PICKED] == sample + 1);
        steps.then(() -> client.click(150, 140));
    }

    // ---- サーバー

    static void answer(TckHost host, Map<String, Object> seen, String question, MessageContext ctx) {
        TckWorld world = host.world();
        String name = ctx.player().name();
        TckPlayer player = world.player(name);
        String[] words = question.split(" ");
        switch (words[0]) {
            case "prepare":
                world.command("setblock " + TckWand.words(BlockPosition.of(CATALOGUE, world.ground(), 0)) + " " + TckWand.MOD + ":catalogue");
                world.command("setblock " + TckWand.words(BlockPosition.of(COUNTER, world.ground(), 0)) + " " + TckWand.MOD + ":counter");
                world.command("gamemode survival " + name);
                clear(player);
                host.drainSounds();
                break;
            case "sounds":
                seen.put("server.catalogue.sounds", host.drainSounds().stream().filter(sound -> sound.startsWith(TckWand.MOD)).collect(Collectors.joining(" ")));
                break;
            case "gamemode":
                world.command("gamemode " + words[1] + " " + name);
                break;
            default:
                seen.put("server.counter." + words[1], TckScreens.inventory(player));
                clear(player);
        }
    }

    private static void clear(TckPlayer player) {
        for (int index = 0; index < 41; index++) {
            player.setInventory(index, TckBlockEntities.stack("minecraft:stone", 0));
        }
    }
}
