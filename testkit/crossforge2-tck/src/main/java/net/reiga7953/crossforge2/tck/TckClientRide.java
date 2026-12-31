package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.network.MessageContext;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Position;

import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * 実際のクライアントで、検査用の MOD の生き物（wyrm）に乗って飛ぶ手順。人が死ぬので、いちばん後に行う。
 * 通信の遅れで動いた量が少し変わるので、サーバー側で範囲を調べ、外れたときだけ数を書く。
 */
final class TckClientRide {
    /** ほかの手順のブロックから離した、平らな場所。 */
    private static final int X = 60;
    private static final int Z = 40;
    /** {@link #X} と {@link #Z} の周りの、生き物を探す広さ。 */
    private static final String FAR = "24";

    /** サーバー側だけにある。前に調べたときの、生き物の足元。 */
    private static Position from;
    /** サーバー側だけにある。前に置いた石の、手前の面。 */
    private static double face;

    private final TckClient client;
    private final TckClientMachines machines;
    private final Consumer<String> ask;
    private final BiConsumer<String, String> report;

    /** @param ask サーバーの {@link #answer} に命令を送る */
    TckClientRide(TckClient client, TckClientMachines machines, Consumer<String> ask, BiConsumer<String, String> report) {
        this.client = client;
        this.machines = machines;
        this.ask = ask;
        this.report = report;
    }

    // ---- クライアント

    void steps(TckSteps steps) {
        if (!TckNature.has("mob.ride")) {
            return;
        }
        steps.then(() -> {
            client.watchFromOutside(true);
            ask.accept("start");
        });
        steps.ticks(20);
        steps.then(() -> ask.accept("spawn"));
        steps.ticks(20);
        steps.then(() -> ask.accept("lift"));
        steps.ticks(2);
        steps.then(() -> ask.accept("mountInAir"));
        steps.ticks(20);
        mount(steps);
        steps.then(() -> {
            report.accept("client.ride.seat", String.valueOf(Math.round((client.position().y() - client.vehicle().get().y()) * 100) / 100.0));
            ask.accept("second");
        });

        steer(steps, 40, 0, -30);
        steps.then(() -> client.screenshot("ride-climb.png"));
        steps.ticks(20);
        steps.then(() -> ask.accept("climbed " + words(client.vehicle().get())));
        steps.ticks(20);
        steps.then(() -> ask.accept("still hovers"));

        look(steps, 20, 90);
        steps.then(() -> report.accept("client.ride.yaw", String.valueOf(Math.round(client.vehicleYaw()))));
        steps.then(() -> ask.accept("wall"));
        steer(steps, 50, 90, 0);
        steps.ticks(5);
        steps.then(() -> ask.accept("stopped wall"));
        look(steps, 40, -90);
        steps.then(() -> ask.accept("beam"));
        steer(steps, 50, -90, 0);
        steps.ticks(20);
        steps.then(() -> ask.accept("stopped beam"));

        for (int i = 0; i < 5; i++) {
            steps.then(() -> client.forge(100));
            steps.ticks(2);
        }
        steps.then(() -> ask.accept("still forged"));

        // 20 ブロックより高くから落ちれば、守られていない人は死ぬ
        steer(steps, 40, -90, -45);
        steps.ticks(20);
        steps.then(() -> ask.accept("high"));
        steps.until("降りる", () -> {
            boolean riding = client.vehicle().isPresent();
            client.steer(false, riding, 0, 0);
            return !riding;
        });
        steps.ticks(5);
        steps.then(() -> client.screenshot("ride-fall.png"));
        steps.ticks(200);
        steps.then(() -> ask.accept("landed"));

        mount(steps);
        steer(steps, 20, 90, -30);
        steps.then(() -> ask.accept("border"));
        steer(steps, 60, 90, 0);
        steps.ticks(5);
        steps.then(() -> ask.accept("stopped border"));
        steps.then(() -> ask.accept("nether"));
        steps.ticks(60);
        machines.settleNether(steps);
        steps.then(() -> ask.accept("fromNether"));
        steps.ticks(80);

        mount(steps);
        steer(steps, 30, 0, -45);
        steps.ticks(20);
        steps.then(() -> ask.accept("leaving"));
        steps.ticks(5);
        steps.then(client::reconnect);
        steps.ticks(20);
        steps.until("乗ったまま戻る", () -> client.vehicle().isPresent());
        steps.ticks(10);
        steps.then(() -> ask.accept("returned"));
        steps.then(() -> ask.accept("killRider"));
        steps.ticks(20);
        steps.then(client::respawn);
        steps.ticks(20);
        steps.then(() -> ask.accept("back"));
        steps.ticks(40);
        steps.then(() -> ask.accept("riderDied"));
        steps.ticks(80);

        mount(steps);
        steer(steps, 15, 0, -30);
        steps.then(() -> ask.accept("killWyrm"));
        steps.ticks(60);
        steps.then(() -> {
            report.accept("client.ride.end", client.vehicle().isPresent() ? "rides" : "alone");
            ask.accept("wyrmDied");
        });
        machines.settle(steps);
    }

