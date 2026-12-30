package net.reiga7953.crossforge.verifier;

import net.reiga7953.crossforge.project.Diagnostic;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.ToolProvider;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DowngradeCheckTest {
    @TempDir
    Path folder;

    /** パッケージ sample の 1 ファイルを Java 17 向けにコンパイルする。 */
    private Path compile(String output, String name, String source, String classpath) throws IOException {
        Path file = Files.createDirectories(folder.resolve(output + "-src/sample")).resolve(name + ".java");
        Files.writeString(file, "package sample;\n" + source);
        Path classes = Files.createDirectories(folder.resolve(output));
        List<String> options = List.of("--release", "17", "-encoding", "UTF-8", "-proc:none", "-d", classes.toString(), "-cp",
                classpath, file.toString());
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, options.toArray(String[]::new)));
        return classes;
    }

    private Path compile(String output, String name, String source) throws IOException {
        return compile(output, name, source, "");
    }

    private static List<String> summary(List<Diagnostic> diagnostics) {
        return diagnostics.stream().map(d -> d.code() + " " + d.location() + " " + d.message().replaceFirst(" が、.*", "")).toList();
    }

    private static List<String> references(Path classes, int java, Path... libraries) throws IOException {
        return summary(DowngradeCheck.checkReferences(classes, java, List.of(libraries), "src"));
    }

    @Test
    void findsWhatTheOldJavaLacks() throws IOException {
        Path classes = compile("missing", "Missing", """
                import java.nio.IntBuffer;
                class Missing {
                    Object field() {
                        return Character.UnicodeBlock.ADLAM;
                    }
                    void method(IntBuffer buffer) {
                        buffer.put(0, buffer, 0, 1);
                    }
                    void type() {
                        java.io.ObjectInputFilter.Config.getSerialFilter();
                    }
                    java.util.function.Supplier<Object> reference() {
                        return ProcessHandle::current;
                    }
                    Object literal() {
                        return Record[].class;
                    }
                }
                """);
        assertEquals(List.of(
                "CF1503 src/sample/Missing.java:5 フィールド java.lang.Character$UnicodeBlock.ADLAM（型は java.lang.Character$UnicodeBlock）",
                "CF1503 src/sample/Missing.java:8 メソッド java.nio.IntBuffer.put(int, java.nio.IntBuffer, int, int)（戻り値は java.nio.IntBuffer）",
                "CF1503 src/sample/Missing.java:11 クラス java.io.ObjectInputFilter$Config",
                "CF1503 src/sample/Missing.java:14 クラス java.lang.ProcessHandle",
                "CF1503 src/sample/Missing.java:17 クラス java.lang.Record"), references(classes, 8));
        assertEquals(List.of(), references(classes, 17));
    }

    @Test
    void acceptsInheritedAndSpecialMembers() throws IOException {
        Path classes = compile("fine", "Fine", """
                import java.lang.invoke.MethodHandle;
                import java.util.ArrayList;
                import java.util.function.Function;
                interface Named { String NAME = "x"; default String named() { return NAME; } }
                @Deprecated
                class Fine extends ArrayList<String> implements Named {
                    enum Kind { A, B }
                    Object inherited(StringBuilder text, Named named, java.util.concurrent.ConcurrentMap<String, String> map) {
                        text.setLength(0);
                        named.hashCode();
                        map.getOrDefault("a", "b");
                        this.modCount++;
                        return named().concat(iterator().next());
                    }
                    Object arrays(int[] numbers, Kind kind) {
                        String[][] names = new String[1][2];
                        switch (kind) { case A: return names.clone(); default: return numbers.clone(); }
                    }
                    int polymorphic(MethodHandle handle) throws Throwable {
                        return (int) handle.invokeExact("a", 1L);
                    }
                    int unsafe(sun.misc.Unsafe unsafe) {
                        return unsafe.pageSize();
                    }
                    Function<String, Integer> lambda() {
                        return String::length;
                    }
                }
                """);
        assertEquals(List.of(), references(classes, 8));
    }

    @Test
    void looksInTheLibraries() throws IOException {
        Path library = compile("library", "Base", "public class Base { protected int value; public static class Nested { } }");
        Path classes = compile("mod", "Child", """
                class Child extends Base {
                    Object nested = new Nested();
                    int read() {
                        return value;
                    }
                }
                """, library.toString());
        assertEquals(List.of(), references(classes, 8, jar(library)));
        List<String> missing = references(classes, 8);
        assertTrue(missing.contains("CF1503 src/sample/Child.java:3 クラス sample.Base$Nested"), missing.toString());
        assertTrue(missing.contains("CF1503 src/sample/Child.java:5 フィールド sample.Child.value（型は int） か、その親の sample.Base"), missing.toString());
        // CLI のクラスパスにあるクラスを、Java の API とみなさない
        Path tool = compile("tool", "Tool", "class Tool { Object asm = org.objectweb.asm.Type.INT_TYPE; }", System.getProperty("java.class.path"));
        assertEquals("CF1503 src/sample/Tool.java:2 クラス org.objectweb.asm.Type", references(tool, 8).get(0));
    }

    private Path jar(Path classes) throws IOException {
        Path jar = folder.resolve("classes.jar");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(jar)); Stream<Path> files = Files.walk(classes)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                String name = classes.relativize(file).toString().replace('\\', '/');
                for (String prefix : List.of("", "META-INF/versions/21/")) {
                    zip.putNextEntry(new ZipEntry(prefix + name));
                    zip.write(Files.readAllBytes(file));
                }
            }
        }
        return jar;
    }

    @Test
    void readsNothingOutsideTheFolder() throws IOException {
        Path classes = compile("inside", "Inside", "class Inside { }");
        Path outside = folder.resolve("Outside.class");
        Files.copy(classes.resolve("sample/Inside.class"), outside);
        try (ClassFiles files = new ClassFiles(List.of(classes))) {
            assertNotNull(files.find("sample/Inside"));
            assertNull(files.find("../Outside"));
            assertNull(files.find(outside.toAbsolutePath().toString().replaceFirst("\\.class$", "")));
        }
    }

    @Test
    void stopsWhenTheListCannotBeRead() throws IOException {
        List<Diagnostic> diagnostics = DowngradeCheck.checkReferences(folder, 5, List.of(), "src");
        assertEquals(List.of("CF1505"), diagnostics.stream().map(Diagnostic::code).toList());
    }

    @Test
    void findsNarrowRecordsWithoutTheirOwnToString() throws IOException {
        Path classes = compile("records", "Records", """
                class Records {
                    record Bytes(int a, byte b, short c) { }
                    record Written(byte a) {
                        @Override
                        public String toString() {
                            return "Written";
                        }
                    }
                    record Wide(int a, char b, byte[] c) { }
                }
                """);
        List<Diagnostic> diagnostics = DowngradeCheck.checkRecords(classes, "src");
        assertEquals(1, diagnostics.size(), diagnostics.toString());
        assertEquals("CF1102", diagnostics.get(0).code());
        assertEquals("src/sample/Records.java:3", diagnostics.get(0).location());
        assertTrue(diagnostics.get(0).message().contains("sample.Records$Bytes") && diagnostics.get(0).message().endsWith("b、c"), diagnostics.toString());
    }

    @Test
    void findsClassFilesThatAreTooNew() throws IOException {
        Path jar = jar(compile("version", "Version", "class Version { }"));
        assertEquals(List.of(), DowngradeCheck.checkVersions(jar, 17));
        List<Diagnostic> diagnostics = DowngradeCheck.checkVersions(jar, 16);
        assertEquals(1, diagnostics.size(), diagnostics.toString());
        assertEquals("CF1504", diagnostics.get(0).code());
        assertTrue(diagnostics.get(0).message().contains("Version.class"), diagnostics.toString());
    }
}
