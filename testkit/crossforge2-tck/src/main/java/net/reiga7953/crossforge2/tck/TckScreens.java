package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static net.reiga7953.crossforge2.tck.TckBlockEntities.at;
import static net.reiga7953.crossforge2.tck.TckBlockEntities.copy;
import static net.reiga7953.crossforge2.tck.TckBlockEntities.describe;
import static net.reiga7953.crossforge2.tck.TckBlockEntities.probe;
import static net.reiga7953.crossforge2.tck.TckBlockEntities.stack;

/** ブロックの画面の手順。クライアントから届いたのと同じ通信を、サーバーのメニューに処理させる。 */
final class TckScreens {
    private static final BlockPosition POS = BlockPosition.of(56, 110, 24);
    /** 外すチャンク。 */
    private static final BlockPosition FAR = BlockPosition.of(648, 110, 40);
    /** 画面の外。 */
    private static final int OUTSIDE = -999;

    private final TckWorld world;
    private final TckWand wand;
    private final Map<String, Object> seen;
    /** 操作する人と、同じ画面を開くもう 1 人。 */
    private TckPlayer user;
    private TckPlayer other;

    TckScreens(TckHost host, Map<String, Object> seen) {
        this.world = host.world();
        this.wand = new TckWand(host);
        this.seen = seen;
    }

    void firstRun(TckSteps steps) {
        steps.then(() -> world.force(POS, true));
        steps.until("チャンクの読み込み", () -> world.isLoaded(POS));
        steps.then(() -> {
            user = world.join("TckUser");
            other = world.join("TckOther");
            world.takeDrops(POS);
        });
        steps.then(this::shiftClicks);
        steps.then(this::machine);
        steps.then(this::drags);
        steps.then(this::swaps);
        steps.then(this::bundles);
        steps.then(this::together);
        steps.then(this::leaving);
        steps.then(this::outOfRange);
        steps.then(this::spectators);
        steps.then(this::editing);
        steps.then(this::replacing);
        steps.then(this::values);
        steps.then(() -> randomClicks("crate"));
        steps.then(() -> randomClicks("machine"));
        steps.then(() -> world.force(FAR, true));
        steps.until("チャンクの読み込み", () -> world.isLoaded(FAR));
        steps.then(() -> {
            open(FAR, "crate", user);
            carryStones();
            world.force(FAR, false);
        });
        steps.until("チャンクが外れる", () -> !world.isLoaded(FAR));
        steps.then(() -> {
            user.click(1, 0, "PICKUP");
            seen.put("screen.unloaded", describe(user.carried()) + tick(user));
            clear(user);
            world.force(FAR, true);
        });
        steps.until("チャンクの読み直し", () -> world.isLoaded(FAR));
        steps.then(() -> {
            seen.put("screen.reloaded", TckBlockEntities.contents(world, FAR));
            world.force(FAR, false);
        });
    }

    // ---- 1 人の操作

    /** 54 枠と 108 枠で、両方の向きのシフトクリック。 */
    private void shiftClicks() {
        for (String block : Arrays.asList("crate", "vault")) {
            open(POS, block, user);
            int size = user.openSlots() - 36;
            user.setInventory(0, stack("minecraft:stone", 64));
            user.setInventory(9, probe(1, 10));
            user.setInventory(35, probe(2, 3));
            for (int index : new int[] {0, 9, 35}) {
                shift(user, player(size, index));
            }
            seen.put("screen." + block + ".in", size + " | " + state(user));
            // 半端な枠に重ねてから、空いた枠に入る
            shift(user, 0);
            user.setInventory(1, stack("minecraft:stone", 30));
            port(POS).insert(size - 1, stack("minecraft:stone", 50), true);
            shift(user, player(size, 1));
            seen.put("screen." + block + ".merged", state(user));
            for (int slot = 0; slot < size; slot++) {
                port(POS).insert(slot, stack("minecraft:stone", 64), true);
            }
            port(POS).extract(5, 4, true);
            shift(user, player(size, 8));
            String full = inventory(user);
            for (int index = 0; index < 36; index++) {
                user.setInventory(index, stack("minecraft:ender_pearl", index == 20 ? 1 : 16));
            }
            shift(user, 7);
            seen.put("screen." + block + ".full", full + " | " + port(POS).get(5).count() + " " + port(POS).get(7).count());
            clear(user);
        }
    }

