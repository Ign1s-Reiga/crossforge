package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 装備の力、戦いの通知、チェストの戦利品、エンチャントの手順。equipment.json、loot.json、enchantments.json に書き出す。
 * {@link TckGear} のあとに、離れた場所で行う。使えないものは飛ばす。処理は、検査用の MOD の Fighting にある。
 */
final class TckEquipment {
    private static final BlockPosition AREA = BlockPosition.of(704, 100, 96);
    /** 当てる相手から離して、落ちた物が、どちらの足元にあるかを見分ける。 */
    private static final BlockPosition STAND = at(2, 0, 2);
    private static final BlockPosition TARGET = at(13, 1, 13);
    private static final BlockPosition ELITE = at(13, 1, 2);
    private static final BlockPosition KEPT_ELITE = at(2, 1, 13);
    private static final BlockPosition BREAK = at(3, 1, 3);
    private static final BlockPosition CHEST = at(7, 1, 7);
    private static final BlockPosition KEPT_SWORD = at(5, 1, 8);
    /** バニラのチェスト。検査用の MOD を外しても、残る。 */
    private static final BlockPosition KEPT_CHEST = at(5, 1, 6);
    /** チェストの画面で、持ち物の 0 番の枠。 */
    private static final int CHEST_HOTBAR = 54;
    /** 振る力がたまるまでの tick。 */
    private static final int CHARGE = 25;
    private static final String SWORD = "minecraft:iron_sword";
    private static final String PICKAXE = "minecraft:iron_pickaxe";
    private static final String CHESTPLATE = "minecraft:iron_chestplate";

    private final TckHost host;
    private final TckWorld world;
    private final TckWand wand;
    private TckPlayer player;

    TckEquipment(TckHost host) {
        this.host = host;
        this.world = host.world();
        this.wand = new TckWand(host);
    }

    void firstRun(TckSteps steps, Map<String, Object> equipmentSeen, Map<String, Object> loot, Map<String, Object> enchantments) {
        boolean hasLoot = TckNature.has("loot.chest");
        boolean hasEnchantments = TckNature.has("enchantment");
        if (!TckNature.has("equipment.kind") && !hasLoot && !hasEnchantments) {
            return;
        }
        load(steps);
        steps.then(() -> {
            player = world.join("TckFighter");
            player.stand(STAND);
            fights();
        });
        if (TckNature.has("equipment.kind")) {
            steps.then(() -> {
                kinds(equipmentSeen);
                attributes(equipmentSeen);
                body(equipmentSeen);
                mining(equipmentSeen);
                upgrade(equipmentSeen);
                breaking(equipmentSeen);
            });
            strike(steps, equipmentSeen);
            spawn(steps, equipmentSeen);
            kill(steps, equipmentSeen);
        }
        if (hasLoot) {
            steps.then(() -> loot(loot));
        }
        if (hasEnchantments) {
            enchant(steps, enchantments);
        }
        steps.then(() -> world.force(AREA, false));
    }

    // ---- 装備の力

    private void kinds(Map<String, Object> seen) {
        List<String> kinds = new ArrayList<>();
        for (String item : Arrays.asList("iron_sword", "iron_axe", "iron_pickaxe", "iron_shovel", "iron_helmet", "iron_chestplate", "iron_leggings", "iron_boots",
                "bow", "iron_hoe", "shield", "stone")) {
            kinds.add(item + " " + kind(TckBlockEntities.stack("minecraft:" + item, 1)));
        }
        for (String tool : Arrays.asList("gear_sword", "gear_pickaxe", "gear_axe", "gear_shovel", "gear_hoe")) {
            kinds.add(tool + " " + (TckGear.gear == null ? "none" : kind(TckGear.tool(TckWand.MOD + ":" + tool, 1))));
        }
        seen.put("kinds", kinds);
        set(CHEST, "minecraft:air");
        world.takeDrops(CHEST);
    }

