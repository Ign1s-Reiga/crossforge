package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.Constants;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.modern.AttachmentDef;
import net.reiga7953.crossforge2.api.modern.PlayerAttachment;
import net.reiga7953.crossforge2.api.world.CrossPlayer;

/**
 * Forge には Data Attachment が無いので、Forge がプレイヤーと一緒に保存するエンティティのデータに置く。
 * 値はほかのターゲットと同じく {value: 値} の形にする。死んだときの引き継ぎは {@link PlatformAttachments#onClone} が補う。
 */
final class PlatformAttachment<T> implements PlayerAttachment<T> {
    static final String ROOT = "crossforge2:attachments";
    private static final String VALUE = "value";

    private final Id id;
    private final AttachmentDef<T> def;

    PlatformAttachment(Id id, AttachmentDef<T> def) {
        this.id = id;
        this.def = def;
    }

    @Override
    public Id id() {
        return id;
    }

    boolean keptOnDeath() {
        return def.isKeptOnDeath();
    }

    @Override
    public T get(CrossPlayer player) {
        NBTTagCompound entry = data(player, false).getCompoundTag(id.toString());
        DataType<T> type = def.type();
        if (type == DataType.INT && entry.hasKey(VALUE, Constants.NBT.TAG_INT)) return type.javaType().cast(entry.getInteger(VALUE));
        if (type == DataType.LONG && entry.hasKey(VALUE, Constants.NBT.TAG_LONG)) return type.javaType().cast(entry.getLong(VALUE));
        if (type == DataType.STRING && entry.hasKey(VALUE, Constants.NBT.TAG_STRING)) return type.javaType().cast(entry.getString(VALUE));
        if (type == DataType.BOOL && entry.hasKey(VALUE, Constants.NBT.TAG_BYTE)) return type.javaType().cast(entry.getBoolean(VALUE));
        return def.defaultValue();
    }

    @Override
    public void set(CrossPlayer player, T value) {
        NBTTagCompound entry = new NBTTagCompound();
        if (value instanceof Integer) {
            entry.setInteger(VALUE, (Integer) value);
        } else if (value instanceof Long) {
            entry.setLong(VALUE, (Long) value);
        } else if (value instanceof String) {
            entry.setString(VALUE, (String) value);
        } else {
            entry.setBoolean(VALUE, (Boolean) value);
        }
        data(player, true).setTag(id.toString(), entry);
    }

    @Override
    public void remove(CrossPlayer player) {
        data(player, false).removeTag(id.toString());
    }

    private static NBTTagCompound data(CrossPlayer player, boolean create) {
        NBTTagCompound persistent = ((PlatformPlayer) player).player().getEntityData();
        if (create && !persistent.hasKey(ROOT, Constants.NBT.TAG_COMPOUND)) {
            persistent.setTag(ROOT, new NBTTagCompound());
        }
        return persistent.getCompoundTag(ROOT);
    }
}