    /** 枠の決まり。0 番は丸石だけ、1 番は 16 個まで、2 番は取り出すだけ。 */
    private void machine() {
        open(POS, "machine", user);
        port(POS).insert(1, stack("minecraft:stone", 5), true);
        wand.ask("move", POS, "1", "2");
        user.setInventory(0, stack("minecraft:stone", 64));
        user.setInventory(1, stack("minecraft:cobblestone", 20));
        shift(user, player(3, 0));
        shift(user, player(3, 1));
        seen.put("screen.machine.shift", state(user));

        // カーソルから置く。2 番に同じものを当てると、受け取る側になる
        user.click(player(3, 0), 0, "PICKUP");
        user.click(0, 0, "PICKUP");
        user.click(1, 0, "PICKUP");
        seen.put("screen.machine.place", state(user));
        user.click(2, 0, "PICKUP");
        user.click(2, 1, "PICKUP");
        seen.put("screen.machine.take", state(user));
        user.click(OUTSIDE, 0, "PICKUP");
        seen.put("screen.machine.throw", state(user) + " | " + TckBlockEntities.drops(world, POS));
        clear(user);
    }

    private void drags() {
        open(POS, "crate", user);
        user.setInventory(0, stack("minecraft:stone", 11));
        user.click(player(54, 0), 0, "PICKUP");
        drag(user, 0, 0, 1, 53);
        seen.put("screen.drag.even", state(user));
        drag(user, 1, 0, 4);
        seen.put("screen.drag.one", state(user));
        clear(user);

        // 決まりのある枠と、持ち物の枠にまたがる
        open(POS, "machine", user);
        user.setInventory(0, stack("minecraft:stone", 64));
        user.click(player(3, 0), 0, "PICKUP");
        drag(user, 0, 0, 1, 2, player(3, 5));
        seen.put("screen.drag.machine", state(user));
        clear(user);
    }

    /** 数字キーと、オフハンドのキー。 */
    private void swaps() {
        open(POS, "machine", user);
        port(POS).insert(1, stack("minecraft:stone", 5), true);
        wand.ask("move", POS, "1", "2");
        user.setInventory(0, stack("minecraft:stone", 40));
        user.setInventory(1, stack("minecraft:cobblestone", 7));
        user.click(0, 0, "SWAP");
        user.click(2, 0, "SWAP");
        user.click(1, 0, "SWAP");
        user.click(0, 1, "SWAP");
        seen.put("screen.swap.in", state(user));
        user.click(1, 1, "SWAP");
        seen.put("screen.swap.out", state(user));
        user.click(2, 40, "SWAP");
        user.click(0, 40, "SWAP");
        seen.put("screen.swap.offhand", ifExists(user.hasOffhandKey(), "0:minecraft:cobblestone x7 | carried nothing"
                + " | inv0:minecraft:stone x24 inv1:minecraft:stone x16 inv40:minecraft:stone x5", state(user)));
        clear(user);
    }

    /** 版によっては無いものの結果。無い版とも期待値を共有できるように、違ったときだけ中身を書き出す。 */
    static String ifExists(boolean exists, String expected, String actual) {
        return !exists || actual.equals(expected) ? "as expected" : actual;
    }

    /**
     * バンドルは、枠の中のスタックをその場で書き換える。入れるボタンは版で違うので、両方を試す。1.16.5 以前には無い。
     *
     * <p>Forge の 26.1 から 26.4 では、枠の中のバンドルに 1 個のスタックしか入らず、空の手では取り出せない
     * （Forge の {@code BundleItem} の変更の誤り）。そこで、1 個だけ入れ、持ったバンドルから空の枠に出す。
     */
    private void bundles() {
        boolean exists = CrossForgeRuntime.get().backend().stacks().create(Id.parse("minecraft:bundle"), 1).isPresent();
        for (int button = 0; button < 2; button++) {
            seen.put("screen.bundle." + button, ifExists(exists, "0:minecraft:bundle x1 | carried nothing | "
                    + " | 0:minecraft:bundle x1 1:minecraft:stone x1 | carried nothing | ", exists ? bundle(button) : ""));
        }
    }

    private String bundle(int button) {
        open(POS, "crate", user);
        port(POS).insert(0, stack("minecraft:bundle", 1), true);
        user.setInventory(0, stack("minecraft:stone", 1));
        user.click(player(54, 0), 0, "PICKUP");
        user.click(0, button, "PICKUP");
        if (!user.carried().isEmpty()) {
            // 入れ替わったので、持ったバンドルで吸い取る
            user.click(0, 1 - button, "PICKUP");
            user.click(0, 0, "PICKUP");
        }
        String in = state(user);
        user.click(0, 0, "PICKUP");
        user.click(1, 1, "PICKUP");
        user.click(0, 0, "PICKUP");
        String out = state(user);
        clear(user);
        return in + " | " + out;
    }

