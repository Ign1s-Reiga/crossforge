package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.gear.Gear;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Direction;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/** 性能がデータで決まる道具と武器の手順。gear.json に書き出す。{@link TckMobs} のあとに、離れた場所で行う。使えないターゲットでは何もしない。 */
final class TckGear {
    /** 使えないターゲットでは null。 */
    static Gear gear;

    private static final BlockPosition AREA = BlockPosition.of(416, 100, 96);
    private static final BlockPosition STAND = at(8, 0, 8);
    private static final BlockPosition BREAK = at(3, 1, 3);
    private static final BlockPosition COW = at(10, 1, 8);
    private static final BlockPosition TABLE = at(12, 1, 3);
    static final String PICKAXE = TckWand.MOD + ":gear_pickaxe";
    private static final String SWORD = TckWand.MOD + ":gear_sword";
    /** 比べるための、バニラの道具。 */
    private static final String VANILLA = "minecraft:iron_pickaxe";
    /** 掘る速さと等級を調べるブロック。TIERED は、鉄の道具が要る。 */
    private static final List<String> BLOCKS = Arrays.asList("minecraft:stone", "minecraft:iron_ore", "minecraft:obsidian", TckMod.TIERED.toString(),
            "minecraft:oak_log", "minecraft:dirt");
    /** 金床の画面で、持ち物の 0 番の枠。 */
    private static final int ANVIL_HOTBAR = 30;
    /** 振る力がたまるまでの tick。いちばん遅い、1 秒に 1 回のものに合わせる。 */
    private static final int CHARGE = 25;

    private final TckHost host;
    private final TckWorld world;
    private final Map<String, Object> seen;
    private TckPlayer player;

    TckGear(TckHost host, Map<String, Object> seen) {
        this.host = host;
        this.world = host.world();
        this.seen = seen;
    }

    // ---- 1 回目の起動

    void firstRun(TckSteps steps) {
        if (gear == null) {
            return;
        }
        load(steps);
        steps.then(() -> {
            player = world.join("TckGear");
            player.stand(STAND);
            for (int level = 0; level <= 6; level++) {
                seen.put("mine." + level, mine(PICKAXE, level, BLOCKS));
            }
            seen.put("mine.sword", mine(SWORD, 2, Arrays.asList("minecraft:cobweb", "minecraft:stone")));
            seen.put("mine.axe", mine(TckWand.MOD + ":gear_axe", 2, Arrays.asList("minecraft:oak_log", TckWand.MOD + ":crate_heavy", "minecraft:stone")));
            seen.put("mine.shovel", mine(TckWand.MOD + ":gear_shovel", 2, Arrays.asList("minecraft:dirt", TckWand.MOD + ":tile", "minecraft:stone")));
            // バニラには、どの版でもクワで速く掘れるブロックが無い
            seen.put("mine.hoe", mine(TckWand.MOD + ":gear_hoe", 2, Arrays.asList(TckWand.MOD + ":hook", "minecraft:stone")));
            attributes();
            useUp();
            repair();
            wearDirectly();
            breaking();
            unreadable();
            combine();
        });
        attack(steps);
        steps.then(this::keep);
        steps.then(() -> world.force(AREA, false));
    }

    /** @return ブロックごとの、1 tick に進む割合と、落ちるか。毎回、新しい道具を使う */
    private List<String> mine(String tool, int level, List<String> blocks) {
        List<String> results = new ArrayList<>();
        for (String block : blocks) {
            place(block);
            host.hold(tool(tool, level));
            results.add(block.replaceFirst(".*:", "") + " " + format(world.breakProgress(BREAK)) + (digSet().equals("[]") ? ", no drop" : ", drops"));
        }
        return results;
    }

    private void attributes() {
        for (String tool : Arrays.asList(PICKAXE, SWORD)) {
            List<String> results = new ArrayList<>();
            for (int level = 0; level <= 6; level++) {
                results.add(attributes(tool(tool, level)));
            }
            seen.put("attributes." + tool.replaceFirst(".*_", ""), results);
        }
        // 持ったまま変えても、古い分は残らない
        attributes(tool(PICKAXE, 3));
        player.inventory(0).set(TckWand.<Integer>key("gear_level"), 1);
        player.tickBody();
        seen.put("attributes.changed", format(player.attack()));
        player.setInventory(0, TckBlockEntities.stack("minecraft:stone", 0));
        player.tickBody();
        seen.put("attributes.emptyHand", format(player.attack()));
    }

