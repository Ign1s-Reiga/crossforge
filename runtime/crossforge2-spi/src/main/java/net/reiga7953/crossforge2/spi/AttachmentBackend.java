package net.reiga7953.crossforge2.spi;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.modern.AttachmentDef;
import net.reiga7953.crossforge2.api.modern.PlayerAttachment;

/** crossforge2-modern の Data Attachment。値の検査と、イベントの窓口を元に戻す処理は crossforge2-runtime-common が受け持つ。 */
public interface AttachmentBackend {
    <T> PlayerAttachment<T> registerPlayerAttachment(Id id, AttachmentDef<T> def);
}
