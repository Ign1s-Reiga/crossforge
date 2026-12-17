package net.reiga7953.crossforge.capability;

import net.reiga7953.crossforge.api.CapabilityStatus;
import net.reiga7953.crossforge.api.Target;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CapabilityDbTest {
    private final CapabilityDb db = CapabilityDb.load("1.0").orElseThrow();

    @Test
    void readsStatusAndNotes() {
        assertEquals(CapabilityStatus.TARGET_SPECIFIC, db.find("worldgen", "forge-1.12.2").status());
        assertEquals(List.of("variant は 1 つだけ"), db.find("content.blockstate", "forge-1.12.2").notes());
    }

    @Test
    void everyRowCoversEveryTarget() {
        assertTrue(db.targets().containsAll(Set.of(Target.FORGE_1_12_2.id(), Target.NEOFORGE_26_2.id())));
        for (String capability : db.capabilities()) {
            for (String target : db.targets()) {
                // 列の書き忘れは unsupported と区別できないので、意図した unsupported だけを許す
                boolean unsupported = db.find(capability, target).status() == CapabilityStatus.UNSUPPORTED;
                assertTrue(!unsupported || capability.matches("(networking|modern|legacy)\\..*"), capability + " / " + target);
                // CF1202 は差の内容を表示する
                assertTrue(db.find(capability, target).status() != CapabilityStatus.LIMITED
                        || !db.find(capability, target).notes().isEmpty(), capability + " / " + target);
            }
        }
    }

    @Test
    void unknownNamesAreUnsupported() {
        assertEquals(CapabilityStatus.UNSUPPORTED, db.find("no.such", "forge-1.12.2").status());
        assertEquals(CapabilityStatus.UNSUPPORTED, db.find("item.use", "forge-1.7.10").status());
        assertTrue(CapabilityDb.load("9.9").isEmpty());
    }
}
