package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.ModInitializer;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.runtime.FakeGame.FakeBlock;
import net.reiga7953.crossforge2.spi.AmountPort;
import net.reiga7953.crossforge2.spi.RecipeFile;
import net.reiga7953.crossforge2.spi.SlotPort;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** mods/ の MOD を、同梱のレシピのまま、偽のゲームで動かす。cf: の名前は、minecraft: に替えるだけにする。 */
final class ModGame {
    final FakeGame game = new FakeGame();
    final CrossForgeRuntime runtime = new CrossForgeRuntime(game, true);
    private final String mod;
    private int placed;

    /**
     * 機械のレシピは、システムプロパティ recipes のフォルダから読む。values もあれば、値の表も読む。総称は、同じ名前のアイテム 1 つとみなす。
     *
     * @param extra 足すレシピの JSON。同梱のものだけでは試せない動きのため
     */
    ModGame(String mod, ModInitializer initializer, String... extra) {
        this.mod = mod;
        runtime.initialize(mod, "2.0", initializer);
        List<RecipeFile> recipes = new ArrayList<>();
        try (Stream<Path> files = Files.list(Path.of(System.getProperty("recipes")))) {
            for (Path file : files.sorted().toList()) {
                String text = Files.readString(file);
                if (!text.contains("\"crossforge:")) {
                    recipes.add(new RecipeFile(Id.of(mod, file.getFileName().toString().replace(".json", "")), true,
                            text.replace("\"cf:", "\"minecraft:").getBytes(StandardCharsets.UTF_8)));
                }
            }
            if (System.getProperty("values") != null) {
                try (Stream<Path> tables = Files.list(Path.of(System.getProperty("values")))) {
                    for (Path file : tables.toList()) {
                        recipes.add(new RecipeFile(Id.of(mod, "values/" + file.getFileName().toString().replace(".json", "")), true,
                                table(Files.readString(file)).getBytes(StandardCharsets.UTF_8)));
                    }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        for (String json : extra) {
            recipes.add(new RecipeFile(Id.of(mod, "extra_" + recipes.size()), true, json.getBytes(StandardCharsets.UTF_8)));
        }
        runtime.reloadRecipes(recipes);
        if (recipes.isEmpty() || !game.warnings.isEmpty()) {
            throw new IllegalStateException(recipes.size() + " 個のレシピ: " + game.warnings);
        }
    }

    /** 生成器が書く形にする。 */
    private static String table(String written) {
        String table = Pattern.compile("\"item\": (\\[[^]]*]|\"[^\"]*\")").matcher(written).replaceAll(item -> {
            List<String> ids = Pattern.compile("cf:[^\"]+").matcher(item.group(1)).results().map(MatchResult::group).toList();
            return ids.stream().map(id -> "{\"item\": \"" + id.replace("cf:", "minecraft:") + "\"}")
                    .collect(Collectors.joining(", ", "\"name\": \"" + ids.get(0) + "\", \"any\": [", "]"));
        });
        return table.replace("\"living\": \"", "\"name\": \"").replaceFirst("\\{", "{\"type\": \"crossforge2:values\", ");
    }

    /** ほかのものから離して置く。 */
    FakeBlock place(String name) {
        return game.place(game.registered.get(Id.of(mod, name)), BlockPosition.of(100 * placed++, 0, 0));
    }

    static void tick(FakeBlock block, int times) {
        for (int i = 0; i < times; i++) {
            block.core.serverTick();
        }
    }

    static CrossItemStack stack(String id, int count) {
        return new FakeGame.Stack(Id.parse(id), count, "");
    }

    static AmountPort energy(FakeBlock block) {
        return block.core.energyPort(Direction.UP).orElseThrow();
    }

    static SlotPort items(FakeBlock block) {
        return block.core.itemPort(Direction.UP).orElseThrow();
    }

    /** 保存の形のまま、データを書き換える。value は Long か String。 */
    static FakeBlock with(FakeBlock block, String name, Object value) {
        FakeGame.Save save = new FakeGame.Save();
        block.core.save(save.writer());
        ((FakeGame.Save) save.values.get("data")).with(name, value);
        block.core.load(save);
        return block;
    }
}