    private void mount(TckSteps steps) {
        steps.then(() -> ask.accept("near"));
        steps.ticks(20);
        steps.then(() -> ask.accept("mount"));
        steps.until("乗る", () -> client.vehicle().isPresent());
        look(steps, 40, 0);
    }

    /** 前のキーを押し続けて、離す。 */
    private void steer(TckSteps steps, int ticks, float yaw, float pitch) {
        hold(steps, ticks, true, yaw, pitch);
    }

    private void look(TckSteps steps, int ticks, float yaw) {
        hold(steps, ticks, false, yaw, 0);
        steps.ticks(5);
    }

    private void hold(TckSteps steps, int ticks, boolean forward, float yaw, float pitch) {
        int[] left = {ticks};
        steps.until("操縦", () -> {
            client.steer(forward && left[0] > 0, false, yaw, pitch);
            return left[0]-- <= 0;
        });
    }

    private static String words(Position pos) {
        return pos.x() + " " + pos.y() + " " + pos.z();
    }

    // ---- サーバー

    static void answer(TckHost host, Map<String, Object> seen, String question, MessageContext ctx) {
        TckWorld world = host.world();
        String name = ctx.player().name();
        TckPlayer player = world.player(name);
        int ground = world.ground();
        String[] words = question.split(" ");
        switch (words[0]) {
            case "start":
                world.command("gamemode survival " + name);
                world.command("tp " + name + " " + X + ".5 " + ground + " " + (Z - 3) + ".5 0 0");
                break;
            case "spawn":
                new TckWand(host).ask("wyrmSpawn", BlockPosition.of(X, ground, Z), "1");
                ask(player, "wyrmStay", BlockPosition.of(X, ground, Z));
                from = Position.of(X + 0.5, ground, Z + 0.5);
                break;
            case "lift":
                world.command("tp " + name + " " + X + ".5 " + (ground + 6) + " " + (Z - 3) + ".5 0 0");
                break;
            case "mountInAir":
                seen.put("server.ride.falling", ask(player, "wyrmMount", at(from)));
                ask(player, "teleport", BlockPosition.of(X, ground, Z - 3));
                break;
            case "near":
                from = find(player, at(Position.of(from.x(), ground, from.z())));
                world.command("tp " + name + " " + from.x() + " " + ground + " " + (from.z() - 2) + " 0 0");
                break;
            case "mount":
                check(seen, "mount", ask(player, "wyrmMount", at(from)).equals("true"), "false");
                ask(player, "wyrmTop", at(from));
                break;
            case "second":
                TckPlayer other = world.join("TckOther");
                other.stand(BlockPosition.of(X, ground - 1, Z - 2));
                seen.put("server.ride.second", ask(other, "wyrmMount", at(from)) + ", rider " + rider(player, name));
                break;
            case "climbed":
                Position now = find(player, at(player.position()));
                double up = now.y() - from.y();
                double ahead = now.z() - from.z();
                check(seen, "climb", up > 9 && up < 15 && ahead > 16 && ahead < 27 && Math.abs(now.x() - from.x()) < 0.5, up + " " + ahead);
                check(seen, "together", distance(now, Position.of(Double.parseDouble(words[1]), Double.parseDouble(words[2]), Double.parseDouble(words[3]))) < 0.5,
                        now.x() + " " + now.y() + " " + now.z() + " " + question);
                from = now;
                break;
            case "still":
                double moved = distance(find(player, at(player.position())), from);
                check(seen, words[1], moved < 0.01, "moved " + moved);
                break;
            case "wall":
                from = find(player, at(player.position()));
                stone(world, (int) Math.floor(from.x()) - 8, -3, 6);
                face = Math.floor(from.x()) - 7;
                break;
            case "beam":
                // 体は下を通れて、乗っている人の頭だけが当たる高さ
                from = find(player, at(player.position()));
                int over = (int) Math.floor(from.x()) + 7;
                stone(world, over, 2, 2);
                face = over;
                break;
            case "stopped":
                stopped(seen, world, player, words[1]);
                break;
            case "high":
                double height = find(player, at(player.position())).y() - ground;
                check(seen, "high", height > 21, String.valueOf(height));
                break;
            case "landed":
                Position wyrm = find(player, at(player.position()));
                seen.put("server.ride.landed", (player.position().y() == ground ? "ground" : player.position().toString()) + ", wyrm "
                        + (wyrm.y() == ground ? "ground" : wyrm.toString()) + ", " + health(player) + ", rider " + rider(player, name));
                from = wyrm;
                break;
            case "border":
                from = find(player, at(player.position()));
                world.command("worldborder center " + (int) from.x() + ".0 " + (int) from.z() + ".0");
                world.command("worldborder set 40");
                face = (int) from.x() - 20;
                break;
            case "nether":
                world.command("worldborder set 59999968");
                from = find(player, at(player.position()));
                world.toNether(name);
                break;
            case "fromNether":
                world.toOverworld(name, Position.of(from.x(), ground, from.z()));
                break;
            case "leaving":
                from = find(player, at(player.position()));
                seen.put("server.ride.nether", "wyrms " + count(player) + " " + wyrmHealth(player, from) + ", " + health(player));
                TckNetwork.rejoins = true;
                break;
            case "returned":
                Position back = find(player, at(player.position()));
                check(seen, "returned", distance(back, from) < 0.5 && count(player).equals("1") && rider(player, name).equals("the player"),
                        back + " from " + from + ", wyrms " + count(player) + ", rider " + rider(player, name));
                break;
            case "killRider":
                from = find(player, at(player.position()));
                world.command("kill " + name);
                break;
            case "back":
                world.command("tp " + name + " " + from.x() + " " + ground + " " + (from.z() - 2) + " 0 0");
                break;
            case "riderDied":
                // 乗る人のいない生き物は、もう地面に降りている
                from = Position.of(from.x(), ground, from.z());
                seen.put("server.ride.riderDied", "wyrms " + new TckWand(host).ask("wyrmCount", at(from), FAR) + ", rider " + new TckWand(host).ask("wyrmRider", at(from))
                        + ", " + wyrmHealth(player, from) + ", " + health(player));
                break;
            case "killWyrm":
                from = find(player, at(player.position()));
                ask(player, "wyrmKill", at(from));
                break;
            case "wyrmDied":
                seen.put("server.ride.wyrmDied", "wyrms " + ask(player, "wyrmCount", at(from), FAR) + ", player " + (health(player).startsWith("PLAYER 0") ? "dead" : "alive"));
                break;
            default:
                throw new IllegalArgumentException(question);
        }
    }

