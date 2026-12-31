package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Direction;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * エネルギーを蓄えるブロックの手順。machine は 10,000 まで、chest は int に入らない 5,000,000,000 まで蓄える。
 * 場所は {@link TckBlockEntities} の試験場の中で、そちらの手順のあとに行う。
 */
final class TckEnergy {
    private static final BlockPosition MACHINE = BlockPosition.of(17, 100, 27);
    private static final BlockPosition CHEST = BlockPosition.of(19, 101, 27);
    private static final BlockPosition RANDOM = BlockPosition.of(21, 100, 27);
    private static final BlockPosition KEPT = BlockPosition.of(23, 100, 27);

    private final TckHost host;
    private final TckWorld world;
    private final TckWand wand;
    private final Map<String, Object> seen;

    TckEnergy(TckHost host, Map<String, Object> seen) {
        this.host = host;
        this.world = host.world();
        this.wand = new TckWand(host);
        this.seen = seen;
    }

    void firstRun(TckSteps steps) {
        steps.then(this::faces);
        steps.then(this::large);
        steps.then(this::randomMoves);
        steps.then(this::neighbors);
        steps.then(() -> {
            place(KEPT, "chest");
            wand.ask("charge", KEPT, "4999999999");
        });
    }

    void afterRestart(TckSteps steps) {
        steps.then(() -> seen.put("energy.kept", wand.ask("power", KEPT)));
    }

    /** machine は、正面が閉じ、下から取り出し、ほかから入れる。1 回に入るのは 200、出るのは 50 まで。 */
    private void faces() {
        place(MACHINE, "machine");
        wand.ask("charge", MACHINE, "1000");
        seen.put("energy.north", describeFaces());
        wand.ask("set", MACHINE, "facing", "east");
        seen.put("energy.east", describeFaces());

        TckEnergyPort up = energy(MACHINE, Direction.UP);
        seen.put("energy.limits", up.insert(1000, true) + " " + energy(MACHINE, Direction.DOWN).extract(1000, true) + " " + wand.ask("power", MACHINE));
        wand.ask("charge", MACHINE, "8800");
        seen.put("energy.nearlyFull", up.insert(1000, true) + " " + up.insert(1000, true) + " " + up.amount() + "/" + up.capacity());
        // 1 回の上限は、MOD 自身の操作には掛からない
        seen.put("energy.consume", wand.ask("drain", MACHINE, "10001") + " " + wand.ask("drain", MACHINE, "9990") + " " + wand.ask("power", MACHINE));

        boolean[] invalidated = {false};
        world.onEnergyPortInvalidated(MACHINE, Direction.UP, () -> invalidated[0] = true);
        wand.ask("put", MACHINE, "closed", "true");
        seen.put("energy.closed", describeFaces());
        seen.put("energy.closed.kept", "invalidated=" + invalidated[0] + " insert " + up.insert(100, true));
        wand.ask("put", MACHINE, "closed", "false");
        seen.put("energy.opened", describeFaces());
    }

    /** 面ごとの、量、容量、入る量、出る量。試すだけで、中身は変えない。 */
    private List<String> describeFaces() {
        List<String> faces = new ArrayList<>();
        for (int i = 0; i <= Direction.values().length; i++) {
            Direction side = i == 0 ? null : Direction.values()[i - 1];
            faces.add((side == null ? "unspecified" : side) + " " + world.energyPort(MACHINE, side).map(port ->
                    port.amount() + "/" + port.capacity() + " insert " + port.insert(1000, false) + " extract " + port.extract(1000, false)).orElse("none"));
        }
        return faces;
    }

    /** int に入らない量。口からは上限の値に見え、中身は失われない。 */
    private void large() {
        place(CHEST, "chest");
        TckEnergyPort port = energy(CHEST, Direction.UP);
        List<String> steps = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            steps.add(port.insert(Integer.MAX_VALUE, true) + " " + port.amount() + "/" + port.capacity() + " " + wand.ask("power", CHEST));
        }
        steps.add(port.extract(Integer.MAX_VALUE, true) + " " + port.amount() + " " + wand.ask("power", CHEST));
        seen.put("energy.large", steps);
        // エネルギーと液体
        seen.put("energy.capacity", wand.ask("capacity", MACHINE) + " | " + wand.ask("capacity", CHEST));
    }

    /** 2 つの面から、確定と取り消しを混ぜて出し入れする。どの操作のあとも、手元と中身の合計は変わらない。 */
    private void randomMoves() {
        place(RANDOM, "chest");
        TckEnergyPort[] ports = {energy(RANDOM, Direction.UP), energy(RANDOM, Direction.NORTH)};
        Random random = new Random(7);
        long total = 6_000_000_000L;
        long pool = total;
        int problems = 0;
        for (int i = 0; i < 2000; i++) {
            TckEnergyPort port = ports[random.nextInt(ports.length)];
            int amount = random.nextInt(Integer.MAX_VALUE);
            boolean commit = random.nextBoolean();
            boolean inserting = random.nextBoolean();
            int moved = inserting ? port.insert((int) Math.min(amount, pool), commit) : port.extract(amount, commit);
            if (commit) {
                pool += inserting ? -moved : moved;
            }
            problems += moved >= 0 && moved <= amount && pool + Long.parseLong(wand.ask("power", RANDOM)) == total ? 0 : 1;
        }
        seen.put("energy.random.problems", problems);
        seen.put("energy.random.left", wand.ask("power", RANDOM));
    }

    /** MOD が自分で、隣のブロックとの間で移す。隣の口は、ほかの MOD のブロックと同じ問い合わせ方で見つかる。 */
    private void neighbors() {
        BlockPosition below = BlockPosition.of(CHEST.x(), CHEST.y() - 1, CHEST.z());
        BlockPosition above = BlockPosition.of(CHEST.x(), CHEST.y() + 1, CHEST.z());
        seen.put("energy.neighbor.none", wand.ask("send", CHEST, "DOWN", "10"));
        place(below, "machine");
        place(above, "chest");
        String before = wand.ask("power", CHEST);
        // 1 回の操作で、相手の上限の 200 まで
        seen.put("energy.neighbor.send", before + " " + wand.ask("send", CHEST, "DOWN", "1000") + " " + wand.ask("power", CHEST) + " " + wand.ask("power", below));
        // 1 回に送れるのは、int の上限まで
        seen.put("energy.neighbor.large", wand.ask("send", CHEST, "UP", "5000000000") + " " + wand.ask("power", CHEST) + " " + wand.ask("power", above));
        seen.put("energy.neighbor.receive", wand.ask("receive", CHEST, "UP", "47") + " " + wand.ask("receive", CHEST, "DOWN", "47")
                + " " + wand.ask("power", CHEST) + " " + wand.ask("power", above) + " " + wand.ask("power", below));

        // ほかの MOD の取り引きの途中では、何も動かさない
        String[] sent = {"0"};
        world.inTransaction(() -> sent[0] = wand.ask("send", CHEST, "UP", "10"));
        seen.put("energy.neighbor.inTransaction", sent[0] + " " + wand.ask("power", CHEST) + " " + wand.ask("power", above));
    }

    private TckEnergyPort energy(BlockPosition pos, Direction side) {
        return world.energyPort(pos, side).get();
    }

    private void place(BlockPosition pos, String block) {
        world.command("setblock " + TckWand.words(pos) + " " + TckWand.MOD + ":" + block);
    }
}
