package net.reiga7953.crossforge.verifier;

import net.reiga7953.crossforge.api.ModContext;
import net.reiga7953.crossforge.api.ModInitializer;
import net.reiga7953.crossforge.api.Target;
import net.reiga7953.crossforge.api.event.ItemUseContext;
import net.reiga7953.crossforge.api.event.ItemUseHandler;
import net.reiga7953.crossforge.api.event.UseResult;
import net.reiga7953.crossforge.api.item.DataType;
import net.reiga7953.crossforge.api.registry.ItemDef;
import net.reiga7953.crossforge.api.registry.Registrar;
import net.reiga7953.crossforge.capability.CapabilityDb;
import net.reiga7953.crossforge.project.Diagnostic;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommonCodeTest {
    private static final List<String> TARGETS = List.of(Target.FORGE_1_12_2.id(), Target.NEOFORGE_26_2.id());

    @TempDir
    Path classes;

    /** 検査対象の見本。コンパイル済みのこのクラスを走査する。 */
    static final class Sample implements ModInitializer {
        @Override
        public void onInitialize(ModContext ctx) {
            Registrar r = ctx.module(Registrar.class);
            r.dataKey("uses", DataType.INT, 0);
            Function<String, Object> sound = r::sound;
            sound.apply("clang");
            ctx.capabilities().ifUsable("modern.data-attachment", () -> r.item("guarded", ItemDef.create()));
        }
    }

    static final class Consuming implements ItemUseHandler {
        @Override
        public UseResult use(ItemUseContext use) {
            return UseResult.CONSUME;
        }
    }

    /** 親クラスを通して ModInitializer を実装した入口。 */
    public static final class Entrypoint extends Base {
        public Entrypoint() {
        }
    }

    public abstract static class Base implements ModInitializer {
        @Override
        public void onInitialize(ModContext ctx) {
        }
    }

    public static final class NotAnEntrypoint {
        public NotAnEntrypoint(int argument) {
        }
    }

    static final class Reflective {
        // 「net.minecraft」に続きが無い文章は参照とみなさない
        static final String MESSAGE = "See net.minecraft for details";

        static Object evil() throws ClassNotFoundException {
            return Class.forName("net.minecraft.item.Item");
        }
    }

    private CommonCode scan(Class<?> type) throws IOException {
        copy(type);
        return CommonCode.scan(classes, "src/common/java");
    }

    private void copy(Class<?> type) throws IOException {
        String name = type.getName().replace('.', '/') + ".class";
        try (InputStream in = type.getResourceAsStream("/" + name)) {
            Files.createDirectories(classes.resolve(name).getParent());
            Files.write(classes.resolve(name), in.readAllBytes());
        }
    }

    @Test
    void collectsRequiredCapabilitiesWithLocations() throws IOException {
        CommonCode code = scan(Sample.class);
        assertEquals(Set.of("core.entrypoint", "itemdata.int", "registry.sound", "registry.item"), code.required().keySet());
        assertTrue(code.required().get("itemdata.int").matches("src/common/java/net/reiga7953/crossforge/verifier/CommonCodeTest\\.java:\\d+"),
                code.required().toString());
        assertTrue(code.guarded().contains("modern.data-attachment"));
        assertEquals(List.of(), code.diagnostics());
        CapabilityDb db = CapabilityDb.load("1.0").orElseThrow();
        assertEquals(List.of(), CapabilityCheck.check(db, TARGETS, code.required(), code.guarded()));
    }

    @Test
    void findsReflectionByName() throws IOException {
        List<Diagnostic> diagnostics = scan(Reflective.class).diagnostics();
        assertEquals(1, diagnostics.size(), diagnostics.toString());
        assertEquals("CF1101", diagnostics.get(0).code());
        assertTrue(diagnostics.get(0).message().contains("net.minecraft.item.Item"));
        assertTrue(diagnostics.get(0).location().matches(".*CommonCodeTest\\.java:\\d+"), diagnostics.toString());
    }

    @Test
    void warnsAboutKnownDifferencesUnlessTheModChecks() throws IOException {
        CommonCode code = scan(Consuming.class);
        CapabilityDb db = CapabilityDb.load("1.0").orElseThrow();
        List<Diagnostic> warnings = CapabilityCheck.check(db, TARGETS, code.required(), code.guarded());
        assertEquals(List.of("CF1202"), warnings.stream().map(Diagnostic::code).toList());
        assertTrue(warnings.get(0).message().contains("CONSUME"), warnings.toString());
        assertEquals(List.of(), CapabilityCheck.check(db, TARGETS, code.required(), Set.of("item.use.consume")));
    }

    @Test
    void checksTheEntrypoint() throws IOException {
        for (Class<?> type : List.of(Entrypoint.class, Base.class, NotAnEntrypoint.class)) {
            copy(type);
        }
        assertEquals(List.of(), EntrypointCheck.check(classes, Entrypoint.class.getName(), "x"));
        assertEquals(1, EntrypointCheck.check(classes, Base.class.getName(), "x").get(0).help().size());
        assertEquals(2, EntrypointCheck.check(classes, NotAnEntrypoint.class.getName(), "x").get(0).help().size());
        assertTrue(EntrypointCheck.check(classes, "com.example.Missing", "x").get(0).message().contains("ありません"));
    }

    @Test
    void comparesCapabilitiesPerTarget() {
        CapabilityDb db = CapabilityDb.load("1.0").orElseThrow();
        Map<String, String> required = Map.of("modern.data-attachment", "A.java:1");
        List<Diagnostic> errors = CapabilityCheck.check(db, TARGETS, required, Set.of());
        assertEquals(1, errors.size());
        assertEquals("CF1201", errors.get(0).code());
        assertTrue(errors.get(0).message().contains("forge-1.12.2"));
        assertEquals(List.of(), CapabilityCheck.check(db, TARGETS, required, Set.of("modern.data-attachment")));
        assertEquals("CF1202", CapabilityCheck.check(db, TARGETS, Map.of("content.blockstate", "x"), Set.of()).get(0).code());
        // 表に無い名前は、書き忘れとしてどのターゲットでも止める
        assertEquals(2, CapabilityCheck.check(db, TARGETS, Map.of("no.such", "x"), Set.of()).size());
    }

    @Test
    void comparesJarWithItsSources() throws IOException {
        Path content = Files.createDirectories(classes.resolve("content"));
        Files.writeString(content.resolve("same.txt"), "same");
        Files.writeString(content.resolve("changed.txt"), "before");
        Files.writeString(content.resolve("missing.txt"), "");
        Path jar = classes.resolve("mod.jar");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(jar))) {
            for (String[] entry : new String[][] {{"same.txt", "same"}, {"changed.txt", "after"}}) {
                zip.putNextEntry(new ZipEntry(entry[0]));
                zip.write(entry[1].getBytes());
            }
        }
        List<Diagnostic> diagnostics = ArtifactCheck.check(jar, content);
        assertEquals(2, diagnostics.size(), diagnostics.toString());
        assertTrue(diagnostics.stream().noneMatch(d -> d.message().contains("same.txt")));
    }
}
