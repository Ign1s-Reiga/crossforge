package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.network.MessageContext;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.spi.RecipeBackend;

import java.util.Arrays;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** 実際のクライアントで、枠と矢印と棒の並ぶ機械の画面を見る手順。電気を限って渡し、止まったところの値を比べる。 */
final class TckClientMachines {
    /** ブロックを置く場所の x。{@link TckClientScreens} のブロックに続けて並べる。 */
    private static final int FURNACE = 6;
    private static final int CRUSHER = 8;
    private static final int BATTERY = 10;
    private static final int MIXER = 12;
    private static final int SIGNAL = 14;
    private static final int LEDGER = 16;
    /** 電気炉と粉砕機の画面での、手持ちの初めの枠。 */
    private static final int FURNACE_HAND = 2 + 27;
    private static final int CRUSHER_HAND = 4 + 27;
    private static final int MIXER_HAND = 5 + 27;
    /** 液体の機械の画面で、手持ちの初めの枠と、1 つ目の見本の枠の中央。 */
    private static final int HAND_X = 16;
    private static final int HAND_Y = 150;
    private static final int SAMPLE_X = 58;
    private static final int SAMPLE_Y = 47;
    private static final int BATTERY_HAND = 1 + 27;

    /** クライアント側だけで使う。サーバーが {@code settle} に答えたか。 */
    static boolean settled;

    private final TckClient client;
    private final TckClientScreens screens;
    private final Consumer<String> ask;
    private final BiConsumer<String, String> report;

    /** @param ask サーバーの {@link #answer} に命令を送る */
    TckClientMachines(TckClient client, TckClientScreens screens, Consumer<String> ask, BiConsumer<String, String> report) {
        this.client = client;
        this.screens = screens;
        this.ask = ask;
        this.report = report;
    }

    // ---- クライアント

    void steps(TckSteps steps) {
        steps.then(() -> ask.accept("prepare"));
        furnace(steps);
        crusher(steps);
        battery(steps);
        if (TckFluids.available) {
            mixer(steps);
        }
        ledger(steps);
        synced(steps);
    }

    /**
     * クライアントに届いた値。検査用の MOD が、右クリックしたときにクライアントで読んで、サーバーに知らせる。
     * 値は、届かないはずの calls を最後に並べる。
     */
    private void synced(TckSteps steps) {
        steps.then(() -> ask.accept("strength signal 5"));
        look(steps);
        steps.then(() -> ask.accept("strength signal 9"));
        look(steps);
        // 離れている間に変えた値は、チャンクと一緒に届く
        steps.then(() -> ask.accept("leave"));
        settle(steps);
        steps.ticks(20);
        steps.then(() -> ask.accept("strength signal 11"));
        steps.then(() -> screens.aim(SIGNAL));
        steps.ticks(80);
        steps.then(() -> client.screenshot("pipes.png"));
        look(steps);
        settle(steps);
    }

    /**
     * プレイヤーの周りのチャンクがそろうのを待つ。生成や読み込みの途中のチャンクを残してサーバーを止めると、
     * 1.21.1 では ChunkMap.processUnloads が同じチャンクを積み直し続け、終了処理が終わらない。
     */
    void settle(TckSteps steps) {
        settle(steps, "settle");
    }

    void settleNether(TckSteps steps) {
        settle(steps, "settleNether");
    }

    private void settle(TckSteps steps, String question) {
        steps.then(() -> settled = false);
        steps.until("周りのチャンクがそろう", () -> {
            ask.accept(question);
            return settled;
        });
    }

    private void look(TckSteps steps) {
        steps.then(() -> screens.aim(SIGNAL));
        steps.ticks(20);
        steps.then(client::rightClick);
        steps.ticks(10);
        steps.then(() -> ask.accept("seen"));
    }

