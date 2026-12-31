package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Direction;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * 生き物、プレイヤー、ワールドのデータの手順。ほかの手順のあとに、離れた場所で行う。
 * 操作の注入を実装していないターゲットでは何もしない。
 */
final class TckLiving {
    private static final BlockPosition AREA = BlockPosition.of(96, 100, 96);
    private static final BlockPosition UNLOADED = BlockPosition.of(1616, 100, 1616);
    private static final BlockPosition NETHER = BlockPosition.of(8, 100, 8);
    private static final BlockPosition STAND = at(8, 0, 8);
    private static final String OFFLINE = "00000000-0000-0007-0000-00000000000b";

    private final TckHost host;
    private final TckWorld world;
    private final TckWand wand;
    private final Map<String, Object> seen;
    private TckPlayer player;
    private TckPlayer nether;

    TckLiving(TckHost host, Map<String, Object> seen) {
        this.host = host;
        this.world = host.world();
        this.wand = new TckWand(host);
        this.seen = seen;
    }

    void firstRun(TckSteps steps) {
        if (!world.checksLiving()) {
            return;
        }
        steps.then(() -> forceArea(true));
        steps.until("試験場の読み込み", () -> area().allMatch(world::isLoaded));
        steps.ticks(5);
        steps.then(() -> {
            clear();
            player = world.join("TckLiving");
            player.stand(STAND);
            // 参加した直後の 60 tick は、ダメージを受けない
            for (int i = 0; i < 70; i++) {
                player.tick();
            }
        });
        // ブロックが読めるようになっても、生き物が見えるまでには、まだ何 tick かかかる
        steps.then(() -> summon("cow", at(8, 1, 8)));
        steps.until("生き物の読み込み", () -> !ask("living", STAND, "3").isEmpty());
        steps.then(() -> kill("cow", at(8, 1, 8)));
        steps.then(this::blockFirst);
        steps.then(this::tooltip);
        steps.then(this::sight);
        steps.then(this::teleport);
        steps.then(this::message);
        steps.then(this::placeBlock);
        steps.then(this::fluids);
        steps.then(this::grow);
        steps.then(this::damage);
        ignite(steps);
        dropped(steps);
        steps.then(this::ownerData);
        nether(steps);
        steps.then(() -> {
            clear();
            world.takeDrops(STAND);
            forceArea(false);
        });
    }

    void afterRestart(TckSteps steps) {
        if (world.checksLiving()) {
            steps.then(() -> {
                seen.put("points.offline", wand.ask("points", AREA, OFFLINE));
                seen.put("points.nobody", wand.ask("points", AREA, "00000000-0000-0000-0000-000000000001"));
                seen.put("points.offline.changed", wand.ask("points", AREA, OFFLINE, "9"));
            });
        }
    }

    /** 骨粉は、木がはみ出すかもしれない周りのチャンクも読み込まれているときだけ効く。 */
    private static Stream<BlockPosition> area() {
        return IntStream.range(0, 9).mapToObj(i -> at((i % 3 - 1) * 16, 0, (i / 3 - 1) * 16));
    }

    private void forceArea(boolean forced) {
        area().forEach(chunk -> world.force(chunk, forced));
    }

    /** 石の床だけにする。 */
    private void clear() {
        world.command("fill " + TckWand.words(at(0, 1, 0)) + " " + TckWand.words(at(15, 15, 15)) + " minecraft:air");
        world.command("fill " + TckWand.words(at(0, 0, 0)) + " " + TckWand.words(at(15, 0, 15)) + " minecraft:stone");
    }

    private String ask(String command, BlockPosition pos, String... args) {
        return TckWand.ask(player, command, pos, args);
    }

    /** ブロックの onUse が SUCCESS を返したら、アイテムの onUse は呼ばれない。 */
    private void blockFirst() {
        BlockPosition crate = at(8, 1, 10);
        set(crate, TckWand.MOD + ":crate");
        player.setInventory(0, TckWand.wand("sight", STAND, "1"));
        player.useOn(crate);
        seen.put("blockFirst.block", player.openSlots() + " slots, wand: " + TckWand.result(player.inventory(0)));
        player.close();
        player.useOn(STAND);
        seen.put("blockFirst.stone", player.openSlots() + " slots, wand used: " + !TckWand.result(player.inventory(0)).isEmpty());
        set(crate, "minecraft:air");
    }

