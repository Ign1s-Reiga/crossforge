package net.reiga7953.crossforge.capability;

import net.reiga7953.crossforge.project.Targets;
import net.reiga7953.crossforge2.api.CapabilityStatus;
import net.reiga7953.crossforge2.api.Target;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CapabilityDbTest {
    private static final String VERSION = System.getProperty("api.version");

    private final CapabilityDb db = CapabilityDb.load(VERSION).orElseThrow();

    @Test
    void readsStatusAndNotes() {
        CapabilityDb.Entry consume = db.find("item.use.consume", Target.NEOFORGE_26_2.id());
        assertEquals(CapabilityStatus.NATIVE, consume.status());
        assertEquals(0, consume.notes().size());
        consume = db.find("item.use.consume", "forge-1.12.2");
        assertEquals(CapabilityStatus.LIMITED, consume.status());
        assertEquals(1, consume.notes().size());
    }

    /** API 2 の機能は、すべてのターゲットで使える。例外は、データパックの無い 1.12.2 で、データパックを使うものだけ。 */
    @Test
    void everyRowIsUsableOnEveryTarget() {
        for (String capability : db.capabilities()) {
            assertFalse(db.description(capability).isEmpty(), capability);
            for (String target : Targets.ids()) {
                CapabilityDb.Entry entry = db.find(capability, target);
                boolean missing = capability.equals("recipe.machine.datapack") && target.equals("forge-1.12.2")
                        // 1.15 の Forge は、生き物を登録するとクライアントが起動しない
                        || capability.startsWith("mob.") && target.equals("forge-1.15");
                assertEquals(!missing, entry.status().isUsable(), capability + " / " + target);
                // CF1202 と公開用の文書は、差の内容を表示する
                assertEquals(entry.status() == CapabilityStatus.LIMITED, !entry.notes().isEmpty(), capability + " / " + target);
            }
        }
    }

    /** 書き忘れを unsupported とみなすと、気付けない。api-0.0.toml は、いまの 1 つのターゲットを書いていない。 */
    @Test
    void rejectsRowsThatMissATarget() {
        String message = assertThrows(IllegalStateException.class, () -> CapabilityDb.load("0.0")).getMessage();
        assertTrue(message.contains("test.missing") && message.contains("forge-26.4.1"), message);
    }

    @Test
    void publishedMatrixIsUpToDate() throws IOException {
        assertEquals(CapabilityDocument.write(VERSION, db), Files.readString(Path.of(System.getProperty("matrix"))),
                "./gradlew :crossforge-capability-db:writeMatrix で作り直します");
    }

    @Test
    void unknownNamesAreUnsupported() {
        assertEquals(CapabilityStatus.UNSUPPORTED, db.find("no.such", Target.NEOFORGE_26_2.id()).status());
        assertEquals(CapabilityStatus.UNSUPPORTED, db.find("item.use", "forge-1.7.10").status());
        assertTrue(CapabilityDb.load("9.9").isEmpty());
        assertTrue(CapabilityDb.load("1.99").isEmpty());
    }

    /** API 1 の表は、1.x の系列にだけある。API 2 の CLI は API 1 の MOD をビルドしない。 */
    @Test
    void holdsOnlyTheCurrentGeneration() {
        assertTrue(CapabilityDb.load("2.0").orElseThrow().capabilities().contains("networking.message"));
        assertTrue(CapabilityDb.load("1.0").isEmpty());
        assertTrue(CapabilityDb.load("1.1").isEmpty());
    }
}