    /** ガラスは 200 tick でできて、1 tick に 20 を使う。値は、進み、時間、蓄えた量の順。 */
    private void furnace(TckSteps steps) {
        steps.then(() -> ask.accept("charge furnace 1000"));
        screens.open(steps, "furnace", FURNACE, "Sample Electric Furnace");
        steps.then(() -> {
            report.accept("client.furnace.values", values());
            // 砂 64 個で素材の枠が埋まる。残りの砂とガラスは、完成品の枠には入らない
            client.shiftClick(FURNACE_HAND);
            client.shiftClick(FURNACE_HAND + 1);
            client.shiftClick(FURNACE_HAND + 2);
        });
        waitFor(steps, "[50, 200, 0]");
        steps.then(() -> {
            report.accept("client.furnace.shift", screens.contents(2));
            ask.accept("look furnace");
            // 焼けている途中で閉じて、開き直す。遅れたサーバーは tick をまとめて進めるので、数秒は動く量にする
            ask.accept("charge furnace 2800");
        });
        steps.until("電気炉が動く", () -> client.screenValues()[2] > 0);
        steps.then(() -> {
            report.accept("client.furnace.closedWhileRunning", String.valueOf(client.screenValues()[2] > 0));
            client.closeScreen();
        });
        screens.open(steps, "furnace-reopened", FURNACE, "Sample Electric Furnace");
        waitFor(steps, "[190, 200, 0]");
        steps.then(() -> ask.accept("charge furnace 4200"));
        steps.ticks(40);
        steps.then(() -> {
            client.screenshot("furnace-running.png");
            client.hover(16, 47);
        });
        steps.ticks(5);
        steps.then(() -> client.screenshot("furnace-energy.png"));
        waitFor(steps, "[0, 200, 0]");
        steps.then(() -> {
            report.accept("client.furnace.finished", screens.contents(2));
            client.shiftClick(1);
        });
        steps.ticks(10);
        steps.then(() -> {
            report.accept("client.furnace.taken", screens.contents(2));
            ask.accept("look furnace");
            client.closeScreen();
        });
        steps.ticks(5);
    }

    private void crusher(TckSteps steps) {
        screens.open(steps, "crusher", CRUSHER, "Sample Crusher");
        steps.then(() -> {
            // 2 つの素材の枠が埋まったら、3 つめは入らない
            client.shiftClick(CRUSHER_HAND + 3);
            client.shiftClick(CRUSHER_HAND + 4);
            client.shiftClick(CRUSHER_HAND + 5);
        });
        steps.ticks(10);
        steps.then(() -> {
            client.screenshot("crusher-filled.png");
            report.accept("client.crusher.shift", screens.contents(4) + " " + values());
            ask.accept("look crusher");
            client.closeScreen();
        });
        steps.ticks(5);
    }

    /** int に入らない量。蓄えられる量より多く渡しても、上限で止まる。 */
    private void battery(TckSteps steps) {
        steps.then(() -> ask.accept("charge battery 6000000000"));
        screens.open(steps, "battery", BATTERY, "Sample Battery");
        steps.then(() -> {
            report.accept("client.battery.full", values());
            ask.accept("drain battery 2500000000");
            client.hover(88, 47);
        });
        waitFor(steps, "[2500000000]");
        steps.ticks(5);
        steps.then(() -> {
            client.screenshot("battery-half.png");
            ask.accept("fuel battery");
        });
        steps.until("石炭が届く", () -> !client.slot(BATTERY_HAND + 6).isEmpty());
        steps.then(() -> {
            RecipeBackend recipes = CrossForgeRuntime.get().backend().recipes().orElseThrow(IllegalStateException::new);
            report.accept("client.fuels", recipes.burnTime(client.slot(BATTERY_HAND + 6)) + " " + recipes.burnTime(client.slot(BATTERY_HAND + 5)));
            // 燃料だけが入る枠。クライアントの予想では石も入るが、サーバーが断って戻す
            client.shiftClick(BATTERY_HAND + 5);
            client.shiftClick(BATTERY_HAND + 6);
        });
        steps.ticks(10);
        steps.then(() -> {
            report.accept("client.battery.fuel", TckBlockEntities.describe(client.slot(0)));
            ask.accept("look battery");
            client.closeScreen();
        });
        steps.ticks(5);
    }