    // ---- 2 人の操作と、開いている間の変化

    private void together() {
        open(POS, "crate", user, other);
        user.setInventory(0, stack("minecraft:stone", 20));
        shift(user, player(54, 0));
        seen.put("screen.together.seen", describe(other.slot(0)));
        other.click(0, 1, "PICKUP");
        seen.put("screen.together.half", describe(user.slot(0)) + " | " + describe(other.carried()));
        shift(user, 0);
        // もう無くなったものは取れない
        shift(other, 0);
        other.click(1, 0, "PICKUP");
        seen.put("screen.together.end", state(user) + " | " + state(other));
        // ホッパーなどが入れたものも見える
        port(POS).insert(3, probe(1, 4), true);
        seen.put("screen.together.port", describe(user.slot(3)) + " " + describe(other.slot(3)));

        clear(user);
        clear(other);

        open(POS, "crate", user, other);
        port(POS).insert(3, probe(1, 4), true);
        carryStones();
        world.command("setblock " + TckWand.words(POS) + " minecraft:air destroy");
        shift(user, 0);
        user.click(3, 0, "PICKUP");
        seen.put("screen.broken", state(user) + tick(user) + tick(other) + " | " + TckBlockEntities.drops(world, POS));
        clear(user);
        clear(other);
    }

    private void leaving() {
        open(POS, "crate", user);
        carryStones();
        String near = tick(user);
        user.stand(at(POS, 9, 0, 0));
        user.click(1, 0, "PICKUP");
        seen.put("screen.left", near + " " + state(user) + tick(user) + " | " + TckBlockEntities.contents(world, POS));
        clear(user);

        open(POS, "crate", user);
        carryStones();
        user.close();
        seen.put("screen.closed", state(user) + " | " + TckBlockEntities.contents(world, POS));
        clear(user);
    }

    /** 改造したクライアントのように、画面に無い枠をクリックする。 */
    private void outOfRange() {
        open(POS, "crate", user);
        port(POS).insert(0, stack("minecraft:stone", 5), true);
        user.click(1000, 0, "PICKUP");
        user.click(-2, 0, "PICKUP");
        seen.put("screen.outOfRange", state(user));
        clear(user);
    }

    private void spectators() {
        open(POS, "crate", user);
        port(POS).insert(0, stack("minecraft:stone", 5), true);
        user.spectate(true);
        shift(user, 0);
        String clicked = state(user) + tick(user);
        user.rightClick(POS);
        seen.put("screen.spectator", clicked + " | " + user.openSlots() + " " + TckBlockEntities.contents(world, POS));
        user.spectate(false);
        clear(user);
    }

    /** 右クリックした場所と、ワールドの境界の外を、書き換えてよいか。 */
    private void editing() {
        List<String> results = new ArrayList<>();
        for (boolean adventuring : new boolean[] {false, true}) {
            user.adventure(adventuring);
            open(POS, "crate", user);
            results.add((adventuring ? "adventure " : "survival ") + wand.ask("edit", POS));
        }
        user.adventure(false);
        seen.put("player.may-edit", results);
        clear(user);
    }

    /** 値は、初めに 1 回と、変わったときにだけ送る。 */
    private void values() {
        open(POS, "machine", user);
        user.tick();
        List<Integer> sent = new ArrayList<>();
        sent.add(user.tick());
        for (String[] change : new String[][] {{"energy", "5"}, {"energy", "5"}, {"percent", "70"}, {"closed", "true"}}) {
            wand.ask("put", POS, change);
            sent.add(user.tick());
        }
        // 開き直すと、変わっていなくても 1 回送る
        user.close();
        user.tick();
        user.rightClick(POS);
        sent.add(user.tick());
        world.command("setblock " + TckWand.words(POS) + " minecraft:air");
        sent.add(user.tick());
        seen.put("screen.values", sent);
        clear(user);
        open(POS, "crate", user);
        seen.put("screen.values.none", user.tick());
        clear(user);
    }