    private String kind(CrossItemStack stack) {
        keep(CHEST, TckWand.MOD + ":chest", stack);
        return wand.ask("kind", CHEST);
    }

    private void attributes(Map<String, Object> seen) {
        seen.put("attributes.plain", attributes(TckBlockEntities.stack(SWORD, 1)));
        seen.put("attributes.bonus", attributes(powered(SWORD, "ATTACK_DAMAGE=2,ATTACK_SPEED=0.5")));
        // 持ったまま変えても、古い分は残らない
        player.inventory(0).set(TckWand.<String>key("power"), "ATTACK_DAMAGE=1");
        player.tickBody();
        seen.put("attributes.changed", format(player.attack()));
        seen.put("attributes.swapped", attributes(TckBlockEntities.stack(SWORD, 1)));
        seen.put("attributes.emptyHand", attributes(empty()));
        // 着ける所が違う
        seen.put("attributes.wrongSlot", attributes(powered(CHESTPLATE, "ATTACK_DAMAGE=2")));
        player.setInventory(0, empty());
        player.setInventory(39, powered(SWORD, "ATTACK_DAMAGE=2"));
        player.tickBody();
        seen.put("attributes.onHead", format(player.attack()));
        player.setInventory(39, empty());
        player.tickBody();
    }

    private String attributes(CrossItemStack held) {
        player.setInventory(0, held);
        player.tickBody();
        return format(player.attack());
    }

    /** 足した値は保存せず、入り直したときに付け直す。 */
    private void body(Map<String, Object> seen) {
        seen.put("body.plain", format(player.body()));
        player.setInventory(38, powered(CHESTPLATE, "MAX_HEALTH=4,ARMOR=3,MOVEMENT_SPEED=0.2"));
        player.tickBody();
        seen.put("body.bonus", format(player.body()));
        player = player.rejoin();
        player.stand(STAND);
        seen.put("body.loaded", format(player.body()[0]));
        player.tickBody();
        seen.put("body.rejoined", format(player.body()));
        player.setInventory(38, empty());
        player.tickBody();
        seen.put("body.off", format(player.body()));
    }

    private void mining(Map<String, Object> seen) {
        List<String> speeds = new ArrayList<>();
        for (String power : Arrays.asList("", "MINING_SPEED=0.5", "MINING_SPEED=-2")) {
            speeds.add("pickaxe " + power + " " + speed("minecraft:stone", powered(PICKAXE, power)));
        }
        speeds.add("pickaxe on dirt " + speed("minecraft:dirt", powered(PICKAXE, "MINING_SPEED=0.5")));
        speeds.add("sword " + speed("minecraft:stone", powered(SWORD, "MINING_SPEED=0.5")));
        seen.put("mining", speeds);
    }

    private String speed(String block, CrossItemStack tool) {
        set(BREAK, block);
        host.hold(tool);
        return format(world.breakProgress(BREAK));
    }

    /** 強化台で、ダイヤモンドからネザライトに替える。ネザライトの無い 1.15.2 までは飛ばす。 */
    private void upgrade(Map<String, Object> seen) {
        List<String> wrong = new ArrayList<>();
        set(CHEST, "minecraft:air");
        set(CHEST, "minecraft:netherite_block");
        if (world.stateAt(CHEST).startsWith("minecraft:netherite_block")) {
            set(CHEST, "minecraft:smithing_table");
            player.rightClick(CHEST);
            int slots = player.openSlots();
            // 1.20 から、型の枠が増えた
            int template = slots - 39;
            if (template == 1) {
                put(1, 0, "minecraft:netherite_upgrade_smithing_template", slots);
            }
            put(2, template + 1, "minecraft:netherite_ingot", slots);
            player.setInventory(3, powered("minecraft:diamond_sword", "ATTACK_DAMAGE=2"));
            move(3, template, slots);
            player.setInventory(0, empty());
            player.click(template + 2, 0, "PICKUP");
            player.click(slots - 9, 0, "PICKUP");
            player.close();
            player.tickBody();
            String result = TckBlockEntities.describe(player.inventory(0)) + " " + format(player.attack());
            if (!result.equals("minecraft:netherite_sword x1 10.0000 1.6000")) {
                wrong.add(result);
            }
        }
        seen.put("upgrade.wrong", wrong);
        set(CHEST, "minecraft:air");
    }

