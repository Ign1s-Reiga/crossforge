package net.reiga7953.crossforge.generator;

import net.reiga7953.crossforge2.api.Target;

import java.util.List;
import java.util.Optional;

/**
 * ターゲットごとの生成規則の組み合わせ。ターゲットを足すときは {@link #ALL} に 1 件足し、
 * 既存の規則で表せない部分だけ {@link Generator} か {@link PlatformBuild.Toolchain} を新しく書く。
 * JDK の版はバージョンカタログの java-&lt;短い名前&gt; から取る。
 */
record TargetProfile(Target target, List<Generator> generators) {
    static final List<TargetProfile> ALL = List.of(
            new TargetProfile(Target.FORGE_1_19_2, List.of(
                    new PlatformBuild(new LegacyForge()),
                    new ForgeMod(43, 9, 10),
                    Lang.JSON,
                    new Models(false),
                    new Sounds(),
                    Recipes.FORGE_1_19)),
            new TargetProfile(Target.FORGE_1_19_4, List.of(
                    new PlatformBuild(new LegacyForge()),
                    new ForgeMod(45, 13, 12),
                    Lang.JSON,
                    new Models(false),
                    new Sounds(),
                    Recipes.FORGE_1_19)),
            new TargetProfile(Target.NEOFORGE_1_21_1, List.of(
                    new PlatformBuild(new ModDevGradle()),
                    new NeoForgeMod(),
                    Lang.JSON,
                    new Models(false),
                    new Sounds(),
                    Recipes.DATA_PACK_1_21)),
            new TargetProfile(Target.NEOFORGE_26_2, List.of(
                    new PlatformBuild(new ModDevGradle()),
                    new NeoForgeMod(),
                    Lang.JSON,
                    new Models(true),
                    new Sounds(),
                    Recipes.DATA_PACK)));

    static Optional<TargetProfile> find(String id) {
        return ALL.stream().filter(profile -> profile.target().id().equals(id)).findFirst();
    }
}