    /** タンク、文字、ボタン。値の並びは、矢印の 2 つ、タンクの種類と量が 3 組、文字の 4 つ、ボタンの文字の番号、見本の枠の 2 つ。 */
    private void mixer(TckSteps steps) {
        steps.then(() -> ask.accept("mixer"));
        screens.open(steps, "mixer", MIXER, "Sample Mixer");
        steps.until("値が届く", () -> client.screenValues()[5] == 500);
        steps.then(() -> {
            report.accept("client.mixer.values", tanks());
            // ボタンのすぐ外と、枠の上では、押したことにならない
            client.click(69, 17);
            client.click(70, 31);
            client.click(108, 35);
        });
        steps.ticks(10);
        steps.then(() -> {
            report.accept("client.mixer.outside", tanks());
            client.click(70, 17);
        });
        steps.until("ボタンで処理が変わる", () -> client.screenValues()[12] == 1);
        steps.then(() -> client.click(125, 30));
        steps.until("もう 1 度変わる", () -> client.screenValues()[12] == 2);
        steps.until("水が集まる", () -> client.screenValues()[7] >= 1500);
        steps.then(() -> client.hover(98, 24));
        steps.ticks(5);
        steps.then(() -> {
            client.screenshot("mixer-button.png");
            client.hover(36, 60);
        });
        steps.ticks(5);
        steps.then(() -> {
            client.screenshot("mixer-tank.png");
            ask.accept("sample");
        });
        steps.ticks(10);
        samples(steps);
        steps.then(client::closeScreen);
        steps.ticks(5);
        // 手に持ったバケツで右クリックすると、画面は開かない
        steps.then(() -> ask.accept("bucket"));
        steps.ticks(10);
        steps.then(client::rightClick);
        steps.ticks(20);
        steps.then(() -> {
            report.accept("client.mixer.bucket", "[" + client.screenTitle() + "]");
            ask.accept("bucket.look");
        });
        steps.ticks(5);
    }

    /**
     * 在庫の一覧。値の並びは、ページ、ページの数、選んだ枠、選んだ物の番号と数、頼む数、枠ごとの番号と数。
     * アイテムの番号は版で違うので、0 かどうかだけを見る。
     */
    private void ledger(TckSteps steps) {
        steps.then(() -> ask.accept("ledger"));
        screens.open(steps, "ledger", LEDGER, "Sample Ledger");
        steps.until("在庫が届く", () -> client.screenValues()[1] == 2);
        steps.then(() -> {
            report.accept("client.ledger.values", stock());
            // 何も選んでいなければ、頼めない
            client.click(150, 128);
            // 3 つ目の枠。数の字の上でも選べる
            client.click(52, 40);
        });
        steps.until("選んだ物が届く", () -> client.screenValues()[2] == 3);
        steps.then(() -> client.click(118, 128));
        steps.until("数が増える", () -> client.screenValues()[5] == 64);
        steps.then(() -> client.click(97, 128));
        steps.until("もう 1 度増える", () -> client.screenValues()[5] == 65);
        steps.then(() -> {
            report.accept("client.ledger.chosen", stock());
            client.click(150, 128);
            client.hover(52, 24);
        });
        steps.ticks(5);
        steps.then(() -> {
            client.screenshot("ledger-chosen.png");
            // 次のページの 2 つ目
            client.click(88, 108);
        });
        steps.until("次のページが届く", () -> client.screenValues()[0] == 1);
        steps.then(() -> client.click(34, 24));
        steps.until("次のページの物が選ばれる", () -> client.screenValues()[2] == 2);
        steps.then(() -> {
            report.accept("client.ledger.next", stock());
            // 画面に無い番号と、違う画面の番号
            press(client.screenNumber(), 34);
            press(client.screenNumber(), -1);
            press(client.screenNumber() + 1, 33);
        });
        steps.ticks(10);
        steps.then(() -> press(client.screenNumber(), 33));
        steps.ticks(10);
        steps.then(() -> {
            ask.accept("ledger.look");
            client.closeScreen();
        });
        steps.ticks(5);
    }

    /** 初めの 6 つの値と、このページに並んでいる物の、数。 */
    private String stock() {
        long[] values = client.screenValues();
        StringBuilder text = new StringBuilder(values[0] + " " + values[1] + " " + values[2] + " " + (values[3] != 0) + " " + values[4] + " " + values[5] + " |");
        for (int index = 6; index < values.length; index += 2) {
            text.append(values[index] == 0 ? "" : " " + values[index + 1]);
        }
        return text.toString();
    }