    private String attributes(CrossItemStack tool) {
        player.setInventory(0, tool);
        player.tickBody();
        return format(player.attack());
    }

    /** 3 回使える道具で 4 回掘る。使い切っても残り、4 回目は素手と同じ。 */
    private void useUp() {
        host.hold(tool(PICKAXE, 0));
        List<String> results = new ArrayList<>();
        for (int time = 1; time <= 4; time++) {
            results.add(dig("minecraft:stone") + " | " + left(host.held()));
        }
        seen.put("useUp", results);
        seen.put("useUp.calls", calls(host.held()));
        seen.put("useUp.attributes", attributes(copy(host.held())));
        set("minecraft:stone");
        seen.put("useUp.speed", format(world.breakProgress(BREAK)));
    }

    private void repair() {
        CrossItemStack tool = host.held();
        seen.put("repair", gear.repair(tool, 2) + " " + left(tool) + ", " + gear.repair(tool, 100) + " " + left(tool) + ", " + gear.repair(tool, 100));
        host.hold(tool);
        seen.put("repair.dig", dig("minecraft:stone") + " | " + left(host.held()));
        CrossItemStack vanilla = TckBlockEntities.stack(VANILLA, 1);
        seen.put("repair.vanilla", gear.repair(vanilla, 5) + " " + gear.usesLeft(vanilla).isPresent());
    }

    private void wearDirectly() {
        List<String> results = new ArrayList<>();
        player.setInventory(0, tool(PICKAXE, 2));
        for (int amount : new int[] {7, 1000, 1}) {
            player.wear(amount);
            results.add(left(player.inventory(0)));
        }
        seen.put("wear", results);
    }

    /** 落とす物を変えるのは、この道具で掘ったブロックだけ。gravel は、何も落とさないように変えてある。 */
    private void breaking() {
        host.hold(tool(PICKAXE, 1));
        for (String block : Arrays.asList("stone", "sand", "iron_ore", "gravel")) {
            seen.put("drops." + block, dig("minecraft:" + block));
        }
        // 処理は、掘った場所の下も見て決める
        world.command("setblock " + TckWand.words(TckBlockEntities.at(BREAK, 0, -1, 0)) + " minecraft:gold_block");
        host.hold(tool(PICKAXE, 1));
        String onGold = dig("minecraft:dirt");
        world.command("setblock " + TckWand.words(TckBlockEntities.at(BREAK, 0, -1, 0)) + " minecraft:stone");
        seen.put("drops.dirt", onGold + " on gold, " + dig("minecraft:dirt") + " on stone");
        set("minecraft:chest");
        world.putItem(BREAK, 0, "minecraft:sand", 3);
        host.hold(tool(PICKAXE, 1));
        seen.put("drops.chest", digSet());
        host.holdNew(Id.parse(VANILLA));
        seen.put("drops.vanilla", dig("minecraft:stone"));

        // 固さ 0 では減らず、クリエイティブモードでは呼ばれもしない
        host.hold(tool(PICKAXE, 1));
        dig("minecraft:tnt");
        seen.put("mined.instant", state(host.held()));
        host.hold(tool(PICKAXE, 1));
        set("minecraft:stone");
        world.breakBlockInCreative(BREAK);
        seen.put("mined.creative", state(host.held()) + " " + block() + " [" + TckBlockEntities.drops(world, BREAK) + "]");
        host.hold(tool(SWORD, 1));
        dig("minecraft:stone");
        seen.put("mined.sword", state(host.held()));

        // 保護されていれば、何も起きない
        set("minecraft:stone");
        player.setInventory(0, tool(PICKAXE, 1));
        player.adventure(true);
        player.breakBlock(BREAK);
        player.adventure(false);
        seen.put("mined.protected", state(player.inventory(0)) + " " + block());
        player.breakBlock(BREAK);
        seen.put("mined.allowed", state(player.inventory(0)) + " [" + TckBlockEntities.drops(world, BREAK) + "]");
    }

