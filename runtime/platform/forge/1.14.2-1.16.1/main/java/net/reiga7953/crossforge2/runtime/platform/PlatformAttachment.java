package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraftforge.common.util.Constants.NBT;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.modern.PlayerAttachment;
import net.reiga7953.crossforge2.api.world.CrossPlayer;

/**
 * Forge には Data Attachment が無いので、Forge がプレイヤーと一緒に保存するエンティティのデータに置く。
 * 値は NeoForge のターゲットと同じく {value: 値} の形にする。死んだときの引き継ぎは {@link PlatformAttachments#onClone} が補う。
 */
final class PlatformAttachment<T> implements PlayerAttachment<T> {
    private final Id id;
    private final DataType<T> type;
    private final T defaultValue;
    private final boolean keptOnDeath;

    PlatformAttachment(Id id, DataType<T> type, T defaultValue, boolean keptOnDeath) {
        this.id = id;
        this.type = type;
        this.defaultValue = defaultValue;
        this.keptOnDeath = keptOnDeath;
    }

    @Override
    public Id id() {
        return id;
    }

    DataType<T> type() {
        return type;
    }

    T defaultValue() {
        return defaultValue;
    }

    boolean keptOnDeath() {
        return keptOnDeath;
    }

    static final String ROOT = "crossforge2:attachments";

    @Override
    public T get(CrossPlayer player) {
        CompoundNBT entry = data(player, false).getCompound(id.toString());
        String name = "value";
        if (type == DataType.INT && entry.contains(name, NBT.TAG_INT)) return type.javaType().cast(entry.getInt(name));
        if (type == DataType.LONG && entry.contains(name, NBT.TAG_LONG)) return type.javaType().cast(entry.getLong(name));
        if (type == DataType.STRING && entry.contains(name, NBT.TAG_STRING)) return type.javaType().cast(entry.getString(name));
        if (type == DataType.BOOL && entry.contains(name, NBT.TAG_BYTE)) return type.javaType().cast(entry.getBoolean(name));
        return defaultValue;
    }

    @Override
    public void set(CrossPlayer player, T value) {
        CompoundNBT entry = new CompoundNBT();
        if (value instanceof Integer) {
            entry.putInt("value", (Integer) value);
        } else if (value instanceof Long) {
            entry.putLong("value", (Long) value);
        } else if (value instanceof String) {
            entry.putString("value", (String) value);
        } else {
            entry.putBoolean("value", (Boolean) value);
        }
        data(player, true).put(id.toString(), entry);
    }

    @Override
    public void remove(CrossPlayer player) {
        data(player, false).remove(id.toString());
    }

    private static CompoundNBT data(CrossPlayer player, boolean create) {
        PlayerEntity entity = ((PlatformPlayer) player).player();
        CompoundNBT persistent = LoaderHooks.persistentData(entity);
        if (create && !persistent.contains(ROOT, NBT.TAG_COMPOUND)) {
            persistent.put(ROOT, new CompoundNBT());
        }
        return persistent.getCompound(ROOT);
    }
}
