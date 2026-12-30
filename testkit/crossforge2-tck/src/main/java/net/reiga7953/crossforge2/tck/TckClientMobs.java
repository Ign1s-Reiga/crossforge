package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.network.MessageContext;
import net.reiga7953.crossforge2.api.world.BlockPosition;

import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * 実際のクライアントで、生き物の右クリックと、独自の生き物を見る手順。見た目は、mobs-*.png を人が見る。
 * 明るさと色を比べられるように、バニラのニワトリを右の端に並べる。
 */
final class TckClientMobs {
    /** 牛を右クリックする場所。ほかの手順のブロックから離す。 */
    private static final int COW = 27;
    /** 並べる生き物の、左の端。 */
    private static final int ROW = 34;
    /** 前から順に、南、西、北、東を向いたもの。 */
    private static final int SIDES = 4;

    private static final int STAGES = 3;

    private final TckClient client;
    private final TckClientMachines machines;
    private final Consumer<String> ask;
    private final BiConsumer<String, String> report;
    private BlockPosition first;

    /** @param ask サーバーの {@link #answer} に命令を送る */
    TckClientMobs(TckClient client, TckClientMachines machines, Consumer<String> ask, BiConsumer<String, String> report) {
        this.client = client;
        this.machines = machines;
        this.ask = ask;
        this.report = report;
    }

    // ---- クライアント

    /** 生き物の右クリックは、どのターゲットでも見る。 */
    void steps(TckSteps steps) {
        steps.then(() -> ask.accept("cow"));
        for (String answer : new String[] {"pass", "success"}) {
            steps.then(() -> ask.accept("prod " + answer));
            steps.ticks(20);
            steps.then(client::rightClick);
            steps.ticks(10);
            steps.then(() -> ask.accept("prodded " + answer));
        }
        steps.then(() -> ask.accept("clear"));
        if (!TckNature.has("mob.register")) {
            return;
        }
        // 倒した牛が消えるまで
        steps.ticks(30);
        steps.then(() -> {
            first = BlockPosition.of(ROW, (int) Math.floor(client.position().y()), 0);
            ask.accept("summon {}");
        });
        row(steps, "sides");
        steps.then(() -> report.accept("client.mob", client.mob(first)));
        steps.then(() -> ask.accept("coat clay"));
        steps.ticks(10);
        steps.then(() -> report.accept("client.mob.changed", client.mob(first)));
        steps.then(() -> client.screenshot("mobs-coat.png"));
        // 夜の暗さが、バニラの生き物と同じか
        steps.then(() -> ask.accept("time 18000"));
        row(steps, "night");
        steps.then(() -> ask.accept("time 6000"));
        // 離れている間に変えた分も届く
        steps.then(() -> ask.accept("leave"));
        machines.settle(steps);
        steps.ticks(20);
        steps.then(() -> ask.accept("coat faces"));
        steps.then(() -> ask.accept("look"));
        machines.settle(steps);
        steps.until("生き物が見える", () -> !client.mob(first).isEmpty());
        steps.ticks(20);
        steps.then(() -> report.accept("client.mob.back", client.mob(first)));
        // 赤い間は 10 tick なので、すぐに撮る
        steps.then(() -> ask.accept("hurt"));
        steps.ticks(1);
        steps.then(() -> client.screenshot("mobs-hurt.png"));
        steps.ticks(20);
        steps.then(() -> ask.accept("clear"));
        steps.ticks(6);
        steps.then(() -> client.screenshot("mobs-dying.png"));
        steps.ticks(30);
        steps.then(() -> ask.accept("summon {Age:-24000}"));
        row(steps, "child");
        steps.then(() -> ask.accept("clear"));
        steps.ticks(30);
        // 歩いて、脚と羽が動くところ。空中から落とす
        steps.then(() -> ask.accept("walk"));
        for (int i = 0; i < 3; i++) {
            int shot = i;
            steps.ticks(4);
            steps.then(() -> client.screenshot("mobs-walk-" + shot + ".png"));
        }
        steps.then(() -> ask.accept("clear"));
        steps.ticks(30);
        stages(steps);
    }

    /** 段ごとの大きさ。左から 0、1、2。下は地面で翼を畳み、上は空中で広げている。 */
    private void stages(TckSteps steps) {
        steps.then(() -> ask.accept("wyrms"));
        steps.until("生き物が見える", () -> !client.body(wyrm(first, 0)).isEmpty() && !client.body(wyrm(first, STAGES - 1)).isEmpty());
        steps.then(() -> ask.accept("stages"));
        row(steps, "stages");
        steps.then(() -> {
            StringBuilder sizes = new StringBuilder();
            for (int i = 0; i < STAGES; i++) {
                String body = client.body(wyrm(first, i));
                sizes.append(i == 0 ? "" : ", ").append(body, 0, body.indexOf(" at "));
            }
            report.accept("client.wyrm.body", sizes.toString());
        });
        steps.then(() -> ask.accept("clear"));
        steps.ticks(30);
    }