    /** 見本の枠。手持ちには、ダイヤモンド 5 個と石 3 個がある。アイテムの番号は版で違うので、値は 0 かどうかだけを見る。 */
    private void samples(TckSteps steps) {
        steps.then(() -> {
            client.click(HAND_X, HAND_Y);
            client.click(SAMPLE_X, SAMPLE_Y);
        });
        steps.until("見本が届く", () -> client.screenValues()[13] != 0);
        look(steps, "set");
        steps.then(() -> {
            // 番号は、ボタンの 0 と、見本の 1 と 2 だけ。届いたら空になる 2 も、違う画面の番号なら捨てる
            for (int part : new int[] {3, -1, Integer.MIN_VALUE, Integer.MAX_VALUE}) {
                press(client.screenNumber(), part);
            }
            press(client.screenNumber() + 1, 2);
        });
        look(steps, "unknown");
        steps.then(() -> {
            // 手持ちに戻してから、説明を出す
            client.click(HAND_X, HAND_Y);
            client.hover(SAMPLE_X, SAMPLE_Y);
        });
        steps.ticks(5);
        steps.then(() -> {
            client.screenshot("mixer-sample.png");
            client.shiftClick(MIXER_HAND + 1);
        });
        look(steps, "shift");
        steps.then(() -> client.click(SAMPLE_X, SAMPLE_Y));
        steps.until("見本が空になる", () -> client.screenValues()[13] == 0);
        look(steps, "cleared");
        steps.then(() -> {
            client.click(HAND_X, HAND_Y);
            client.click(SAMPLE_X, SAMPLE_Y);
        });
        steps.until("見本がもう 1 度届く", () -> client.screenValues()[13] != 0);
        steps.then(() -> client.click(SAMPLE_X + 80, SAMPLE_Y));
        steps.until("2 つ目の見本の処理が動く", () -> client.screenValues()[13] == 0);
        look(steps, "second");
        steps.then(() -> client.click(HAND_X, HAND_Y));
        steps.ticks(5);
    }

    private void look(TckSteps steps, String name) {
        steps.ticks(10);
        steps.then(() -> {
            report.accept("client.mixer.sample." + name, screens.contents(5) + " | " + TckBlockEntities.describe(client.carried()) + " | " + client.screenValues()[14]);
            ask.accept("sample.look " + name);
        });
        steps.ticks(5);
    }

    /** 改造したクライアントのように、画面に無い番号でも送る。 */
    static void press(int screen, int part) {
        CrossForgeRuntime.get().backend().network().sendToServer(TckPlayer.pressed(screen, part));
    }

    /** タンクの種類と量と、ボタンの文字の番号。 */
    private String tanks() {
        long[] values = client.screenValues();
        return Arrays.toString(Arrays.copyOfRange(values, 2, 8)) + " " + values[12];
    }

    private String values() {
        return Arrays.toString(client.screenValues());
    }

    /** 開いたままの画面に、値が届くまで待つ。 */
    private void waitFor(TckSteps steps, String expected) {
        steps.until("画面の値が " + expected + " になる", () -> values().equals(expected));
    }

    // ---- サーバー