    /** 性能を読めない間も、減った分は無くならない。 */
    private void unreadable() {
        List<String> results = new ArrayList<>();
        CrossItemStack tool = tool(PICKAXE, 2);
        player.setInventory(0, tool);
        player.wear(100);
        for (int level : new int[] {4, 5, 6, 2, 0, 2}) {
            player.inventory(0).set(TckWand.<Integer>key("gear_level"), level);
            results.add(level + ": " + left(player.inventory(0)));
        }
        seen.put("unreadable", results);
        host.hold(tool(PICKAXE, 4));
        seen.put("unreadable.dig", dig("minecraft:stone") + " | " + state(host.held()));
    }

    // ---- 合わせる

    /** 使った 2 つを合わせて直すことは、どこでもできない。金床で名前を変えることはできる。 */
    private void combine() {
        seen.put("combine.crafting", TckBlockEntities.describe(craft(PICKAXE)) + ", " + TckBlockEntities.describe(craft(VANILLA)));
        world.command("setblock " + TckWand.words(TABLE) + " minecraft:air");
        // 1.13.2 までには無いので、画面が開かない
        world.command("setblock " + TckWand.words(TABLE) + " minecraft:grindstone");
        seen.put("combine.grindstone", TckBlockEntities.describe(join(used(PICKAXE), used(PICKAXE), null)));
        if (!world.stateAt(TABLE).startsWith("minecraft:air") && join(used(VANILLA), used(VANILLA), null).isEmpty()) {
            throw new IllegalStateException("バニラの道具も、砥石で合わせられません");
        }
        world.command("setblock " + TckWand.words(TABLE) + " minecraft:anvil");
        seen.put("combine.anvil", TckBlockEntities.describe(join(used(PICKAXE), used(PICKAXE), null)) + ", "
                + TckBlockEntities.describe(join(used(VANILLA), used(VANILLA), null)));
        CrossItemStack renamed = join(used(PICKAXE), TckBlockEntities.stack("minecraft:stone", 0), "Renamed");
        seen.put("combine.rename", TckBlockEntities.describe(renamed) + " " + left(renamed));
    }

    private CrossItemStack craft(String tool) {
        CrossItemStack[] grid = new CrossItemStack[9];
        Arrays.setAll(grid, i -> i < 2 ? used(tool) : TckBlockEntities.stack("minecraft:stone", 0));
        return TckNature.craftAndTake(world, TABLE, grid).get(0);
    }

    private CrossItemStack used(String tool) {
        player.setInventory(0, tool.equals(VANILLA) ? TckBlockEntities.stack(tool, 1) : tool(tool, 1));
        player.wear(2);
        return copy(player.inventory(0));
    }

    /** @return 右の枠に出たもの。画面が開かなければ空 */
    private CrossItemStack join(CrossItemStack left, CrossItemStack right, String name) {
        TckPlayer smith = world.join("TckSmith");
        smith.stand(TckBlockEntities.at(TABLE, 1, -1, 0));
        smith.rightClick(TABLE);
        if (smith.openSlots() == 0) {
            return TckBlockEntities.stack("minecraft:stone", 0);
        }
        CrossItemStack[] stacks = {left, right};
        for (int i = 0; i < stacks.length; i++) {
            if (!stacks[i].isEmpty()) {
                smith.setInventory(i, stacks[i]);
                smith.click(ANVIL_HOTBAR + i, 0, "PICKUP");
                smith.click(i, 0, "PICKUP");
            }
        }
        if (name != null) {
            smith.rename(name);
        }
        return copy(smith.slot(2));
    }

    // ---- 当てる

    private void attack(TckSteps steps) {
        steps.then(() -> world.command("summon minecraft:cow " + (COW.x() + 0.5) + " " + COW.y() + " " + (COW.z() + 0.5) + " {NoAI:1b}"));
        hit(steps, "pickaxe", tool(PICKAXE, 0), false);
        hit(steps, "sword", tool(SWORD, 0), false);
        hit(steps, "creative", tool(SWORD, 0), true);
        CrossItemStack spent = tool(SWORD, 0);
        steps.then(() -> {
            player.setInventory(0, spent);
            player.wear(1000);
        });
        hit(steps, "spent", spent, false);
        hit(steps, "last", tool(SWORD, 3), false);
        steps.then(() -> {
            player.setInventory(0, tool(SWORD, 3));
            seen.put("hit.byMob", state(player.struckBy(COW)));
        });
        steps.then(() -> world.command("kill @e[type=!player,x=" + COW.x() + ",y=" + COW.y() + ",z=" + COW.z() + ",distance=..5]"));
        steps.ticks(25);
        steps.then(() -> world.takeDrops(COW));
    }