    /** 体の幅は 1、人の幅は 0.6。 */
    private static void stopped(Map<String, Object> seen, TckWorld world, TckPlayer player, String name) {
        Position wyrm = find(player, at(player.position()));
        boolean west = face < from.x();
        double body = west ? wyrm.x() - 0.5 - face : face - wyrm.x() - 0.5;
        double person = west ? player.position().x() - 0.3 - face : face - player.position().x() - 0.3;
        // 梁の下には、体は入ってよい
        boolean kept = person > -0.001 && person < 2 && (name.equals("beam") || body > -0.001);
        check(seen, name, kept && health(player).equals("PLAYER 20.0/20.0"), "body " + body + ", player " + person + ", " + health(player));
        double top = Double.parseDouble(ask(player, "wyrmTop", at(wyrm)));
        check(seen, name + ".speed", top > 0.55 && top < 0.601, String.valueOf(top));
        if (!name.equals("border")) {
            int x = west ? (int) face - 1 : (int) face;
            world.command("fill " + x + " " + ((int) Math.floor(from.y()) - 3) + " " + ((int) Math.floor(from.z()) - 6) + " " + x + " " + ((int) Math.floor(from.y()) + 6) + " "
                    + ((int) Math.floor(from.z()) + 6) + " minecraft:air");
        }
        from = wyrm;
    }

    /** いまの生き物の前に、石の壁か梁を作る。 */
    private static void stone(TckWorld world, int x, int low, int high) {
        int y = (int) Math.floor(from.y());
        int z = (int) Math.floor(from.z());
        world.command("fill " + x + " " + (y + low) + " " + (z - 6) + " " + x + " " + (y + high) + " " + (z + 6) + " minecraft:stone");
    }

    private static void check(Map<String, Object> seen, String name, boolean fine, String otherwise) {
        seen.put("server.ride." + name, fine ? "ok" : otherwise);
    }

    private static String ask(TckPlayer player, String command, BlockPosition pos, String... args) {
        return TckWand.ask(player, command, pos, args);
    }

    private static String rider(TckPlayer player, String name) {
        String found = ask(player, "wyrmRider", at(player.position()));
        return found.equals(name) ? "the player" : found;
    }

    private static String count(TckPlayer player) {
        return ask(player, "wyrmCount", at(player.position()), FAR);
    }

    private static String health(TckPlayer player) {
        return ask(player, "living", at(player.position()), "1").replaceAll(".*(PLAYER [^ ,]+).*", "$1");
    }

    /** 降りる途中で読み直されても、落ちて傷つかない。 */
    private static String wyrmHealth(TckPlayer player, Position pos) {
        return ask(player, "living", at(pos), "12").replaceAll(".*?(OTHER [^ ,]+).*", "$1");
    }

    private static Position find(TckPlayer player, BlockPosition near) {
        String[] at = ask(player, "wyrmAt", near).split(" ");
        return Position.of(Double.parseDouble(at[0]), Double.parseDouble(at[1]), Double.parseDouble(at[2]));
    }

    private static double distance(Position a, Position b) {
        return Math.sqrt((a.x() - b.x()) * (a.x() - b.x()) + (a.y() - b.y()) * (a.y() - b.y()) + (a.z() - b.z()) * (a.z() - b.z()));
    }

    private static BlockPosition at(Position pos) {
        return BlockPosition.of((int) Math.floor(pos.x()), (int) Math.floor(pos.y()), (int) Math.floor(pos.z()));
    }
}
