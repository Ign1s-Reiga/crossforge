package net.reiga7953.crossforge.capability;

import net.reiga7953.crossforge2.api.CapabilityStatus;
import net.reiga7953.crossforge2.api.Target;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CapabilityDbTest {
    private static final String VERSION = System.getProperty("api.version");

    private final CapabilityDb db = CapabilityDb.load(VERSION).orElseThrow();

    @Test
    void readsStatusAndNotes() {
        CapabilityDb.Entry consume = db.find("item.use.consume", Target.NEOFORGE_26_2.id());
        assertEquals(CapabilityStatus.NATIVE, consume.status());
        assertEquals(0, consume.notes().size());
    }

    /** API 2 の機能は、すべてのターゲットで使える。列の書き忘れも unsupported になるので、ここで見つかる。 */
    @Test
    void everyRowIsUsableOnEveryTarget() {
        assertEquals(Set.of("forge-1.19.2", "forge-1.19.4", "neoforge-1.21.1", Target.NEOFORGE_26_2.id()), db.targets());
        for (String capability : db.capabilities()) {
            assertFalse(db.description(capability).isEmpty(), capability);
            for (String target : db.targets()) {
                CapabilityDb.Entry entry = db.find(capability, target);
                assertTrue(entry.status().isUsable(), capability + " / " + target);
                // CF1202 と公開用の文書は、差の内容を表示する
                assertEquals(entry.status() == CapabilityStatus.LIMITED, !entry.notes().isEmpty(), capability + " / " + target);
            }
        }
    }

    @Test
    void publishedMatrixIsUpToDate() throws IOException {
        assertEquals(CapabilityDocument.write(VERSION, db), Files.readString(Path.of(System.getProperty("matrix"))),
                "./gradlew :crossforge-capability-db:writeMatrix で作り直します");
    }

    @Test
    void unknownNamesAreUnsupported() {
        assertEquals(CapabilityStatus.UNSUPPORTED, db.find("no.such", Target.NEOFORGE_26_2.id()).status());
        assertEquals(CapabilityStatus.UNSUPPORTED, db.find("item.use", "forge-1.12.2").status());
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
