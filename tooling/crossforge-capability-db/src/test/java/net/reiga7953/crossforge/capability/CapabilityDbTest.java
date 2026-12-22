package net.reiga7953.crossforge.capability;

import net.reiga7953.crossforge.api.CapabilityStatus;
import net.reiga7953.crossforge.api.Target;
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
        CapabilityDb.Entry consume = db.find("item.use.consume", "forge-1.12.2");
        assertEquals(CapabilityStatus.LIMITED, consume.status());
        assertEquals(1, consume.notes().size());
    }

    /** 使えないターゲットがあってよいのは modern.* だけ。列の書き忘れも unsupported になるので、ここで見つかる。 */
    @Test
    void everyRowIsUsableOnEveryTarget() {
        assertEquals(Set.of(Target.FORGE_1_12_2.id(), "neoforge-1.21.1", Target.NEOFORGE_26_2.id()), db.targets());
        for (String capability : db.capabilities()) {
            assertFalse(db.description(capability).isEmpty(), capability);
            for (String target : db.targets()) {
                CapabilityDb.Entry entry = db.find(capability, target);
                assertTrue(entry.status().isUsable() || capability.startsWith("modern."), capability + " / " + target);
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
        assertEquals(CapabilityStatus.UNSUPPORTED, db.find("no.such", "forge-1.12.2").status());
        assertEquals(CapabilityStatus.UNSUPPORTED, db.find("item.use", "forge-1.7.10").status());
        assertTrue(CapabilityDb.load("9.9").isEmpty());
        assertTrue(CapabilityDb.load("1.99").isEmpty());
    }

    /** 古い API を使う MOD には、あとから増えた機能を見せない。新しい版には、古い版の機能もすべてある。 */
    @Test
    void laterVersionsOnlyAddCapabilities() {
        CapabilityDb first = CapabilityDb.load("1.0").orElseThrow();
        assertFalse(first.capabilities().contains("networking.message"));
        assertTrue(CapabilityDb.load("1.1").orElseThrow().capabilities().containsAll(first.capabilities()));
    }
}
