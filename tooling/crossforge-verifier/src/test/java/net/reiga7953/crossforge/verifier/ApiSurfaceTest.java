package net.reiga7953.crossforge.verifier;

import net.reiga7953.crossforge.capability.CapabilityDb;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.lang.invoke.MethodType;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;
import java.util.jar.JarFile;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 公開 API の形が、api/api-&lt;版&gt;.txt に記録したものから変わっていないかを調べる（設計書 17 章）。
 * 固定した版のファイルは書き換えない。機能を足すときは、新しい版のファイルを作る。
 */
class ApiSurfaceTest {
    private static final Path FOLDER = Path.of(System.getProperty("api.folder"));
    private static final String VERSION = System.getProperty("api.version");
    private static final List<Class<?>> TYPES = types();

    private static List<Class<?>> types() {
        List<Class<?>> types = new ArrayList<>();
        for (String path : System.getProperty("api.jars").split(File.pathSeparator)) {
            try (JarFile jar = new JarFile(path)) {
                for (String name : jar.stream().map(Object::toString).filter(entry -> entry.endsWith(".class")).toList()) {
                    Class<?> type = Class.forName(name.substring(0, name.length() - ".class".length()).replace('/', '.'));
                    if (Modifier.isPublic(type.getModifiers())) {
                        types.add(type);
                    }
                }
            } catch (IOException | ClassNotFoundException e) {
                throw new IllegalStateException(path, e);
            }
        }
        return types;
    }

    /** 公開している型とメンバーを 1 行ずつ書き出す。 */
    private static TreeSet<String> surface() {
        TreeSet<String> lines = new TreeSet<>();
        ApiRequirements requirements = new ApiRequirements();
        for (Class<?> type : TYPES) {
            String owner = type.getName().replace('.', '/');
            lines.add(type.toGenericString() + Stream.of(type.getGenericInterfaces()).map(parent -> " : " + parent).collect(Collectors.joining()));
            for (Method method : publicMethods(type)) {
                lines.add(method.toGenericString() + requires(requirements.find(owner, method.getName(),
                        MethodType.methodType(method.getReturnType(), method.getParameterTypes()).toMethodDescriptorString())));
            }
            for (Constructor<?> constructor : type.getConstructors()) {
                lines.add(constructor.toGenericString());
            }
            for (Field field : publicFields(type)) {
                lines.add(field.toGenericString() + requires(requirements.find(owner, field.getName(), field.getType().descriptorString())));
            }
        }
        return lines;
    }

    private static String requires(String capability) {
        return capability == null ? "" : " @Requires(" + capability + ")";
    }

    private static List<Method> publicMethods(Class<?> type) {
        return Stream.of(type.getDeclaredMethods()).filter(method -> Modifier.isPublic(method.getModifiers()) && !method.isSynthetic()).toList();
    }

    private static List<Field> publicFields(Class<?> type) {
        return Stream.of(type.getDeclaredFields()).filter(field -> Modifier.isPublic(field.getModifiers())).toList();
    }

    @Test
    void matchesTheRecordedSurface() throws IOException {
        TreeSet<String> actual = surface();
        Path dump = Files.writeString(Files.createDirectories(Path.of("build/api")).resolve("api-" + VERSION + ".txt"), String.join("\n", actual) + "\n");
        try (DirectoryStream<Path> recorded = Files.newDirectoryStream(FOLDER, "api-*.txt")) {
            for (Path file : recorded) {
                TreeSet<String> missing = new TreeSet<>(Files.readAllLines(file));
                missing.removeAll(actual);
                assertEquals(new TreeSet<>(), missing, file.getFileName() + " で約束した API が、無くなったか変わっています");
            }
        }
        assertEquals(new TreeSet<>(Files.readAllLines(FOLDER.resolve("api-" + VERSION + ".txt"))), actual,
                "API が増えています。意図したものなら、新しい版として " + dump.toAbsolutePath() + " を api/ に置きます");
    }

    /** 公開型は interface、record、final なクラス、enum だけ。シグネチャには Java と CrossForge の型だけを出す（設計書 7 章、24 章）。 */
    @Test
    void followsTheDesignRules() {
        for (Class<?> type : TYPES) {
            assertTrue(type.isInterface() || type.isEnum() || Modifier.isFinal(type.getModifiers()), type + " は継承できてしまいます");
            // record のコンストラクタは値を検査する。それ以外の型は、作成を static メソッドに限る
            assertTrue(type.isRecord() || type.getConstructors().length == 0, type + " にコンストラクタがあります。作成は static メソッドにします");
            publicMethods(type).forEach(method -> Stream.concat(Stream.of(method.getReturnType()), Arrays.stream(method.getParameterTypes()))
                    .forEach(used -> assertAllowed(used, method)));
            publicFields(type).forEach(field -> {
                assertAllowed(field.getType(), field);
                assertTrue(Modifier.isFinal(field.getModifiers()), field.toString());
            });
        }
    }

    private static void assertAllowed(Class<?> used, Object member) {
        Class<?> element = used.isArray() ? used.getComponentType() : used;
        assertTrue(element.isPrimitive() || element.getName().startsWith("java.") || TYPES.contains(element), member + " に " + used + " が出ています");
    }

    /** API が要求する Capability が表に無いと、どのターゲットでもビルドできない。 */
    @Test
    void requiredCapabilitiesAreInTheMatrix() {
        CapabilityDb db = CapabilityDb.load(VERSION).orElseThrow();
        for (String line : surface()) {
            int start = line.indexOf(" @Requires(");
            if (start >= 0) {
                String capability = line.substring(start + " @Requires(".length(), line.length() - 1);
                assertTrue(db.capabilities().contains(capability), line);
            }
        }
    }
}