    private void put(int index, int slot, String item, int slots) {
        player.setInventory(index, TckBlockEntities.stack(item, 1));
        move(index, slot, slots);
    }

    private void move(int index, int slot, int slots) {
        player.click(slots - 9 + index, 0, "PICKUP");
        player.click(slot, 0, "PICKUP");
    }

    // ---- 続けて掘る

    private void breaking(Map<String, Object> seen) {
        BlockPosition next = at(4, 1, 3);
        BlockPosition above = at(3, 2, 3);
        seen.put("vein", vein("1,0,0 0,1,0", 0, next, above));
        seen.put("vein.left", states(next, above));
        // 空気、岩盤、水、自分
        BlockPosition bedrock = at(3, 0, 11);
        BlockPosition water = at(3, 0, 10);
        set(bedrock, "minecraft:bedrock");
        set(water, "minecraft:water");
        seen.put("vein.refused", vein("1,0,0 0,-1,8 0,-1,7 0,0,0", 0));
        seen.put("vein.refused.left", states(bedrock, water));
        set(water, "minecraft:stone");
        // 土地を守る MOD は、1 つずつ止められる
        world.protect(next);
        seen.put("vein.protected", vein("1,0,0 0,1,0", 0, next, above));
        world.protect(null);
        seen.put("vein.protected.left", states(next, above));
        set(next, "minecraft:air");
        // 元のブロックの分の耐久は、残す。1.12.2 の道具は、最大を超えるまで壊れない
        player.setInventory(0, TckBlockEntities.stack(PICKAXE, 1));
        player.wear(250);
        int last = player.inventory(0).isEmpty() ? 249 : 250;
        seen.put("vein.lastUse", vein("1,0,0", last, next));
        seen.put("vein.lastUse.left", states(next));
        set(next, "minecraft:air");
        seen.put("vein.lastTwo", vein("1,0,0 0,1,0", last - 1, next, above));
        seen.put("vein.lastTwo.left", states(next, above));
        set(above, "minecraft:air");
        // この道具では採れないブロックでは、呼ばれない
        set(BREAK, "minecraft:obsidian");
        player.setInventory(0, tool("1,0,0", 0));
        player.breakBlock(BREAK);
        seen.put("vein.tooHard", "[" + fights() + "]");

        set(BREAK, "minecraft:stone");
        set(next, "minecraft:stone");
        host.hold(tool("1,0,0", 0));
        world.breakBlockInCreative(BREAK);
        String held = String.valueOf(host.held().damage());
        seen.put("vein.creative", fights() + " | damage " + held + " | " + states(BREAK, next));
        set(next, "minecraft:air");
        world.takeDrops(BREAK);
    }

    private CrossItemStack tool(String offsets, int damage) {
        CrossItemStack tool = TckBlockEntities.stack(PICKAXE, 1);
        tool.set(TckWand.<String>key("vein"), offsets);
        player.setInventory(0, tool);
        if (damage > 0) {
            player.wear(damage);
        }
        return TckBlockEntities.copy(player.inventory(0), 1);
    }

    /** @return 呼ばれた処理、道具の傷、落ちたもの */
    private String vein(String offsets, int damage, BlockPosition... stones) {
        set(BREAK, "minecraft:stone");
        for (BlockPosition stone : stones) {
            set(stone, "minecraft:stone");
        }
        world.takeDrops(BREAK);
        player.setInventory(0, tool(offsets, damage));
        player.breakBlock(BREAK);
        CrossItemStack left = player.inventory(0);
        return fights() + " | " + (left.isEmpty() ? "broken" : "damage " + left.damage()) + " | " + TckBlockEntities.drops(world, BREAK);
    }

