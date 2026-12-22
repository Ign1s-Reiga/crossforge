package net.reiga7953.crossforge2.api.modern;

import net.reiga7953.crossforge2.api.Requires;

/**
 * Data Attachment の入口。{@code ctx.module(Attachments.class)} で取得する。
 * 登録は {@code onInitialize} の中で行い、名前の決まりはアイテムなどと同じ。
 */
public interface Attachments {
    /** プレイヤーに保存するデータを登録する。 */
    @Requires("modern.data-attachment")
    <T> PlayerAttachment<T> player(String path, AttachmentDef<T> def);
}