    private void hit(TckSteps steps, String name, CrossItemStack tool, boolean creative) {
        // 前に当ててから、また当たるまで
        steps.ticks(20);
        steps.then(() -> {
            player.setInventory(0, tool);
            for (int i = 0; i < CHARGE; i++) {
                player.tickBody();
            }
        });
        steps.until("牛に当たる", () -> player.attack(COW, creative));
        steps.then(() -> seen.put("hit." + name, state(player.inventory(0))));
    }

    // ---- 起動し直す

    private void keep() {
        host.hold(tool(PICKAXE, 1));
        dig("minecraft:stone");
        seen.put("kept.used", state(host.held()));
        host.store(2);
        host.hold(tool(PICKAXE, 0));
        for (int time = 0; time < 3; time++) {
            dig("minecraft:stone");
        }
        seen.put("kept.spent", state(host.held()));
        host.store(3);
    }

    void afterRestart(TckSteps steps) {
        if (gear == null) {
            return;
        }
        load(steps);
        steps.then(() -> {
            host.restore(2);
            seen.put("kept.used", state(host.held()));
            host.restore(3);
            seen.put("kept.spent", state(host.held()));
            seen.put("kept.dig", dig("minecraft:stone"));
            gear.repair(host.held(), 1);
            seen.put("kept.repaired", dig("minecraft:stone") + " | " + left(host.held()));
            world.force(AREA, false);
        });
    }

    // ---- 部品

    private void load(TckSteps steps) {
        steps.then(() -> world.force(AREA, true));
        steps.until("試験場の読み込み", () -> world.isLoaded(AREA));
        steps.then(() -> {
            world.command("fill " + TckWand.words(at(0, 0, 0)) + " " + TckWand.words(at(15, 0, 15)) + " minecraft:stone");
            host.holdNew(Id.parse(VANILLA));
        });
        // ブロックが読めるようになっても、落ちたものが見えるまでには、まだ何 tick かかかる
        steps.until("落ちたものの読み込み", () -> !dig("minecraft:stone").equals("[]"));
    }

    static CrossItemStack tool(String id, int level) {
        CrossItemStack tool = TckBlockEntities.stack(id, 1);
        tool.set(TckWand.<Integer>key("gear_level"), level);
        return tool;
    }

    /** 対応表で名前を直せるように、アイテムから置く。 */
    private void place(String block) {
        set("minecraft:air");
        host.hold(TckBlockEntities.stack(block, 1));
        world.rightClick(TckBlockEntities.at(BREAK, 0, -1, 0), Direction.UP, 0, 0);
    }

    private void set(String block) {
        world.command("setblock " + TckWand.words(BREAK) + " " + block);
    }

    /** 利き手の道具で掘る。 @return 落ちたもの */
    private String dig(String block) {
        set(block);
        return digSet();
    }

    private String digSet() {
        world.takeDrops(BREAK);
        world.breakBlock(BREAK);
        return "[" + TckBlockEntities.drops(world, BREAK) + "]";
    }

    /** ゲームの最大耐久は、使える回数より 1 多い。 */
    private static String left(CrossItemStack tool) {
        return gear.usesLeft(tool).getAsInt() + " left, " + tool.damage() + "/" + tool.maxDamage();
    }

    private String block() {
        return world.stateAt(BREAK).replaceFirst("\\[.*", "");
    }

    static String state(CrossItemStack tool) {
        return left(tool) + ", " + calls(tool);
    }

    private static String calls(CrossItemStack tool) {
        return "calls [" + tool.get(TckWand.<String>key("gear_calls")) + "]";
    }

    private static CrossItemStack copy(CrossItemStack stack) {
        return TckBlockEntities.copy(stack, stack.count());
    }

    private static String format(double... values) {
        return Arrays.stream(values).mapToObj(value -> String.format(Locale.ROOT, "%.4f", value)).collect(Collectors.joining(" "));
    }

    private static BlockPosition at(int x, int y, int z) {
        return TckBlockEntities.at(AREA, x, y, z);
    }
}
