package net.reiga7953.crossforge.generator;

import net.reiga7953.crossforge.project.Diagnostic;
import net.reiga7953.crossforge.project.DiagnosticException;
import net.reiga7953.crossforge.project.ModProject;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * IntelliJ IDEA で開く集約ビルドと実行構成（設計書 11 章）。
 * MOD のフォルダ直下に書くため、ユーザーのファイルは上書きしない。
 */
final class IdeProject {
    private static final String MARKER = "// crossforge が生成したファイル。手で編集しない";

    private IdeProject() {
    }

    static void generate(ModProject project, GeneratedFiles files) throws IOException {
        Path settings = project.root().resolve("settings.gradle.kts");
        // 利用者のファイルは UTF-8 とは限らない。先頭の目印を比べるだけなので、読めない文字は置き換えて読む
        if (Files.exists(settings) && !new String(Files.readAllBytes(settings), StandardCharsets.UTF_8).startsWith(MARKER)) {
            throw new DiagnosticException(Diagnostic.error("CF1005", "settings.gradle.kts がすでにあるため、集約ビルドを生成できません",
                    settings.toString(), "crossforge が生成したものでないファイルは上書きしません"));
        }
        StringBuilder text = new StringBuilder(MARKER).append("\nrootProject.name = \"").append(project.id())
                .append("\"\n\nincludeBuild(\".crossforge/common\")\n");
        for (String target : project.targets().keySet()) {
            text.append("includeBuild(\".crossforge/targets/").append(target).append("\")\n");
            for (String side : new String[] {"Client", "Server"}) {
                files.write(".idea/runConfigurations/crossforge_" + target.replaceAll("[-.]", "_") + "_" + side + ".xml",
                        Templates.fill("""
                                <component name="ProjectRunConfigurationManager">
                                  <configuration default="false" name="{{target}} {{side}}" type="GradleRunConfiguration" factoryName="Gradle">
                                    <ExternalSystemSettings>
                                      <option name="externalProjectPath" value="$PROJECT_DIR$/.crossforge/targets/{{target}}" />
                                      <option name="externalSystemIdString" value="GRADLE" />
                                      <option name="taskNames">
                                        <list>
                                          <option value="run{{side}}" />
                                        </list>
                                      </option>
                                    </ExternalSystemSettings>
                                    <method v="2" />
                                  </configuration>
                                </component>
                                """, "target", target, "side", side));
            }
        }
        files.write("settings.gradle.kts", text.toString());
    }
}
