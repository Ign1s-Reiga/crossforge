package net.reiga7953.crossforge.xref;

import net.reiga7953.crossforge.project.DiagnosticException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 実物のデータは再配布できないので、同じ形式の小さな模擬データで調べる。 */
class XrefTest {
    @TempDir
    Path folder;

    @BeforeEach
    void writeData() throws IOException {
        zip(MappingData.MCP_SRG, Map.of("joined.srg", utf8("""
                CL: a net/old/Stack
                CL: b net/old/Player
                CL: c net/old/SpecialStack
                CL: d net/old/Gone
                FD: a/a net/old/Stack/field_1_a
                MD: a/a (ILb;)V net/old/Stack/func_1_a (ILnet/old/Player;)V
                MD: a/b (Lb;)V net/old/Stack/func_2_b (Lnet/old/Player;)V
                MD: a/c ()V net/old/Stack/func_3_c ()V
                MD: a/d ()V net/old/Stack/func_4_d ()V
                MD: c/b (Lb;)V net/old/SpecialStack/func_2_b (Lnet/old/Player;)V
                """)));
        zip(MappingData.MCP_NAMES, Map.of(
                "methods.csv", utf8("searge,name,side,desc\nfunc_1_a,damage,2,\"a, b\"\nfunc_2_b,give,2,\nfunc_3_c,vanish,2,\nfunc_4_d,drop,2,\n"),
                "fields.csv", utf8("searge,name,side,desc\nfield_1_a,size,2,\n")));
        Files.writeString(MappingData.LEGACY_INTERMEDIARY.in(folder), """
                v1\tofficial\tintermediary
                CLASS\ta\tnet/minecraft/class_1
                CLASS\tb\tnet/minecraft/class_2
                CLASS\tc\tnet/minecraft/class_3
                CLASS\td\tnet/minecraft/class_0_4
                FIELD\ta\tI\ta\tfield_11
                METHOD\ta\t(ILb;)V\ta\tmethod_11
                METHOD\ta\t(Lb;)V\tb\tmethod_12
                METHOD\ta\t()V\tc\tmethod_0_13
                METHOD\ta\t()V\td\tmethod_14
                """);
        zip(MappingData.INTERMEDIARY, Map.of("mappings/mappings.tiny", utf8("""
                tiny\t2\t0\tofficial\tintermediary
                c\txa\tnet/minecraft/class_1
                \tf\tI\ta\tfield_11
                \tm\t(ILxb;[Ljava/lang/String;)V\ta\tmethod_11
                \tm\t(Lxb;)V\tb\tmethod_12
                \tm\t()V\tc\tmethod_14
                c\txb\tnet/minecraft/class_2
                c\txc\tnet/minecraft/class_3
                """)));
        Files.writeString(MappingData.OFFICIAL_NAMES.in(folder), """
                # comment
                net.modern.Stack -> xa:
                    int count -> a
                    12:15:void hurt(int,net.modern.Player,java.lang.String[]) -> a
                    16:16:void give(net.modern.Player) -> b
                    void drop() -> c
                net.modern.Player -> xb:
                net.modern.SpecialStack -> xc:
                """);
        ClassWriter stack = new ClassWriter(0);
        stack.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "net/modern/Stack", null, "java/lang/Object", null);
        stack.visitField(Opcodes.ACC_PRIVATE, "count", "I", null, null);
        stack.visitMethod(Opcodes.ACC_ABSTRACT, "hurt", "(ILnet/modern/Player;[Ljava/lang/String;)V", null, null);
        stack.visitMethod(Opcodes.ACC_ABSTRACT, "give", "(Lnet/modern/Player;)V", null, null);
        stack.visitEnd();
        zip(MappingData.CLIENT, Map.of("net/modern/Stack.class", stack.toByteArray(), "net/modern/Player.class", stack.toByteArray()));
    }

    private static byte[] utf8(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private void zip(MappingData data, Map<String, byte[]> entries) throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(data.in(folder)))) {
            for (Map.Entry<String, byte[]> entry : entries.entrySet()) {
                zip.putNextEntry(new ZipEntry(entry.getKey()));
                zip.write(entry.getValue());
            }
        }
    }

    private String describe(String query) throws IOException {
        return Xref.load(folder).describe(query);
    }

    @Test
    void reportsChangedSignatures() throws IOException {
        assertEquals("""
                1.12.2  MCP    net.old.Stack#damage(int, Player)
                        SRG    func_1_a
                26.2    候補   net.modern.Stack#hurt(int, Player, String[])
                        根拠   intermediary 同名（method_11） / シグネチャ不一致 / 26.2 に存在
                        信頼度 中。手動確認が必要
                """, describe("Stack#damage"));
    }

    @Test
    void translatesTypesBeforeComparingSignatures() throws IOException {
        assertTrue(describe("net.old.Stack#give").contains("信頼度 高"));
        assertTrue(describe("Stack#size").contains("net.modern.Stack#count"));
    }

    /** 上書きしたメソッドには intermediary が書かれていないので、同じ SRG 名の宣言から補う。 */
    @Test
    void followsOverriddenMethods() throws IOException {
        assertTrue(describe("SpecialStack#give").contains("net.modern.Stack#give(Player)"));
        assertEquals(2, describe("func_2_b").split("MCP").length - 1);
    }

    @Test
    void saysWhereTheChainEnds() throws IOException {
        assertTrue(describe("Stack#vanish").contains("候補   なし"));
        assertTrue(describe("Stack#vanish").contains("クラスは net.modern.Stack"));
        assertTrue(describe("Stack#drop").contains("26.2 に無い"));
        assertTrue(describe("Gone").contains("候補   なし"));
        assertTrue(describe("SpecialStack").contains("信頼度 低"));
        assertTrue(describe("Stack").contains("信頼度 高"));
    }

    @Test
    void reportsUnknownNamesAndMissingData() throws IOException {
        assertEquals("CF1601", assertThrows(DiagnosticException.class, () -> describe("Stack#no_such")).diagnostics().get(0).code());
        Files.delete(MappingData.CLIENT.in(folder));
        assertEquals("CF1602", assertThrows(DiagnosticException.class, () -> describe("Stack")).diagnostics().get(0).code());
    }

    @Test
    void refusesDownloadsWithUnexpectedContent() throws IOException {
        Path target = MappingData.CLIENT.in(folder);
        Files.delete(target);
        Path downloaded = Files.writeString(folder.resolve("download.part"), "tampered");
        assertEquals("CF1603", assertThrows(DiagnosticException.class, () -> MappingData.CLIENT.accept(downloaded, folder)).diagnostics().get(0).code());
        assertFalse(Files.exists(target));
    }
}
