package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Capabilities;
import net.reiga7953.crossforge2.api.CapabilityStatus;
import net.reiga7953.crossforge2.api.Target;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Properties;

/** 同梱した Capability Matrix のうち、実行中のターゲットの列。 */
final class CapabilityTable implements Capabilities {
    private final Properties table = new Properties();

    CapabilityTable(Target target) {
        String resource = "/crossforge2/capabilities/" + target + ".properties";
        try (InputStream in = CapabilityTable.class.getResourceAsStream(resource)) {
            if (in == null) {
                throw new CrossForgeException("CF2003", "ターゲット " + target + " の Capability Matrix が同梱されていません",
                        "tooling/crossforge-capability-db の表にこのターゲットの列を足し、ランタイムをビルドし直します");
            }
            table.load(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** このランタイムが実装する API のバージョン。 */
    String apiVersion() {
        return table.getProperty("api");
    }

    @Override
    public CapabilityStatus status(String capability) {
        String status = "api".equals(capability) ? null : table.getProperty(capability);
        return status == null ? CapabilityStatus.UNSUPPORTED : CapabilityStatus.valueOf(status);
    }
}
