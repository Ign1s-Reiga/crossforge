package net.reiga7953.crossforge.generator;

import net.reiga7953.crossforge.project.Targets;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * ターゲットごとの生成規則の組み合わせ。gradle/targets.toml の規則の値から組み立てる。
 * 既存の値で表せないターゲットを足すときだけ、値と {@link Generator} か {@link PlatformBuild.Toolchain} を新しく書く。
 */
record TargetProfile(String target, List<Generator> generators) {
    static final List<TargetProfile> ALL = Targets.ids().stream().map(TargetProfile::of).toList();

    static Optional<TargetProfile> find(String id) {
        return ALL.stream().filter(profile -> profile.target().equals(id)).findFirst();
    }

    private static TargetProfile of(String target) {
        return new TargetProfile(target, List.of(
                new PlatformBuild(toolchain(target)),
                metadata(target),
                Lang.valueOf(name("lang", target)),
                new Models((boolean) Targets.rule("item-definitions", target), (boolean) Targets.rule("model-render-type", target)),
                new BlockStates((boolean) Targets.rule("flattened-blockstates", target)),
                new Sounds(),
                new Ores(),
                new Values(),
                new EntityModels(),
                spawns(target),
                Recipes.valueOf(name("recipe", target))));
    }

    private static Generator spawns(String target) {
        String format = Targets.rule("biome-modifier", target).toString();
        // JSON を書かない 1.12.2 には、タグも無い
        return new Spawns(format, Targets.rule("platform", target).toString(), format.equals("none") ? "" : Targets.rule("tag-namespace", target).toString());
    }

    /** 規則の値を定数の名前の形にしたもの。例: "forge-1.12" は FORGE_1_12 */
    private static String name(String rule, String target) {
        return Targets.rule(rule, target).toString().toUpperCase(Locale.ROOT).replaceAll("[-.]", "_");
    }

    private static PlatformBuild.Toolchain toolchain(String target) {
        String value = Targets.rule("toolchain", target).toString();
        return switch (value) {
            case "moddev" -> new ModDevGradle();
            case "moddev-legacy" -> new LegacyForge();
            case "neogradle" -> new NeoGradle();
            case "forgegradle" -> new ForgeGradle((boolean) Targets.rule("reobf", target), Targets.rule("mappings", target).toString(),
                    (boolean) Targets.rule("game-jopt-simple", target), (boolean) Targets.rule("export-launcher", target));
            default -> throw new IllegalStateException("targets.toml の rules.toolchain の値が違います: " + value);
        };
    }

    private static Generator metadata(String target) {
        String value = Targets.rule("metadata", target).toString();
        return switch (value) {
            case "mcmod" -> new OldForgeMod((long) Targets.rule("pack-format.resource", target));
            // FML の版は、Forge の版の先頭の数字
            case "mods" -> new ForgeMod(Targets.version(target).split("\\.")[0],
                    (long) Targets.rule("pack-format.resource", target), (long) Targets.rule("pack-format.data", target));
            case "neoforge-mods" -> new NeoForgeMod("neoforge.mods.toml", "type = \"required\"");
            case "neoforge-old-mods" -> new NeoForgeMod("mods.toml", "type = \"required\"");
            case "neoforge-mandatory-mods" -> gen -> {
                new NeoForgeMod("mods.toml", "mandatory = true").generate(gen);
                // この形の版は、pack.mcmeta の無い JAR のリソースとデータを読まない
                OldForgeMod.packMcmeta(gen, (long) Targets.rule("pack-format.resource", target));
            };
            default -> throw new IllegalStateException("targets.toml の rules.metadata の値が違います: " + value);
        };
    }
}
