package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * 機械のレシピの手順。レシピは、検査用の MOD の JAR と、途中でワールドに置くデータパックにある。
 * 場所は {@link TckBlockEntities} の試験場の中で、そちらの手順のあとに行う。
 */
final class TckRecipes {
    private static final BlockPosition FURNACE = BlockPosition.of(17, 100, 29);
    private static final BlockPosition CRUSHER = BlockPosition.of(19, 100, 29);
    private static final BlockPosition FUELS = BlockPosition.of(21, 100, 29);
    private static final BlockPosition KEPT = BlockPosition.of(23, 100, 29);
    /** 総称の {@code cf:ores/iron} が指すタグ。 */
    private static final List<String> IRON_ORES = List.of("forge/tags/items/ores/iron", "forge/tags/item/ores/iron", "c/tags/item/ores/iron");

    private final TckHost host;
    private final TckWorld world;
    private final TckWand wand;
    private final TckBlockEntities blocks;
    private final Map<String, Object> seen;

    TckRecipes(TckHost host, Map<String, Object> seen) {
        this.host = host;
        this.world = host.world();
        this.wand = new TckWand(host);
        this.blocks = new TckBlockEntities(host, seen);
        this.seen = seen;
    }

    void firstRun(TckSteps steps) {
        steps.then(this::fuels);
        smelting(steps);
        crushing(steps);
        dataPack(steps);
        steps.then(() -> {
            blocks.place(KEPT, "electric_furnace");
            blocks.insert(KEPT, 0, TckBlockEntities.stack("minecraft:sand", 1));
            // 50 tick 分
            wand.ask("charge", KEPT, "1000");
        });
        steps.ticks(60);
        look(steps, "recipe.kept", KEPT);
    }

    /** 電気が切れて止まっていた機械が、続きから動く。 */
    void afterRestart(TckSteps steps) {
        look(steps, "recipe.kept", KEPT);
        steps.then(() -> wand.ask("charge", KEPT, "3000"));
        steps.ticks(149);
        look(steps, "recipe.kept.almost", KEPT);
        steps.ticks(1);
        look(steps, "recipe.kept.finished", KEPT);
    }

    private void fuels() {
        blocks.place(FUELS, "chest");
        String[] items = {"coal", "stick", "stone", "oak_planks", "lava_bucket"};
        for (int slot = 0; slot < items.length; slot++) {
            blocks.insert(FUELS, slot, TckBlockEntities.stack("minecraft:" + items[slot], 1));
        }
        seen.put("recipe.fuels", wand.ask("fuels", FUELS));
    }

    private void smelting(TckSteps steps) {
        steps.then(() -> {
            blocks.place(FURNACE, "electric_furnace");
            blocks.insert(FURNACE, 0, TckBlockEntities.stack("minecraft:iron_ore", 2));
        });
        steps.ticks(5);
        look(steps, "recipe.noEnergy", FURNACE);
        steps.then(() -> wand.ask("charge", FURNACE, "10000"));
        steps.ticks(9);
        look(steps, "recipe.almost", FURNACE);
        steps.ticks(1);
        look(steps, "recipe.finished", FURNACE);
        steps.ticks(11);
        look(steps, "recipe.idle", FURNACE);
        // 素材は総称の cf:chests。1.16.5 までは、2 つ以上のアイテムがある鉱石の総称が無い
        steps.then(() -> blocks.insert(FURNACE, 0, TckBlockEntities.stack("minecraft:trapped_chest", 1)));
        steps.ticks(10);
        look(steps, "recipe.tag", FURNACE);

        steps.then(() -> {
            extract(FURNACE, 1);
            blocks.insert(FURNACE, 0, TckBlockEntities.stack("minecraft:sand", 1));
        });
        steps.ticks(199);
        look(steps, "recipe.vanilla.almost", FURNACE);
        steps.ticks(1);
        look(steps, "recipe.vanilla.finished", FURNACE);
        steps.then(() -> extract(FURNACE, 1));
    }

    private void crushing(TckSteps steps) {
        steps.then(() -> {
            blocks.place(CRUSHER, "crusher");
            wand.ask("charge", CRUSHER, "10000");
            blocks.insert(CRUSHER, 0, TckBlockEntities.stack("minecraft:cobblestone", 3));
        });
        // 1 回に 64 個できるので、2 回で両方の枠が埋まる
        steps.ticks(30);
        look(steps, "recipe.blocked", CRUSHER);
        steps.then(() -> extract(CRUSHER, 3));
        steps.ticks(4);
        look(steps, "recipe.resumed", CRUSHER);

        steps.then(() -> {
            blocks.place(CRUSHER, "chest");
            blocks.place(CRUSHER, "crusher");
            wand.ask("charge", CRUSHER, "10000");
            blocks.insert(CRUSHER, 0, TckBlockEntities.stack("minecraft:dirt", 3));
            blocks.insert(CRUSHER, 1, TckBlockEntities.stack("minecraft:sand", 1));
        });
        // 素材の種類が多いレシピが先
        steps.ticks(4);
        look(steps, "recipe.order.ingredients", CRUSHER);
        // 残った土には 2 つのレシピが合い、ID の順で先のものになる
        steps.ticks(4);
        look(steps, "recipe.order.id", CRUSHER);

        // 1.12.2 の鉱石辞書は、板材をまとめて 1 つで登録している。その中の、メタデータ値が 0 でないもの
        steps.then(() -> {
            extract(CRUSHER, 2);
            blocks.insert(CRUSHER, 0, TckBlockEntities.stack("minecraft:birch_planks", 1));
        });
        steps.ticks(4);
        look(steps, "recipe.tag.variant", CRUSHER);

        steps.then(() -> {
            blocks.place(CRUSHER, "chest");
            blocks.place(CRUSHER, "crusher");
            wand.ask("charge", CRUSHER, "10000");
            blocks.insert(CRUSHER, 0, TckBlockEntities.stack("minecraft:gravel", 64));
            CrossForgeRuntime.get().seedRecipes(42);
        });
        steps.ticks(65);
        look(steps, "recipe.chance", CRUSHER);
    }