    /** 2 人が同じ画面で、でたらめに操作する。落としたものはホッパーと同じ口から戻す。どの操作のあとも、合計は変わらない。 */
    private void randomClicks(String block) {
        List<CrossItemStack> kinds = List.of(stack("minecraft:cobblestone", 1), stack("minecraft:stone", 1), stack("minecraft:ender_pearl", 1),
                probe(1, 1), probe(2, 1));
        int[] amounts = {300, 700, 60, 200, 200};
        int[] pool = amounts.clone();
        List<TckPlayer> players = List.of(user, other);
        open(POS, block, user, other);
        TckPort port = port(POS);
        int size = port.size();
        List<String> problems = new ArrayList<>();
        int[] used = new int[2];
        Random random = new Random(7);
        for (int i = 0; i < 6000; i++) {
            TckPlayer who = players.get(random.nextInt(2));
            int slot = random.nextInt(random.nextInt(3) == 0 ? size : size + 36);
            CrossItemStack output = block.equals("machine") ? copy(port.get(2), port.get(2).count()) : null;
            boolean moved = false;
            String action;
            switch (random.nextInt(11)) {
                case 0: case 1: action = "PICKUP " + slot; who.click(random.nextInt(4) == 0 ? OUTSIDE : slot, random.nextInt(2), "PICKUP"); break;
                case 2: action = "QUICK_MOVE " + slot; who.click(slot, random.nextInt(2), "QUICK_MOVE"); break;
                case 3: action = "SWAP " + slot; who.click(slot, random.nextInt(4) == 0 ? 40 : random.nextInt(9), "SWAP"); break;
                case 4: action = "THROW " + slot; who.click(slot, random.nextInt(2), "THROW"); break;
                case 5: action = "PICKUP_ALL " + slot; who.click(slot, 0, "PICKUP_ALL"); break;
                case 6: action = "CLONE " + slot; who.click(slot, 2, "CLONE"); break;
                case 7:
                    action = "drag";
                    drag(who, random.nextInt(3), random.nextInt(size), random.nextInt(size), random.nextInt(size + 36), random.nextInt(size + 36));
                    break;
                case 8:
                    // 順序の合わないドラッグ。ほかの操作に範囲の外の番号を送ると、古い版ではバニラの入れ物でもサーバーが落ちるので、送らない
                    action = "bad";
                    who.click(random.nextInt(size + 40), random.nextInt(256) - 128, "QUICK_CRAFT");
                    break;
                case 9:
                    action = "reopen";
                    if (random.nextInt(10) == 0) {
                        who.close();
                        who.rightClick(POS);
                    }
                    break;
                default:
                    action = "port";
                    int kind = random.nextInt(kinds.size());
                    if (pool[kind] > 0) {
                        pool[kind] -= port.insert(random.nextInt(size), copy(kinds.get(kind), Math.min(pool[kind], 64)), true);
                    }
                    if (block.equals("machine") && port.get(2).isEmpty() && !port.get(1).isEmpty()) {
                        wand.ask("move", POS, "1", "2");
                        moved = true;
                    }
            }
            for (CrossItemStack drop : world.takeDrops(POS)) {
                pool[TckBlockEntities.kindOf(kinds, drop)] += drop.count();
            }
            int[] total = pool.clone();
            for (int s = 0; s < size; s++) {
                add(total, kinds, port.get(s));
                String actual = describe(port.get(s));
                if (!describe(user.slot(s)).equals(actual) || !describe(other.slot(s)).equals(actual)) {
                    problems.add(i + " " + action + ": 枠 " + s + " の見え方が違います");
                }
            }
            for (int p = 0; p < 2; p++) {
                add(total, kinds, players.get(p).carried());
                used[p] += players.get(p).carried().isEmpty() ? 0 : 1;
                for (int index = 0; index < 41; index++) {
                    add(total, kinds, players.get(p).inventory(index));
                }
            }
            if (!Arrays.equals(total, amounts)) {
                problems.add(i + " " + action + ": 合計 " + Arrays.toString(total));
            }
            if (output != null) {
                CrossItemStack now = port.get(2);
                boolean onlyTaken = now.isEmpty() || now.count() <= output.count() && describe(copy(output, now.count())).equals(describe(now));
                if (!moved && !onlyTaken || port.get(1).count() > 16
                        || !port.get(0).isEmpty() && !describe(port.get(0)).startsWith("minecraft:cobblestone")) {
                    problems.add(i + " " + action + ": 枠の決まり " + TckBlockEntities.contents(world, POS));
                }
            }
        }
        seen.put("screen.random." + block, problems.subList(0, Math.min(5, problems.size())));
        // 何も動かしていないのに合格しないように
        seen.put("screen.random." + block + ".used", used[0] > 1000 && used[1] > 1000);
        clear(user);
        clear(other);
    }

