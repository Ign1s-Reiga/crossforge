package net.reiga7953.crossforge2.runtime;

import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.ServiceLoader;

/** META-INF/services に書いた実装を探す。 */
public final class Services {
    private Services() {
    }

    /**
     * 見つかった実装をすべて返す。
     *
     * <p>Forge 1.16.1 までのクラスの読み込み器は、MOD の中のファイルを {@code getResource} でしか返さない。{@code getResources} で
     * 1 つも見つからなければ、そちらで探す。このときは、2 つ以上あっても 1 つしか見つからない。
     */
    public static <T> List<T> load(Class<T> type, ClassLoader loader) {
        List<T> found = new ArrayList<>();
        ServiceLoader.load(type, loader).forEach(found::add);
        if (found.isEmpty()) {
            ServiceLoader.load(type, new ClassLoader(loader) {
                @Override
                protected Enumeration<URL> findResources(String name) throws IOException {
                    URL file = getParent().getResource(name);
                    return file == null ? Collections.emptyEnumeration() : Collections.enumeration(List.of(file));
                }
            }).forEach(found::add);
        }
        return found;
    }
}