    static void answer(TckHost host, Map<String, Object> seen, String question, MessageContext ctx) {
        TckWorld world = host.world();
        TckPlayer player = world.player(ctx.player().name());
        String[] words = question.split(" ");
        int ground = world.ground();
        BlockPosition furnace = BlockPosition.of(FURNACE, ground, 0);
        BlockPosition crusher = BlockPosition.of(CRUSHER, ground, 0);
        BlockPosition battery = BlockPosition.of(BATTERY, ground, 0);
        BlockPosition mixer = BlockPosition.of(MIXER, ground, 0);
        BlockPosition ledger = BlockPosition.of(LEDGER, ground, 0);
        BlockPosition signal = BlockPosition.of(SIGNAL, ground, 0);
        BlockPosition pos = words.length == 1 ? null : words[1].equals("furnace") ? furnace : words[1].equals("crusher") ? crusher : battery;
        switch (words[0]) {
            case "prepare":
                world.command("setblock " + TckWand.words(furnace) + " " + TckWand.MOD + ":electric_furnace[facing=south]");
                world.command("setblock " + TckWand.words(crusher) + " " + TckWand.MOD + ":crusher[facing=south]");
                world.command("setblock " + TckWand.words(battery) + " " + TckWand.MOD + ":battery");
                world.command("setblock " + TckWand.words(signal) + " " + TckWand.MOD + ":signal[direction=south]");
                new TckWand(host).ask("put", signal, "calls", "3");
                world.command("fill 13 " + ground + " -3 15 " + (ground + 1) + " -2 " + TckWand.MOD + ":pipe");
                world.force(signal, true);
                String[] items = {"sand", "sand", "glass", "cobblestone", "dirt", "stone"};
                int[] counts = {64, 10, 5, 3, 7, 9};
                for (int index = 0; index < 36; index++) {
                    player.setInventory(index, TckBlockEntities.stack("minecraft:" + (index < items.length ? items[index] : "stone"),
                            index < items.length ? counts[index] : 0));
                }
                break;
            case "mixer":
                world.command("setblock " + TckWand.words(mixer) + " " + TckWand.MOD + ":mixer");
                // 丸石と黒曜石のレシピには足りない量
                for (String fluid : new String[] {"minecraft:water", "minecraft:lava"}) {
                    world.fluidPort(mixer, Direction.UP).get().insert(fluid, 500, true);
                }
                for (int index = 0; index < 36; index++) {
                    player.setInventory(index, TckBlockEntities.stack("minecraft:stone", 0));
                }
                break;
            case "ledger":
                world.command("setblock " + TckWand.words(ledger) + " " + TckWand.MOD + ":ledger");
                break;
            case "ledger.look":
                seen.put("server.ledger", new TckWand(host).ask("orders", ledger));
                break;
            case "sample":
                player.setInventory(0, TckBlockEntities.stack("minecraft:diamond", 5));
                player.setInventory(1, TckBlockEntities.stack("minecraft:stone", 3));
                break;
            case "sample.look":
                seen.put("server.mixer.sample." + words[1], new TckWand(host).ask("sample", mixer) + " | " + player.openSlots() + " slots | " + TckScreens.state(player));
                break;
            case "bucket":
                player.setInventory(0, TckBlockEntities.stack("minecraft:lava_bucket", 1));
                break;
            case "bucket.look":
                seen.put("server.mixer.bucket", TckScreens.inventory(player) + " | " + new TckWand(host).ask("mixer", mixer).replaceAll(", water \\d+, mode 2$", ""));
                break;
            case "fuel":
                player.setInventory(6, TckBlockEntities.stack("minecraft:coal", 2));
                break;
            case "strength":
                new TckWand(host).ask("put", signal, "strength", words[2]);
                break;
            case "leave":
                world.command("tp " + ctx.player().name() + " 2000.5 " + ground + " 3 180 30");
                break;
            case "settle":
            case "settleNether":
                TckWorld here = words[0].equals("settle") ? world : world.nether();
                Position at = ctx.player().position();
                // 描画距離の 10 チャンクより、版ごとの差の分だけ内側を見る
                if (IntStream.rangeClosed(-8, 8).allMatch(dx -> IntStream.rangeClosed(-8, 8)
                        .allMatch(dz -> here.isLoaded(BlockPosition.of((int) at.x() + dx * 16, ground, (int) at.z() + dz * 16))))) {
                    TckNetwork.settled.send(ctx.player(), "");
                }
                break;
            case "seen":
                // ほかのブロックの処理の記録も混ざる
                String found = Arrays.stream(new TckWand(host).ask("log", signal).split(" ")).filter(word -> word.contains(":")).collect(Collectors.joining(" "));
                seen.merge("client.synced", found, (before, now) -> before + " -> " + now);
                break;
            case "look":
                seen.merge("server." + words[1], TckScreens.inventory(player) + " | " + TckBlockEntities.contents(world, pos),
                        (before, now) -> before + " -> " + now);
                break;
            default:
                new TckWand(host).ask(words[0], pos, words[2]);
        }
    }
}