    private void tooltip() {
        player.setInventory(0, TckWand.wand("sight", STAND, "1"));
        seen.put("tooltip.new", ownTooltip(player.tooltip(0)));
        player.look(0, 0);
        player.useItem();
        seen.put("tooltip.used", ownTooltip(player.tooltip(0)));
    }

    /** 名前や、ゲームが足す行を除く。 */
    static List<String> ownTooltip(List<String> lines) {
        return lines.stream().filter(line -> line.startsWith("item.showyard.wand.")).collect(Collectors.toList());
    }

    private void sight() {
        BlockPosition stone = at(11, 2, 8);
        BlockPosition water = at(9, 2, 8);
        set(stone, "minecraft:stone");
        set(water, "minecraft:water");
        player.look(-90, 0);
        seen.put("look.solid", ask("look", STAND, "false"));
        seen.put("look.fluid", ask("look", STAND, "true"));
        set(water, "minecraft:air");
        set(stone, "minecraft:air");
        seen.put("look.nothing", ask("look", STAND, "true"));
        player.look(-90, 90);
        seen.put("look.down", ask("look", STAND, "false"));
        player.look(-90, 0);
        seen.put("sight.near", ask("sight", STAND, "2.5"));
        seen.put("sight.far", ask("sight", STAND, "80"));
    }

    private void teleport() {
        set(at(5, 2, 5), "minecraft:stone");
        seen.put("teleport.free", ask("teleport", at(3, 1, 3)));
        seen.put("teleport.lowCeiling", ask("teleport", at(5, 1, 5)));
        seen.put("teleport.insideBlock", ask("teleport", STAND));
        seen.put("teleport.unloaded", ask("teleport", UNLOADED));
        seen.put("teleport.tooHigh", ask("teleport", at(3, 5000, 3)));
        seen.put("teleport.outsideBorder", ask("teleport", BlockPosition.of(29_999_990, 101, 0)));
        seen.put("teleport.position", player.position().toString());
        player.stand(STAND);
        set(at(5, 2, 5), "minecraft:air");
    }

    private void message() {
        player.tick();
        ask("message", STAND, "abc");
        seen.put("message", player.overlays());
        // 受け取り口は、クリエイティブモードでない人には渡さず、理由を出す
        BlockPosition counter = at(4, 1, 4);
        set(counter, TckWand.MOD + ":counter");
        player.rightClick(counter);
        seen.put("message.counter", player.overlays() + " " + player.openSlots());
        set(counter, "minecraft:air");
    }

    private void placeBlock() {
        BlockPosition floor = at(3, 0, 3);
        host.drainSounds();
        seen.put("place.onFloor", place(floor, Direction.UP));
        seen.put("place.sounds", host.drainSounds());
        seen.put("place.again", place(floor, Direction.UP));
        seen.put("place.side", place(at(3, 1, 3), Direction.EAST));
        set(at(5, 1, 3), "minecraft:snow");
        seen.put("place.inSnow", place(at(5, 1, 3), Direction.UP));
        set(at(6, 1, 3), "minecraft:water");
        seen.put("place.inWater", place(at(6, 1, 3), Direction.UP));
        // 偽のプレイヤーはワールドに入っていないので、自分の体との重なりは TckClientLiving で調べる
        summon("armor_stand", at(9, 1, 3));
        seen.put("place.onBody", place(at(9, 0, 3), Direction.UP) + " " + world.stateAt(at(9, 1, 3)));
        kill("armor_stand", at(9, 1, 3));
        player.adventure(true);
        seen.put("place.adventure", place(at(7, 0, 3), Direction.UP) + " " + world.stateAt(at(7, 1, 3)));
        player.adventure(false);
        seen.put("place.unloaded", place(UNLOADED, Direction.UP));
        BlockPosition top = BlockPosition.of(AREA.x(), world.top(), AREA.z());
        set(top, "minecraft:stone");
        seen.put("place.tooHigh", place(top, Direction.UP));
        set(top, "minecraft:air");
        // 右クリックで置いたときと同じく、置いた人が onPlaced に伝わる
        seen.put("place.onPlaced", ask("placeBlock", at(11, 0, 3), Direction.UP.name(), "pipe") + " " + ask("get", at(11, 1, 3), "owner"));
        seen.put("place.wandsLeft", player.inventory(0).count());
        clear();
    }