    private String states(BlockPosition... places) {
        return Arrays.stream(places).map(pos -> world.stateAt(pos).replaceFirst("\\[.*", "").replace("minecraft:", "")).collect(Collectors.joining(", "));
    }

    // ---- 戦い

    private void strike(TckSteps steps, Map<String, Object> seen) {
        steps.then(() -> summon("cow", TARGET, "NoAI:1b"));
        hit(steps, seen, "cow", 0);
        // 残りの体力より多くは、当たらない
        hit(steps, seen, "weak", 1);
        clear(steps);
        // もともとの防御は 2
        steps.then(() -> summon("zombie", TARGET, "NoAI:1b,IsBaby:0b"));
        hit(steps, seen, "zombie", 20);
        steps.then(() -> world.equip(TARGET, "CHEST", TckBlockEntities.stack(CHESTPLATE, 1)));
        hit(steps, seen, "armored", 20);
        clear(steps);
        // 黄色いハートで受けた 4 は、体力から減らない
        steps.then(() -> {
            summon("cow", TARGET, "NoAI:1b");
            world.command("effect give " + living(TARGET) + " minecraft:absorption 60 0");
        });
        hit(steps, seen, "absorbed", 0);
        steps.ticks(20);
        steps.then(() -> {
            player.thorns(TARGET);
            seen.put("strike.thorns", "[" + fights() + "] " + world.living(TARGET));
        });
        clear(steps);
    }

    /** @param health 当てる前の体力。0 なら変えない */
    private void hit(TckSteps steps, Map<String, Object> seen, String name, float health) {
        ready(steps, powered(SWORD, "ATTACK_DAMAGE=2"));
        steps.until("当てる相手の読み込み", () -> !world.living(TARGET).isEmpty());
        // 読み込んだばかりの相手は、まだ動いていないことがあり、その間は前に当ててからの時間が進まない
        steps.until("相手に当たる", () -> {
            if (health > 0) {
                world.setHealth(TARGET, health);
            }
            if (!player.attack(TARGET, false)) {
                return false;
            }
            seen.put("strike." + name, fights() + " | " + world.living(TARGET));
            return true;
        });
    }

    /** 前に当ててから、また当たるまでと、振る力がたまるまで待つ。 */
    private void ready(TckSteps steps, CrossItemStack weapon) {
        steps.ticks(20);
        steps.then(() -> {
            player.setInventory(0, weapon);
            for (int i = 0; i < CHARGE; i++) {
                player.tickBody();
            }
        });
    }

    private void spawn(TckSteps steps, Map<String, Object> seen) {
        steps.then(() -> {
            summonElite(ELITE, 0x3c);
            summonElite(KEPT_ELITE, 0x6a);
        });
        steps.ticks(5);
        // 並びは、ゲームが生き物を数える順なので、決まっていない
        steps.then(() -> {
            seen.put("spawn", Arrays.stream(fights().split(", ")).sorted().collect(Collectors.toList()));
            seen.put("spawn.living", world.living(ELITE));
            seen.put("spawn.worn", Stream.of("HEAD", "CHEST", "LEGS", "FEET").map(slot -> TckBlockEntities.describe(world.equipped(ELITE, slot))).collect(Collectors.joining(", ")));
        });
        steps.ticks(5);
        steps.then(() -> seen.put("spawn.again", "[" + fights() + "]"));
    }

    private void summonElite(BlockPosition pos, int id) {
        CrossItemStack sword = TckBlockEntities.stack(SWORD, 1);
        sword.set(TckWand.<Boolean>key("elite"), true);
        summon("zombie", pos, "NoAI:1b,IsBaby:0b,PersistenceRequired:1b,UUID:[I;2035482624,1073774592,-2147483648," + id + "]");
        world.equip(pos, "MAINHAND", sword);
    }

