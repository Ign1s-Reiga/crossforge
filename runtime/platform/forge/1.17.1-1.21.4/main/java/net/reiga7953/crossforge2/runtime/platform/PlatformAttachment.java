package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.modern.PlayerAttachment;
import net.reiga7953.crossforge2.api.world.CrossPlayer;

/**
 * Forge には Data Attachment が無いので、Forge がプレイヤーと一緒に保存するエンティティのデータに置く。
 * 値は NeoForge のターゲットと同じく {value: 値} の形にする。死んだときの引き継ぎは {@link PlatformAttachments#onClone} が補う。
 */
record PlatformAttachment<T>(Id id, DataType<T> type, T defaultValue, boolean keptOnDeath) implements PlayerAttachment<T> {
    static final String ROOT = "crossforge2:attachments";

    @Override
    public T get(CrossPlayer player) {
        CompoundTag entry = data(((PlatformPlayer) player).player(), false).getCompound(id.toString());
        String name = "value";
        if (type == DataType.INT && entry.contains(name, Tag.TAG_INT)) return type.javaType().cast(entry.getInt(name));
        if (type == DataType.LONG && entry.contains(name, Tag.TAG_LONG)) return type.javaType().cast(entry.getLong(name));
        if (type == DataType.STRING && entry.contains(name, Tag.TAG_STRING)) return type.javaType().cast(entry.getString(name));
        if (type == DataType.BOOL && entry.contains(name, Tag.TAG_BYTE)) return type.javaType().cast(entry.getBoolean(name));
        return defaultValue;
    }

    @Override
    public void set(CrossPlayer player, T value) {
        CompoundTag entry = new CompoundTag();
        if (value instanceof Integer number) {
            entry.putInt("value", number);
        } else if (value instanceof Long number) {
            entry.putLong("value", number);
        } else if (value instanceof String text) {
            entry.putString("value", text);
        } else {
            entry.putBoolean("value", (Boolean) value);
        }
        data(((PlatformPlayer) player).player(), true).put(id.toString(), entry);
    }

    @Override
    public void remove(CrossPlayer player) {
        data(((PlatformPlayer) player).player(), false).remove(id.toString());
    }

    /** すべての値を入れるタグ。create が false なら、無いときに空のものを返すだけで、保存はしない。 */
    static CompoundTag data(Player entity, boolean create) {
        CompoundTag persistent = entity.getPersistentData();
        if (create && !persistent.contains(ROOT, Tag.TAG_COMPOUND)) {
            persistent.put(ROOT, new CompoundTag());
        }
        return persistent.getCompound(ROOT);
    }
}