    private String place(BlockPosition pos, Direction side) {
        return ask("placeBlock", pos, side.name());
    }

    private void fluids() {
        BlockPosition pos = at(4, 3, 4);
        seen.put("fluid.water", fluid(pos, "flood", "minecraft:water"));
        seen.put("fluid.water.again", fluid(pos, "flood", "minecraft:water"));
        seen.put("fluid.water.removed", fluid(pos, "dry"));
        seen.put("fluid.nothingToRemove", fluid(pos, "dry"));
        seen.put("fluid.lava", fluid(pos, "flood", "minecraft:lava"));
        seen.put("fluid.lava.removed", fluid(pos, "dry"));
        set(pos, "minecraft:water[level=3]");
        seen.put("fluid.flowing.filled", fluid(pos, "flood", "minecraft:water"));
        set(pos, "minecraft:water[level=3]");
        seen.put("fluid.flowing.removed", fluid(pos, "dry"));
        set(pos, "minecraft:stone_slab");
        seen.put("fluid.slab.lava", fluid(pos, "flood", "minecraft:lava"));
        seen.put("fluid.slab.water", fluid(pos, "flood", "minecraft:water"));
        seen.put("fluid.slab.removed", fluid(pos, "dry"));
        set(pos, "minecraft:stone");
        seen.put("fluid.stone", fluid(pos, "flood", "minecraft:water"));
        set(pos, "minecraft:air");
        seen.put("fluid.unloaded", ask("flood", UNLOADED, "minecraft:water") + " " + ask("dry", UNLOADED));
    }

    private String fluid(BlockPosition pos, String command, String... args) {
        return ask(command, pos, args) + " " + world.stateAt(pos);
    }

    private void grow() {
        BlockPosition soil = at(12, 0, 12);
        BlockPosition crop = at(12, 1, 12);
        set(soil, "minecraft:farmland[moisture=7]");
        set(crop, "minecraft:wheat[age=0]");
        seen.put("grow.wheat", ask("grow", crop) + ", grown: " + !world.stateAt(crop).contains("age=0"));
        set(crop, "minecraft:wheat[age=7]");
        seen.put("grow.ripe", ask("grow", crop));
        seen.put("grow.stone", ask("grow", STAND));
        seen.put("grow.unloaded", ask("grow", UNLOADED));
        set(crop, "minecraft:air");
        set(soil, "minecraft:dirt");
        set(crop, "minecraft:oak_sapling");
        for (int i = 0; i < 200 && world.stateAt(crop).contains("sapling"); i++) {
            ask("grow", crop);
        }
        seen.put("grow.sapling", world.stateAt(crop));
        clear();
    }

    /** 3 秒の間、1 秒に 1 ずつ減る。雨には当たらない。 */
    private void ignite(TckSteps steps) {
        BlockPosition cow = at(7, 1, 12);
        steps.then(() -> {
            world.command("weather clear 100000");
            summon("cow", cow);
        });
        steps.until("生き物が動き始める", () -> !ask("living", cow, "1").isEmpty());
        steps.ticks(3);
        steps.then(() -> seen.put("ignite", ask("ignite", cow, "3") + ask("living", cow, "1")));
        steps.ticks(80);
        steps.then(() -> {
            seen.put("ignite.after", ask("living", cow, "1"));
            kill("cow", cow);
        });
        steps.ticks(1);
    }

    /** 日の光で燃えないように、同じ tick の中で終える。 */
    private void damage() {
        BlockPosition zombie = at(4, 1, 12);
        summon("zombie", zombie);
        summon("cow", at(7, 1, 12));
        summon("armor_stand", at(4, 1, 13));
        seen.put("living", wand.ask("living", zombie, "5"));
        seen.put("living.near", wand.ask("living", zombie, "1"));
        seen.put("damage", wand.ask("hurt", zombie, "4"));
        seen.put("damage.again", wand.ask("hurt", zombie, "4"));
        seen.put("damage.more", wand.ask("hurt", zombie, "10"));
        seen.put("damage.kill", wand.ask("hurt", zombie, "1000"));
        seen.put("living.afterKill", wand.ask("living", zombie, "5"));
        seen.put("damage.player", ask("hurtMe", STAND, "3"));
        kill("cow", zombie);
        kill("armor_stand", zombie);
        world.takeDrops(STAND);
    }