    private void kill(TckSteps steps, Map<String, Object> seen) {
        CrossItemStack sword = TckBlockEntities.stack(SWORD, 1);
        sword.set(TckWand.<Integer>key("reap"), 7);
        ready(steps, sword);
        steps.then(() -> {
            world.takeDrops(STAND);
            world.takeDrops(ELITE);
            world.takeExperience(ELITE);
            world.setHealth(ELITE, 1);
            player.attack(ELITE, false);
            seen.put("kill", fights());
            // 腐った肉と、手に持っていた剣は、落ちるかどうかが決まっていない
            seen.put("kill.atPlayer", armor(STAND));
            seen.put("kill.atTarget", armor(ELITE));
        });
        // 1.12.2 の敵の経験値は、倒れてから 20 tick あと
        steps.ticks(25);
        steps.then(() -> seen.put("kill.experience", world.takeExperience(ELITE).contains(7)));
    }

    private List<String> armor(BlockPosition pos) {
        return world.takeDrops(pos).stream().filter(stack -> stack.maxDamage() > 0 && !stack.itemId().path().endsWith("_sword"))
                .map(stack -> TckBlockEntities.describe(stack) + " damage " + stack.damage()).sorted().collect(Collectors.toList());
    }

    // ---- チェスト

    private void loot(Map<String, Object> seen) {
        String first = open("chests/simple_dungeon", 5, seen, "dungeon");
        seen.put("sameSeed", open("chests/simple_dungeon", 5, seen, "dungeonAgain").equals(first));
        seen.put("otherSeed", open("chests/simple_dungeon", 6, seen, "otherDungeon").equals(first));
        open("chests/spawn_bonus_chest", 5, seen, "bonus");
        open("gameplay/fishing", 5, seen, "fishing");
        set(CHEST, "minecraft:air");
    }

    /** @return 処理が引いた乱数 */
    private String open(String table, long seed, Map<String, Object> seen, String name) {
        set(CHEST, "minecraft:air");
        set(CHEST, "minecraft:chest");
        world.command("data merge block " + TckWand.words(CHEST) + " {LootTable:\"minecraft:" + table + "\",LootTableSeed:" + seed + "L}");
        player.rightClick(CHEST);
        int stars = 0;
        int filled = 0;
        for (int slot = 0; slot < 27; slot++) {
            CrossItemStack stack = player.slot(slot);
            filled += stack.isEmpty() ? 0 : 1;
            stars += stack.itemId().path().equals("nether_star") ? stack.count() : 0;
        }
        player.close();
        String[] calls = fights().split(" ");
        seen.put(name, calls[0] + ", stars " + stars + ", filled " + (filled > stars));
        return calls.length > 1 ? calls[1] : "";
    }

    // ---- エンチャント