    /** ワールドのデータパックで、MOD のレシピを替え、足し、1 つは書き間違える。次に、タグの中身を替える。データパックの無い版では行わない。 */
    private void dataPack(TckSteps steps) {
        if (!TckMod.recipeDataPacks) {
            for (String step : List.of("warnings", "replaced", "added", "tag", "removed")) {
                steps.then(() -> seen.put("recipe.pack." + step, TckScreens.ifExists(false, "", "")));
            }
            return;
        }
        steps.then(() -> {
            recipe("iron", "\"ingredients\": [{\"item\": \"minecraft:iron_ore\"}], \"results\": [{\"item\": \"minecraft:iron_ingot\", \"count\": 5}], \"duration\": 3");
            recipe("stone", "\"ingredients\": [{\"item\": \"minecraft:stone\"}], \"results\": [{\"item\": \"minecraft:stick\"}], \"duration\": 3");
            recipe("broken", "\"ingredients\": [{\"item\": \"minecraft:sand\"}], \"results\": [], \"duration\": 3");
            int before = warnings();
            world.command("reload");
            seen.put("recipe.pack.warnings", TckScreens.ifExists(true, "1", String.valueOf(warnings() - before)));
            blocks.insert(FURNACE, 0, TckBlockEntities.stack("minecraft:iron_ore", 1));
        });
        steps.ticks(3);
        lookPack(steps, "replaced", "1:minecraft:iron_ingot x5 | progress=0 duration=3 recipe=tckmachines:iron | 4440 | tckmachines:electric_furnace[active=true,facing=north]");
        steps.then(() -> {
            extract(FURNACE, 1);
            blocks.insert(FURNACE, 0, TckBlockEntities.stack("minecraft:stone", 1));
        });
        steps.ticks(3);
        lookPack(steps, "added", "1:minecraft:stick x1 | progress=0 duration=3 recipe=tckmachines:stone | 4380 | tckmachines:electric_furnace[active=true,facing=north]");
        steps.then(() -> {
            extract(FURNACE, 1);
            delete(world.dataPacks().resolve("tck"));
            IRON_ORES.forEach(tag -> file("data/" + tag + ".json", "{\"replace\": true, \"values\": [\"minecraft:gold_ore\"]}"));
            world.command("reload");
            blocks.insert(FURNACE, 0, TckBlockEntities.stack("minecraft:gold_ore", 1));
        });
        steps.ticks(10);
        lookPack(steps, "tag", "1:minecraft:iron_ingot x2 | progress=0 duration=10 recipe=tckmachines:iron | 3880 | tckmachines:electric_furnace[active=true,facing=north]");
        steps.then(() -> {
            extract(FURNACE, 1);
            delete(world.dataPacks().resolve("tck"));
            world.command("reload");
            blocks.insert(FURNACE, 0, TckBlockEntities.stack("minecraft:iron_ore", 1));
        });
        steps.ticks(10);
        lookPack(steps, "removed", "1:minecraft:iron_ingot x2 | progress=0 duration=10 recipe=tckmachines:iron | 3380 | tckmachines:electric_furnace[active=true,facing=north]");
    }

    private void look(TckSteps steps, String name, BlockPosition pos) {
        steps.then(() -> seen.put(name, describe(pos)));
    }

    /** データパックの無い版とも、期待値を共有する。 */
    private void lookPack(TckSteps steps, String name, String expected) {
        steps.then(() -> seen.put("recipe.pack." + name, TckScreens.ifExists(true, expected, describe(FURNACE))));
    }

    /** 中身、進み、レシピ、残りのエネルギー、ブロックの状態。 */
    private String describe(BlockPosition pos) {
        return blocks.contents(pos) + " | " + wand.ask("get", pos, "progress", "duration", "recipe")
                + " | " + wand.ask("power", pos) + " | " + world.stateAt(pos);
    }

    private void extract(BlockPosition pos, int slot) {
        world.port(pos, Direction.UP).get().extract(slot, 64, true);
    }

    // ---- データパック

    private void recipe(String name, String body) {
        file("data/" + TckWand.MOD + "/crossforge2_recipe/" + name + ".json", "{\"type\": \"" + TckWand.MOD + ":electric_smelting\", " + body + "}");
    }

    private void file(String path, String content) {
        write(path, content);
        // どの版のゲームも受け付ける書き方
        write("pack.mcmeta", "{\"pack\": {\"description\": \"tck\", \"pack_format\": 10, \"supported_formats\": [10, 999], \"min_format\": 10, \"max_format\": 999}}");
    }

    private void write(String path, String content) {
        Path file = world.dataPacks().resolve("tck").resolve(path);
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, content.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void delete(Path folder) {
        try (Stream<Path> files = Files.walk(folder)) {
            for (Path file : files.sorted((a, b) -> b.compareTo(a)).toArray(Path[]::new)) {
                Files.delete(file);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** ログに出た、書き間違えたレシピの警告の数。 */
    private static int warnings() {
        // ログの文字コードは環境で違うので、ASCII の部分だけを見る
        try (Stream<String> lines = Files.lines(Path.of("logs/latest.log"), StandardCharsets.ISO_8859_1)) {
            return (int) lines.filter(line -> line.contains("[CF2401]") && line.contains(TckWand.MOD + "/crossforge2_recipe/broken.json")).count();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