    private void row(TckSteps steps, String name) {
        steps.ticks(20);
        steps.then(() -> client.screenshot("mobs-" + name + ".png"));
    }

    // ---- サーバー

    static void answer(TckHost host, Map<String, Object> nature, String question, MessageContext ctx) {
        TckWorld world = host.world();
        String name = ctx.player().name();
        int ground = world.ground();
        String[] words = question.split(" ");
        BlockPosition first = BlockPosition.of(ROW, ground, 0);
        switch (words[0]) {
            case "cow":
                world.command("time set 6000");
                world.command("summon minecraft:cow " + COW + ".5 " + ground + " 1.5 {NoAI:1b}");
                world.command("tp " + name + " " + COW + ".5 " + ground + " 4 180 20");
                break;
            case "prod":
                world.player(name).setInventory(0, TckNature.prod(words[1]));
                break;
            case "prodded":
                nature.put("server.use." + words[1], "uses " + TckNature.uses(world.player(name)));
                break;
            case "summon":
                world.force(first, true);
                for (int i = 0; i < SIDES; i++) {
                    mob(world, TckWand.MOD + ":fowl", i, words[1].substring(1, words[1].length() - 1));
                }
                mob(world, "minecraft:chicken", SIDES, words[1].substring(1, words[1].length() - 1));
                look(world, name);
                break;
            case "look":
                look(world, name);
                break;
            case "leave":
                world.command("tp " + name + " 2000.5 " + ground + " 3 180 30");
                break;
            case "time":
                world.command("time set " + words[1]);
                break;
            case "coat":
                for (int i = 0; i < SIDES; i++) {
                    new TckWand(host).ask("mobCoat", at(first, i), words[1]);
                }
                break;
            case "hurt":
                for (int i = 0; i <= SIDES; i++) {
                    new TckWand(host).ask("hurt", at(first, i), "1");
                }
                break;
            case "wyrms":
                for (int i = 0; i < STAGES; i++) {
                    for (int up = 0; up < 2; up++) {
                        BlockPosition at = wyrm(first, i);
                        world.command("summon " + TckWand.MOD + ":wyrm " + at.x() + ".5 " + (at.y() + 3 * up) + " 0.5 {" + (up == 0 ? "" : "NoAI:1b,") + "Rotation:[30f,0f]}");
                    }
                }
                world.command("tp " + name + " " + (ROW + SIDES) + ".5 " + ground + " 9 180 0");
                break;
            case "stages":
                for (int i = 0; i < STAGES; i++) {
                    BlockPosition at = wyrm(first, i);
                    new TckWand(host).ask("wyrmStage", at, String.valueOf(i));
                    new TckWand(host).ask("wyrmStay", at);
                    new TckWand(host).ask("wyrmStage", BlockPosition.of(at.x(), at.y() + 3, at.z()), String.valueOf(i));
                }
                break;
            case "walk":
                for (int i = 0; i <= SIDES; i++) {
                    world.command("summon " + (i == SIDES ? "minecraft:chicken" : TckWand.MOD + ":fowl") + " " + at(first, i).x() + ".5 " + (ground + 3) + " 0.5");
                }
                break;
            default:
                world.command("kill @e[type=!player,x=" + ROW + ",y=" + ground + ",z=0,distance=..20]");
        }
    }

    private static void mob(TckWorld world, String type, int index, String data) {
        BlockPosition at = at(BlockPosition.of(ROW, world.ground(), 0), index);
        world.command("summon " + type + " " + at.x() + ".5 " + at.y() + " 0.5 {NoAI:1b,Rotation:[" + index * 90 % 360 + "f,0f]" + (data.isEmpty() ? "" : "," + data) + "}");
    }

    private static void look(TckWorld world, String name) {
        world.command("tp " + name + " " + (ROW + SIDES) + ".5 " + world.ground() + " 6 180 12");
    }

    private static BlockPosition wyrm(BlockPosition first, int index) {
        return BlockPosition.of(first.x() + 4 * index, first.y(), first.z());
    }

    /** 2 ブロックおきに並べる。 */
    private static BlockPosition at(BlockPosition first, int index) {
        return BlockPosition.of(first.x() + 2 * index, first.y(), first.z());
    }
}
