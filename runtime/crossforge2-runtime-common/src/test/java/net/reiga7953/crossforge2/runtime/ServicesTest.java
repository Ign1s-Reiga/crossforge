package net.reiga7953.crossforge2.runtime;

import org.junit.jupiter.api.Test;

import java.net.URL;
import java.util.Collections;
import java.util.Enumeration;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ServicesTest {
    /** META-INF/services に書く、検査用の実装。 */
    public static final class Sample implements Runnable {
        @Override
        public void run() {
        }
    }

    @Test
    void findsServices() {
        assertEquals(1, Services.load(Runnable.class, ServicesTest.class.getClassLoader()).size());
    }

    /** Forge 1.16.1 までの読み込み器と同じく、getResources が MOD の中のファイルを返さない。 */
    @Test
    void findsServicesWithoutGetResources() {
        ClassLoader old = new ClassLoader(ServicesTest.class.getClassLoader()) {
            @Override
            public Enumeration<URL> getResources(String name) {
                return Collections.emptyEnumeration();
            }
        };
        assertEquals(Sample.class, Services.load(Runnable.class, old).get(0).getClass());
    }
}
