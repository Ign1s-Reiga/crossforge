package net.reiga7953.crossforge.generator;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Properties;

/** gradle/libs.versions.toml の版。別名の区切りは "." になる（java-common は java.common）。 */
public final class ToolVersions {
    private final Properties versions = new Properties();

    public ToolVersions() {
        try (InputStream in = ToolVersions.class.getResourceAsStream("/crossforge/generators/versions.properties")) {
            versions.load(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public String get(String name) {
        String version = versions.getProperty(name);
        if (version == null) {
            throw new IllegalArgumentException("バージョンカタログに " + name + " がありません");
        }
        return version;
    }
}