    private void summon(String type, BlockPosition pos) {
        world.command("summon minecraft:" + type + " " + (pos.x() + 0.5) + " " + pos.y() + " " + (pos.z() + 0.5) + " {NoAI:1b}");
    }

    /** 落とすものも片付ける。 */
    private void kill(String type, BlockPosition pos) {
        world.command("kill @e[type=" + type + ",x=" + pos.x() + ",y=" + pos.y() + ",z=" + pos.z() + ",distance=..10]");
        world.takeDrops(STAND);
    }

    private void dropped(TckSteps steps) {
        BlockPosition vanilla = at(8, 1, 8);
        BlockPosition chest = at(8, 1, 10);
        steps.then(() -> {
            set(chest, TckWand.MOD + ":chest");
            drop(vanilla, "minecraft:stone", "minecraft:stone", "minecraft:dirt");
            seen.put("dropped.tooEarly", wand.ask("dropped", chest));
            seen.put("dropped.at", wand.ask("droppedAt", chest));
        });
        steps.ticks(15);
        steps.then(() -> {
            seen.put("dropped", wand.ask("dropped", chest));
            seen.put("collect.some", collect(chest, "70", "minecraft:stone"));
            seen.put("collect.rest", collect(chest, "1000", "any"));
            for (int slot = 0; slot < 5; slot++) {
                world.port(chest, Direction.UP).get().insert(slot, TckBlockEntities.stack("minecraft:stone", 64), true);
            }
            drop(vanilla, "minecraft:stone", "minecraft:gravel");
        });
        steps.ticks(15);
        steps.then(() -> {
            seen.put("collect.full", collect(chest, "1000", "any"));
            seen.put("collect.leftOnGround", TckBlockEntities.drops(world, STAND));
            set(chest, "minecraft:air");
        });
    }

    /** バニラのチェストを壊して、64 個ずつ落とす。 */
    private void drop(BlockPosition pos, String... items) {
        set(pos, "minecraft:chest");
        for (int slot = 0; slot < items.length; slot++) {
            world.putItem(pos, slot, items[slot], 64);
        }
        world.breakBlock(pos);
    }

    private String collect(BlockPosition chest, String max, String item) {
        String moved = wand.ask("collect", chest, max, item);
        // 落ちた場所は乱数で決まり、近いものから入るので、枠の順には並べない
        String contents = Arrays.stream(TckBlockEntities.contents(world, chest).split(" (?=\\d+:)"))
                .map(slot -> slot.substring(slot.indexOf(':') + 1)).sorted().collect(Collectors.joining(", "));
        return moved + " | " + contents + " | " + wand.ask("dropped", chest);
    }

    private void ownerData() {
        seen.put("points.default", wand.ask("points", AREA, OFFLINE));
        seen.put("points.set", wand.ask("points", AREA, OFFLINE, "7"));
        seen.put("points.me", ask("points", AREA, "me", "3") + " " + ask("points", AREA, OFFLINE));
        seen.put("points.otherThread", wand.ask("pointsElsewhere", AREA));
    }

    private void nether(TckSteps steps) {
        steps.then(() -> {
            world.command("execute in minecraft:the_nether run forceload add 0 0");
            nether = world.nether().join("TckNether");
        });
        steps.until("ネザーの読み込み", () -> {
            world.command("execute in minecraft:the_nether run setblock " + TckWand.words(NETHER) + " minecraft:air");
            return TckWand.ask(nether, "read", NETHER).equals("minecraft:air[]");
        });
        steps.then(() -> {
            seen.put("nether.water", TckWand.ask(nether, "flood", NETHER, "minecraft:water") + " " + TckWand.ask(nether, "read", NETHER));
            seen.put("nether.lava", TckWand.ask(nether, "flood", NETHER, "minecraft:lava") + " " + TckWand.ask(nether, "read", NETHER));
            seen.put("nether.points", TckWand.ask(nether, "points", NETHER, OFFLINE));
            world.command("execute in minecraft:the_nether run setblock " + TckWand.words(NETHER) + " minecraft:air");
            world.command("execute in minecraft:the_nether run forceload remove 0 0");
        });
    }

    private void set(BlockPosition pos, String block) {
        world.command("setblock " + TckWand.words(pos) + " " + block);
    }

    private static BlockPosition at(int x, int y, int z) {
        return TckBlockEntities.at(AREA, x, y, z);
    }
}
