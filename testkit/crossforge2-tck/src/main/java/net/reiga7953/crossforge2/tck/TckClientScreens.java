package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.network.MessageContext;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Direction;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** 実際のクライアントでブロックの画面を開く手順。サーバー側の準備と確認は、命令を送って頼む。 */
final class TckClientScreens {
    /** ブロックを置く場所の x。高さは地面の上で、z は 0。 */
    private static final int CRATE = 0;
    private static final int VAULT = 2;
    private static final int MACHINE = 4;

    private final TckClient client;
    private final Consumer<String> ask;
    private final BiConsumer<String, String> report;

    /** @param ask サーバーの {@link #answer} に命令を送る */
    TckClientScreens(TckClient client, Consumer<String> ask, BiConsumer<String, String> report) {
        this.client = client;
        this.ask = ask;
        this.report = report;
    }

    // ---- クライアント

    void steps(TckSteps steps) {
        steps.then(() -> {
            client.prepare();
            ask.accept("prepare");
        });
        // 地形とブロックが描かれるまで待つ
        steps.ticks(100);
        steps.then(() -> client.screenshot("blocks.png"));

        open(steps, "crate", CRATE, "Sample Crate");
        steps.then(() -> {
            report.accept("client.crate", contents(54));
            client.shiftClick(0);
            client.shiftClick(54 + 27);
        });
        steps.ticks(10);
        steps.then(() -> {
            report.accept("client.crate.shift", contents(54));
            // ゲームの通信と MOD の通信を 1 tick に続けて送っても、送った順に処理される。別の列で待つと、必ず片方がまとまる
            for (int round = 0; round < 10; round++) {
                client.shiftClick(0);
                ask.accept("order crate");
                client.shiftClick(54 + 27 + 7);
                ask.accept("order crate");
            }
        });
        steps.ticks(10);
        steps.then(() -> {
            ask.accept("look crate");
            client.closeScreen();
        });
        steps.ticks(10);
        steps.then(() -> ask.accept("look closed"));

        // 逆の向きも同じ
        steps.then(() -> ask.accept("swap"));
        steps.ticks(10);
        steps.then(() -> {
            report.accept("client.order", TckNetwork.opened());
            client.closeScreen();
        });
        steps.ticks(5);

        // 決まりのある枠。予想が外れても、サーバーの中身に戻る。値は、開いたあとの変化も届く
        steps.then(() -> ask.accept("values 7500000000 40"));
        open(steps, "machine", MACHINE, "Sample Machine");
        steps.then(() -> {
            report.accept("client.machine.values", Arrays.toString(client.screenValues()));
            ask.accept("values 2500000000 100");
            client.shiftClick(3 + 27 + 1);
        });
        steps.ticks(10);
        steps.then(() -> client.screenshot("machine-changed.png"));
        steps.then(() -> {
            report.accept("client.machine.values.changed", Arrays.toString(client.screenValues()));
            report.accept("client.machine.shift", contents(3));
            ask.accept("look machine");
            client.closeScreen();
        });
        steps.ticks(5);

        open(steps, "vault", VAULT, "Big Sample Crate");
        steps.then(() -> {
            report.accept("client.vault", contents(108));
            ask.accept("break");
        });
        steps.until("壊れたブロックの画面が閉じる", () -> client.screenTitle().isEmpty());
        steps.then(() -> ask.accept("look broken"));
    }

    void open(TckSteps steps, String name, int x, String title) {
        steps.then(() -> aim(x));
        steps.ticks(20);
        TckSuite.openScreen(steps, client, title);
        steps.until(title + " の画面が開く", () -> client.screenTitle().equals(title));
        steps.ticks(10);
        steps.then(() -> client.screenshot(name + ".png"));
    }

    void aim(int x) {
        ask.accept("aim " + x);
    }

    /** ブロックの枠と、持ち物の枠。 */
    String contents(int size) {
        List<String> filled = new ArrayList<>();
        for (int slot = 0; slot < size + 36; slot++) {
            if (!client.slot(slot).isEmpty()) {
                filled.add(slot + ":" + TckBlockEntities.describe(client.slot(slot)));
            }
        }
        return String.join(" ", filled);
    }

    // ---- サーバー

    static void answer(TckHost host, Map<String, Object> seen, String question, MessageContext ctx) {
        TckWorld world = host.world();
        TckPlayer player = world.player(ctx.player().name());
        String[] words = question.split(" ");
        int ground = world.ground();
        BlockPosition crate = BlockPosition.of(CRATE, ground, 0);
        BlockPosition vault = BlockPosition.of(VAULT, ground, 0);
        BlockPosition machine = BlockPosition.of(MACHINE, ground, 0);
        switch (words[0]) {
            case "prepare":
                world.command("time set 6000");
                world.command("weather clear");
                // 世界を作ったときに生まれた動物が、照準を遮ることがある
                world.command("kill @e[type=!player]");
                for (BlockPosition pos : List.of(crate, machine, vault)) {
                    String block = pos == crate ? "crate" : pos == vault ? "vault" : "machine";
                    world.command("setblock " + TckWand.words(pos) + " " + TckWand.MOD + ":" + block + "[facing=south]");
                }
                insert(world, crate, 0, "minecraft:stone", 64);
                insert(world, crate, 8, "minecraft:ender_pearl", 16);
                insert(world, crate, 53, "minecraft:diamond_pickaxe", 1);
                insert(world, vault, 0, "minecraft:bookshelf", 7);
                insert(world, vault, 11, "minecraft:lava_bucket", 1);
                insert(world, vault, 107, "minecraft:gold_block", 33);
                insert(world, machine, 0, "minecraft:cobblestone", 12);
                give(player, 0, "minecraft:cobblestone", 30);
                give(player, 1, "minecraft:stone", 40);
                give(player, 9, "minecraft:dirt", 5);
                give(player, 35, "minecraft:bucket", 3);
                world.command("tp " + ctx.player().name() + " 2.5 " + ground + " 5 180 15");
                break;
            case "values":
                TckWand wand = new TckWand(host);
                wand.ask("put", machine, "energy", words[1]);
                wand.ask("put", machine, "percent", words[2]);
                break;
            case "aim":
                world.command("tp " + ctx.player().name() + " " + words[1] + ".5 " + ground + " 3 180 30");
                break;
            case "order":
                seen.merge("server.order", player.slot(0).isEmpty() ? "-" : "x", (before, now) -> before + "" + now);
                break;
            case "swap":
                for (int round = 0; round < 5; round++) {
                    player.rightClick(crate);
                    TckNetwork.sendOpened(ctx);
                    player.rightClick(vault);
                    TckNetwork.sendOpened(ctx);
                }
                break;
            case "break":
                world.command("setblock " + TckWand.words(vault) + " minecraft:air destroy");
                break;
            default:
                seen.put("server." + words[1], player.openSlots() + " | " + TckScreens.inventory(player)
                        + " | " + TckBlockEntities.contents(world, words[1].equals("machine") ? machine : words[1].equals("broken") ? vault : crate));
        }
    }

    private static void insert(TckWorld world, BlockPosition pos, int slot, String id, int count) {
        CrossItemStack stack = TckBlockEntities.stack(id, count);
        world.port(pos, Direction.UP).get().insert(slot, stack, true);
    }

    private static void give(TckPlayer player, int index, String id, int count) {
        player.setInventory(index, TckBlockEntities.stack(id, count));
    }
}