    private static void add(int[] total, List<CrossItemStack> kinds, CrossItemStack stack) {
        if (!stack.isEmpty()) {
            total[TckBlockEntities.kindOf(kinds, stack)] += stack.count();
        }
    }

    // ---- 道具

    /** 新しく置いて、そばに立って開く。 */
    private void open(BlockPosition pos, String block, TckPlayer... players) {
        world.command("setblock " + TckWand.words(pos) + " minecraft:air");
        world.command("setblock " + TckWand.words(pos) + " " + TckWand.MOD + ":" + block);
        for (TckPlayer player : players) {
            player.stand(pos);
            player.rightClick(pos);
            if (player.openSlots() == 0) {
                throw new IllegalStateException(block + " の画面が開きません");
            }
        }
    }

    /** 20 個の石のうち、10 個を持ち上げる。 */
    private void carryStones() {
        user.setInventory(0, stack("minecraft:stone", 20));
        shift(user, player(54, 0));
        user.click(0, 1, "PICKUP");
    }

    static void clear(TckPlayer player) {
        player.close();
        for (int index = 0; index < 41; index++) {
            player.setInventory(index, stack("minecraft:stone", 0));
        }
    }

    /** 中身を保ったまま、別のブロックに替える。画面を開いている間と、枠の少ないブロックには替えない。 */
    private void replacing() {
        List<String> results = new ArrayList<>();
        open(POS, "machine", user, other);
        world.command("setblock " + TckWand.words(POS) + " tckmachines:machine[facing=west]");
        for (TckPlayer player : List.of(user, other)) {
            player.close();
            player.rightClick(POS);
        }
        wand.ask("put", POS, "percent", "42");
        user.setInventory(0, probe(1, 10));
        shift(user, player(3, 0));
        results.add("opened " + replace("chest"));
        other.close();
        results.add("opened by one " + replace("chest"));
        user.stand(at(POS, 9, 0, 0));
        user.tick();
        results.add("left " + replace("chest"));
        results.add("fewer " + replace("machine"));
        results.add("same " + replace("chest"));
        world.breakBlock(POS);
        results.add("broken " + TckBlockEntities.drops(world, POS));
        seen.put("screen.replace", results);
        clear(user);
        clear(other);
    }

    private String replace(String block) {
        return wand.ask("replace", POS, block) + " " + world.stateAt(POS) + " " + wand.ask("get", POS, "percent") + " "
                + TckBlockEntities.contents(world, POS) + " | " + TckBlockEntities.drops(world, POS);
    }

    private static void shift(TckPlayer player, int slot) {
        player.click(slot, 0, "QUICK_MOVE");
    }

    /** @param type 0 は等分、1 は 1 個ずつ */
    private static void drag(TckPlayer player, int type, int... slots) {
        player.click(OUTSIDE, type << 2, "QUICK_CRAFT");
        for (int slot : slots) {
            player.click(slot, type << 2 | 1, "QUICK_CRAFT");
        }
        player.click(OUTSIDE, type << 2 | 2, "QUICK_CRAFT");
    }

    /** 持ち物の枠の、画面での番号。上の 3 段が先で、手持ちが後に並ぶ。 */
    private static int player(int size, int index) {
        return index < 9 ? size + 27 + index : size + index - 9;
    }

    private TckPort port(BlockPosition pos) {
        return world.port(pos, Direction.UP).get();
    }

    private String tick(TckPlayer player) {
        player.tick();
        return " -> " + (player.openSlots() == 0 ? "closed " + inventory(player) : "open");
    }

    /** 画面の枠、カーソル、持ち物。 */
    static String state(TckPlayer player) {
        List<String> filled = new ArrayList<>();
        for (int slot = 0; slot < player.openSlots() - 36; slot++) {
            if (!player.slot(slot).isEmpty()) {
                filled.add(slot + ":" + describe(player.slot(slot)));
            }
        }
        return String.join(" ", filled) + " | carried " + (player.carried().isEmpty() ? "nothing" : describe(player.carried())) + " | " + inventory(player);
    }

    static String inventory(TckPlayer player) {
        List<String> filled = new ArrayList<>();
        for (int index = 0; index < 41; index++) {
            if (!player.inventory(index).isEmpty()) {
                filled.add("inv" + index + ":" + describe(player.inventory(index)));
            }
        }
        return String.join(" ", filled);
    }
}