    /** 名前の一覧に載っていないプレイヤーには命令が届かないので、生き物に持たせて付ける。 */
    private void enchant(TckSteps steps, Map<String, Object> seen) {
        steps.then(() -> summon("zombie", TARGET, "NoAI:1b,IsBaby:0b"));
        steps.until("付ける相手の読み込み", () -> !world.living(TARGET).isEmpty());
        steps.then(() -> {
            seen.put("sword", enchant(SWORD, "keen 3"));
            seen.put("sword.max", enchant(SWORD, "keen 5"));
            seen.put("sword.tooHigh", enchant(SWORD, "keen 6"));
            seen.put("sword.wrongKind", enchant(SWORD, "delve 1"));
            seen.put("pickaxe", enchant(PICKAXE, "delve 2"));
            seen.put("pickaxe.wrongKind", enchant(PICKAXE, "keen 1"));
            seen.put("helmet", enchant("minecraft:iron_helmet", "keen 1"));

            List<String> glazed = new ArrayList<>();
            for (String item : Arrays.asList("iron_helmet", "iron_chestplate", "iron_leggings", "iron_boots", "iron_axe", "iron_sword")) {
                glazed.add(enchant("minecraft:" + item, "glaze 1"));
            }
            seen.put("glaze", glazed);

            for (String item : Arrays.asList(SWORD, PICKAXE, "minecraft:iron_hoe", "minecraft:iron_boots")) {
                Set<String> found = new TreeSet<>();
                for (int i = 0; i < 300; i++) {
                    found.addAll(roll(world, player, CHEST, item));
                }
                seen.put("table." + item.substring("minecraft:iron_".length()), found.toString());
            }

            Map<String, Integer> counts = new TreeMap<>();
            for (int i = 0; i < 4_000; i++) {
                roll(world, player, CHEST, "minecraft:iron_axe").forEach(name -> counts.merge(name, 1, Integer::sum));
            }
            System.out.println("[TCK] 斧に付いた数: " + counts);
            // 出やすさの重みは 10、5、2、1。4,000 回引けば、多い順が入れ替わることはまず無い
            seen.put("table.axe", counts.keySet().stream().sorted(Comparator.comparing(counts::get).reversed()).collect(Collectors.joining(" > ")));

            enchant(SWORD, "keen 3");
            keep(KEPT_SWORD, TckWand.MOD + ":chest", world.equipped(TARGET, "MAINHAND"));
            set(KEPT_CHEST, "minecraft:air");
            set(KEPT_CHEST, "minecraft:chest");
            player.setInventory(0, TckBlockEntities.copy(world.equipped(TARGET, "MAINHAND"), 1));
            player.rightClick(KEPT_CHEST);
            player.click(CHEST_HOTBAR, 0, "QUICK_MOVE");
            seen.put("kept", TckBlockEntities.describe(player.slot(0)));
            player.close();
        });
        clear(steps);
    }

    /**
     * エンチャントの台で 1 回付ける。付ける前と付けたあとの物は、手持ちの 0 番に置く。本棚は無い。
     *
     * @return 付いた、検査用の MOD のエンチャント
     */
    static List<String> roll(TckWorld world, TckPlayer player, BlockPosition table, String item) {
        if (!world.stateAt(table).startsWith("minecraft:enchanting_table")) {
            world.command("setblock " + TckWand.words(table) + " minecraft:enchanting_table");
        }
        int hotbar = 29;
        player.setInventory(0, TckBlockEntities.stack(item, 1));
        player.rightClick(table);
        player.click(hotbar, 0, "PICKUP");
        player.click(0, 0, "PICKUP");
        player.chooseEnchantment();
        player.click(0, 0, "PICKUP");
        player.click(hotbar, 0, "PICKUP");
        player.close();
        return player.tooltip(0).stream().filter(line -> line.startsWith("enchantment." + TckWand.MOD + ".")).collect(Collectors.toList());
    }

    private String enchant(String item, String enchantment) {
        world.equip(TARGET, "MAINHAND", TckBlockEntities.stack(item, 1));
        world.command("enchant " + living(TARGET) + " " + TckWand.MOD + ":" + enchantment);
        keep(CHEST, TckWand.MOD + ":chest", world.equipped(TARGET, "MAINHAND"));
        return wand.ask("levels", CHEST);
    }

    /** 検査用の MOD の入れ物は、持って右クリックすると、初めの枠に入る。 */
    private void keep(BlockPosition pos, String block, CrossItemStack stack) {
        set(pos, "minecraft:air");
        set(pos, block);
        player.setInventory(0, TckBlockEntities.copy(stack, 1));
        player.rightClick(pos);
    }

    // ---- 起動し直す

