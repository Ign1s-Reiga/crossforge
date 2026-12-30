package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.serialization.MapCodec;
import net.neoforged.neoforge.attachment.AttachmentType;

/** Data Attachment の保存のしかた。1.21.6 で、受け取る型が Codec から MapCodec に変わった。保存の形は同じ。 */
final class AttachmentSerializer {
    private AttachmentSerializer() {
    }

    static <T> AttachmentType.Builder<T> serialize(AttachmentType.Builder<T> type, MapCodec<T> codec) {
        return type.serialize(codec.codec());
    }
}
