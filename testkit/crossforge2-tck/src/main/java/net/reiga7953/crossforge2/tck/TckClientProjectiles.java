package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.network.MessageContext;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Position;

import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * 実際のクライアントで、草花と弾を見る手順。草花の絵の透明な所が透けているかと、弾の絵は、plants.png と projectile.png を人が見る。
 * 比べられるように、草花の右の端に、バニラのタンポポを並べる。
 */
final class TckClientProjectiles {
    /** 並べる草花の、左の端。{@link TckClientMobs} の生き物から離す。 */
    private static final int ROW = 50;
    /** 弾の、1 tick に進む距離。 */
    private static final double SPEED = 0.1;

    private final TckClient client;
    private final Consumer<String> ask;
    private final BiConsumer<String, String> report;

    /** @param ask サーバーの {@link #answer} に命令を送る */
    TckClientProjectiles(TckClient client, Consumer<String> ask, BiConsumer<String, String> report) {
        this.client = client;
        this.ask = ask;
        this.report = report;
    }

    // ---- クライアント

    void steps(TckSteps steps) {
        if (TckNature.has("block.plant")) {
            steps.then(() -> ask.accept("plants"));
            steps.ticks(30);
            steps.then(() -> client.screenshot("plants.png"));
        }
        if (TckNature.has("projectile")) {
            // 弾は 60 tick で消える。クライアントが止まっている間に消えて見えなかったら、撃ち直す
            int[] waited = {0};
            steps.until("弾が見える", () -> {
                if (waited[0]++ % 100 == 0) {
                    ask.accept("shoot");
                }
                return !client.projectiles().isEmpty();
            });
            steps.ticks(10);
            steps.then(() -> {
                Position at = client.projectiles().get(0);
                report.accept("client.item", String.join(", ", client.projectileItems()));
                report.accept("client.moved", String.valueOf(at.x() - (ROW + 0.5) > 5 * SPEED));
                ask.accept("compare " + at.x() + " " + at.y() + " " + at.z());
                client.screenshot("projectile.png");
            });
            // サーバーで消えると、クライアントでも消える
            steps.ticks(60);
            steps.then(() -> report.accept("client.gone", String.valueOf(client.projectiles().isEmpty())));
        }
    }

    // ---- サーバー

    static void answer(TckHost host, Map<String, Object> seen, String question, MessageContext ctx) {
        TckWorld world = host.world();
        int ground = world.ground();
        String[] words = question.split(" ");
        switch (words[0]) {
            case "plants":
                world.command("time set 6000");
                String[] plants = {TckPlants.SPROUT, TckPlants.BLOOM, TckPlants.SPROUT, "minecraft:dandelion"};
                for (int i = 0; i < plants.length; i++) {
                    world.command("setblock " + (ROW + i) + " " + ground + " 1 " + plants[i]);
                }
                look(world, ctx);
                break;
            case "shoot":
                look(world, ctx);
                // 1 つ上のブロックの真ん中を通る
                String[] step = {String.valueOf(SPEED), "0", "0", "1"};
                seen.put("server.shoot", new TckWand(host).ask("shoot", BlockPosition.of(ROW, ground + 1, 2), step));
                break;
            default:
                List<Position> found = world.projectiles();
                // 位置は 20 tick に 1 回しか送らないので、同じ速さで動いていないと離れる
                seen.put("server.close", !found.isEmpty() && Math.abs(found.get(0).x() - Double.parseDouble(words[1])) < 0.5
                        && Math.abs(found.get(0).y() - Double.parseDouble(words[2])) < 0.01 && Math.abs(found.get(0).z() - Double.parseDouble(words[3])) < 0.01);
        }
    }

    private static void look(TckWorld world, MessageContext ctx) {
        world.command("tp " + ctx.player().name() + " " + (ROW + 2) + " " + world.ground() + " 4.5 180 20");
    }
}
