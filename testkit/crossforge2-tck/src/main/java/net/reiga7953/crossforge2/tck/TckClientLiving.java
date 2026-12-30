package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.network.MessageContext;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Position;

import java.util.Arrays;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * 実際のクライアントで、自分の動きを変える処理と、使う順を見る手順。wand の右クリックは、クライアントから始める。
 * どれも、サーバーが動かしたあとに、クライアントが古い位置を送り返して引き戻さないかを確かめる。
 */
final class TckClientLiving {
    /** ほかの手順のブロックから離した、平らな場所。 */
    private static final int X = 20;
    private static final int Z = 5;

    private final TckClient client;
    private final TckClientScreens screens;
    private final Consumer<String> ask;
    private final BiConsumer<String, String> report;

    /** @param ask サーバーの {@link #answer} に命令を送る */
    TckClientLiving(TckClient client, TckClientScreens screens, Consumer<String> ask, BiConsumer<String, String> report) {
        this.client = client;
        this.screens = screens;
        this.ask = ask;
        this.report = report;
    }

    // ---- クライアント

    void steps(TckSteps steps) {
        // 手に持ったアイテムより、ブロックの画面が先
        steps.then(() -> ask.accept("hold sight 0 0 0 1"));
        screens.open(steps, "crate-with-wand", 0, "Oak Crate");
        steps.then(() -> {
            ask.accept("result blockFirst");
            client.closeScreen();
            report.accept("client.tooltip", TckLiving.ownTooltip(client.tooltip(0)).toString());
        });
        steps.ticks(5);

        // 平らな世界に湧くスライムに、押されたり殴られたりしないようにする
        steps.then(() -> ask.accept("difficulty peaceful"));
        steps.then(() -> ask.accept("stand"));
        steps.ticks(20);
        act(steps, "sight", "sight 0 0 0 0");
        act(steps, "living", "living x y z 1");
        act(steps, "place.ownBody", "placeBlock x y-1 z UP");
        act(steps, "teleport.failed", "teleport x y-1 z");
        steps.then(() -> report.accept("client.teleport.failed", place()));
        act(steps, "teleport", "teleport x+4 y z");
        steps.then(() -> report.accept("client.teleport", place()));

        // 速さの上限。サーバーが引き戻さず、飛んでいる途中の瞬間移動で、落ちた距離も消える
        act(steps, "launch", "launch 0 0 0 3.9 3.9 3.9");
        steps.then(() -> {
            report.accept("client.launch.flying", String.valueOf(client.position().x() > X + 10));
            ask.accept("flying " + client.position().x());
        });
        act(steps, "launch.landing", "teleport x y z");
        steps.ticks(20);
        act(steps, "launch.health", "living x y z 1");
        steps.then(() -> report.accept("client.launch.landed", place()));

        steps.then(() -> ask.accept("gamemode creative"));
        act(steps, "damage.creative", "hurtMe 0 0 0 3");
        steps.then(() -> ask.accept("gamemode survival"));
        act(steps, "damage", "hurtMe 0 0 0 3");

        act(steps, "message", "message 0 0 0 TCK");
        steps.then(() -> client.screenshot("message.png"));
        steps.then(() -> ask.accept("hold dust x y+1 z-3"));
        steps.ticks(5);
        steps.then(client::rightClick);
        steps.ticks(4);
        steps.then(() -> client.screenshot("dust.png"));
        steps.then(() -> ask.accept("difficulty easy"));
        steps.ticks(5);
    }

    private void act(TckSteps steps, String name, String command) {
        steps.then(() -> ask.accept("hold " + command));
        steps.ticks(5);
        steps.then(client::rightClick);
        steps.ticks(10);
        steps.then(() -> ask.accept("result " + name));
    }

    /** 高さは、地面からの差にする。 */
    private String place() {
        Position pos = client.position();
        return pos.x() + " " + (pos.y() - Math.floor(pos.y())) + " " + pos.z();
    }

    // ---- サーバー

    static void answer(TckHost host, Map<String, Object> seen, String question, MessageContext ctx) {
        TckWorld world = host.world();
        String name = ctx.player().name();
        TckPlayer player = world.player(name);
        int ground = world.ground();
        String[] words = question.split(" ");
        switch (words[0]) {
            case "hold":
                BlockPosition pos = BlockPosition.of(coordinate(words[2], X), coordinate(words[3], ground), coordinate(words[4], Z));
                player.setInventory(0, TckWand.wand(words[1], pos, Arrays.copyOfRange(words, 5, words.length)));
                break;
            case "result":
                seen.put("server." + words[1], aboveGround(TckWand.result(player.inventory(0)), ground));
                break;
            case "stand":
                world.command("tp " + name + " " + (X + 0.5) + " " + ground + " " + (Z + 0.5) + " 180 0");
                break;
            case "flying":
                // 送られてくるまでに少し進むので、ぴったりとは合わない
                seen.put("server.launch.together", Math.abs(player.position().x() - Double.parseDouble(words[1])) < 10);
                break;
            case "difficulty":
                world.command(question);
                break;
            default:
                world.command("gamemode " + words[1] + " " + name);
        }
    }

    /** 位置で終わる答えの高さを、地面からの差にする。地面の高さは版で違う。 */
    private static String aboveGround(String answer, int ground) {
        if (!answer.matches("(.* )?-?\\d+\\.\\d+ -?\\d+\\.\\d+ -?\\d+\\.\\d+")) {
            return answer;
        }
        String[] words = answer.split(" ");
        int y = words.length - 2;
        words[y] = String.valueOf(Math.round((Double.parseDouble(words[y]) - ground) * 100) / 100.0);
        return String.join(" ", words);
    }

    /** 数か、x、y-1 のように書いた、試験場からの位置。 */
    private static int coordinate(String word, int base) {
        return Character.isLetter(word.charAt(0)) ? base + (word.length() == 1 ? 0 : Integer.parseInt(word.substring(1))) : Integer.parseInt(word);
    }
}
