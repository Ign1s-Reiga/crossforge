/**
 * 現代版にしか無い機能。API 1.1 から使える。
 *
 * <p>forge-1.12.2 のランタイムは提供しないので、両方のターゲットに向けた MOD では、使える場合だけ入口を取得する。
 * 確かめずに使うと、ビルドが CF1201 で止まる。
 *
 * <pre>{@code
 * if (ctx.capabilities().isUsable("modern.data-attachment")) {
 *     mana = ctx.module(Attachments.class).player("mana", AttachmentDef.create(DataType.INT, 0));
 * }
 * }</pre>
 */
package net.reiga7953.crossforge.api.modern;