    void afterRestart(TckSteps steps, Map<String, Object> equipmentSeen, Map<String, Object> enchantments) {
        if (!TckNature.has("equipment.kind") && !TckNature.has("enchantment")) {
            return;
        }
        load(steps);
        if (TckNature.has("equipment.kind")) {
            // 装備の力は、敵が動き始めてから付く。1.16 では、見えてから動き始めるまでに間がある
            steps.until("強い敵に装備の力が付く", () -> world.living(KEPT_ELITE).contains("/44.0"));
            steps.ticks(5);
            steps.then(() -> {
                equipmentSeen.put("elite", world.living(KEPT_ELITE));
                equipmentSeen.put("elite.again", "[" + fights() + "]");
            });
        }
        if (TckNature.has("enchantment")) {
            steps.then(() -> enchantments.put("sword", wand.ask("levels", KEPT_SWORD)));
        }
        steps.then(() -> world.force(AREA, false));
    }

    /** 検査用の MOD を外して、同じワールドを開く。エンチャントは消えるが、ワールドと、付いていた剣は残る。 */
    void removed(TckSteps steps, Map<String, Object> seen) {
        load(steps);
        steps.until("強い敵の読み込み", () -> !world.living(KEPT_ELITE).isEmpty());
        steps.then(() -> {
            player = world.join("TckFighter");
            player.stand(STAND);
            player.rightClick(KEPT_CHEST);
            seen.put("chest", TckBlockEntities.describe(player.slot(0)));
            // 敵に足した力は敵に保存してあるので残り、装備の力は消える。名前は、翻訳が無くなって版で違うので比べない
            seen.put("elite", world.living(KEPT_ELITE).split(" ")[0]);
        });
    }

    // ---- 部品

    private void load(TckSteps steps) {
        steps.then(() -> world.force(AREA, true));
        steps.until("試験場の読み込み", () -> world.isLoaded(AREA));
        steps.then(() -> {
            world.command("fill " + TckWand.words(at(0, 0, 0)) + " " + TckWand.words(at(15, 0, 15)) + " minecraft:stone");
            // 敵が燃えないように、夜にする。屋根だけでは、影の計算が湧くまでに間に合わないことがある
            world.command("time set 14000");
            world.command("fill " + TckWand.words(at(0, 6, 0)) + " " + TckWand.words(at(15, 6, 15)) + " minecraft:stone");
            host.holdNew(Id.parse(PICKAXE));
        });
        // ブロックが読めるようになっても、落ちたものが見えるまでには、まだ何 tick かかかる
        steps.until("落ちたものの読み込み", () -> {
            set(BREAK, "minecraft:stone");
            world.breakBlock(BREAK);
            return !world.takeDrops(BREAK).isEmpty();
        });
    }

    private void clear(TckSteps steps) {
        steps.then(() -> world.command("kill " + living(TARGET)));
        steps.ticks(25);
        steps.then(() -> {
            world.takeDrops(TARGET);
            world.takeExperience(TARGET);
        });
    }

    private void summon(String type, BlockPosition pos, String data) {
        world.command("summon minecraft:" + type + " " + (pos.x() + 0.5) + " " + pos.y() + " " + (pos.z() + 0.5) + " {" + data + "}");
    }

    private static String living(BlockPosition pos) {
        return "@e[type=!player,x=" + pos.x() + ",y=" + pos.y() + ",z=" + pos.z() + ",distance=..2]";
    }

    private void set(BlockPosition pos, String block) {
        world.command("setblock " + TckWand.words(pos) + " " + block);
    }

    /** 前に聞いてから後に呼ばれた処理。 */
    private String fights() {
        return wand.ask("fights", AREA);
    }

    static CrossItemStack powered(String item, String power) {
        CrossItemStack stack = TckBlockEntities.stack(item, 1);
        stack.set(TckWand.<String>key("power"), power);
        return stack;
    }

    private static CrossItemStack empty() {
        return TckBlockEntities.stack("minecraft:stone", 0);
    }

    private static String format(double... values) {
        return Arrays.stream(values).mapToObj(value -> String.format(Locale.ROOT, "%.4f", value)).collect(Collectors.joining(" "));
    }

    private static BlockPosition at(int x, int y, int z) {
        return TckBlockEntities.at(AREA, x, y, z);
    }
}
