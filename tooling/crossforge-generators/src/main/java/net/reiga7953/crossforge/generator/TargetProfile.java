package net.reiga7953.crossforge.generator;

import net.reiga7953.crossforge.api.Target;

import java.util.List;
import java.util.Optional;

/**
 * ターゲットごとの生成規則の組み合わせ。ターゲットを足すときは {@link #ALL} に 1 件足し、
 * 既存の規則で表せない部分だけ {@link Generator} か {@link PlatformBuild.Toolchain} を新しく書く。
 * JDK の版はバージョンカタログの java-&lt;短い名前&gt; から取る。
 */
record TargetProfile(Target target, List<Generator> generators) {
    static final List<TargetProfile> ALL = List.of(
            new TargetProfile(Target.FORGE_1_12_2, List.of(
                    new PlatformBuild(new RetroFuturaGradle()),
                    new ForgeMod("net.minecraftforge.fml", 3),
                    Lang.PROPERTIES,
                    new Models(false, false),
                    new Sounds(),
                    Recipes.FORGE_1_12)),
            new TargetProfile(Target.of("neoforge", "1.21.1"), List.of(
                    new PlatformBuild(new ModDevGradle()),
                    new NeoForgeMod(),
                    Lang.JSON,
                    new Models(true, false),
                    new Sounds(),
                    Recipes.DATA_PACK_1_21)),
            new TargetProfile(Target.NEOFORGE_26_2, List.of(
                    new PlatformBuild(new ModDevGradle()),
                    new NeoForgeMod(),
                    Lang.JSON,
                    new Models(true, true),
                    new Sounds(),
                    Recipes.DATA_PACK)));

    static Optional<TargetProfile> find(String id) {
        return ALL.stream().filter(profile -> profile.target().id().equals(id)).findFirst();
    }
}
