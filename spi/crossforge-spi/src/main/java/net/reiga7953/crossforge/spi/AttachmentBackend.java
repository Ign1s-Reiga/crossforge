package net.reiga7953.crossforge.spi;

import net.reiga7953.crossforge.api.Id;
import net.reiga7953.crossforge.api.modern.AttachmentDef;
import net.reiga7953.crossforge.api.modern.PlayerAttachment;

/** crossforge-modern の Data Attachment。値の検査と、イベントの窓口を元に戻す処理は crossforge-runtime-common が受け持つ。 */
public interface AttachmentBackend {
    <T> PlayerAttachment<T> registerPlayerAttachment(Id id, AttachmentDef<T> def);
}
