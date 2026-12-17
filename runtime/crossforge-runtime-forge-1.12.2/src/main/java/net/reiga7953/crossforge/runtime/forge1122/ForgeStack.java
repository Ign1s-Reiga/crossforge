package net.reiga7953.crossforge.runtime.forge1122;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.Constants;
import net.reiga7953.crossforge.api.Id;
import net.reiga7953.crossforge.api.item.CrossItemStack;
import net.reiga7953.crossforge.api.item.DataKey;
import net.reiga7953.crossforge.api.item.DataType;
import net.reiga7953.crossforge.api.world.CrossPlayer;
import net.reiga7953.crossforge.runtime.SimpleDataKey;

/** データは NBT の crossforge 複合タグに、キーの ID を名前にして保存する（設計書 7 章）。 */
final class ForgeStack implements CrossItemStack {
    private static final String ROOT = "crossforge";

    private final ItemStack stack;

    ForgeStack(ItemStack stack) {
        this.stack = stack;
    }

    ItemStack stack() {
        return stack;
    }

    @Override
    public Id itemId() {
        return NativeValues.id(stack.getItem().getRegistryName());
    }

    @Override
    public int count() {
        return stack.getCount();
    }

    @Override
    public boolean isEmpty() {
        return stack.isEmpty();
    }

    /** 型の違う値が入っていたら、未設定と同じに扱う。NBT は他の MOD やコマンドでも書き換えられる。 */
    @Override
    public <T> T get(DataKey<T> key) {
        NBTTagCompound data = stack.getSubCompound(ROOT);
        String name = key.id().toString();
        if (data == null || !data.hasKey(name, tagType(key.type()))) {
            return key.defaultValue();
        }
        Object value;
        if (key.type() == DataType.INT) {
            value = data.getInteger(name);
        } else if (key.type() == DataType.STRING) {
            value = data.getString(name);
        } else {
            value = data.getBoolean(name);
        }
        return key.type().javaType().cast(value);
    }

    @Override
    public <T> void set(DataKey<T> key, T value) {
        SimpleDataKey.check(key, value);
        if (stack.isEmpty()) {
            return;
        }
        NBTTagCompound data = stack.getOrCreateSubCompound(ROOT);
        String name = key.id().toString();
        if (key.type() == DataType.INT) {
            data.setInteger(name, (Integer) value);
        } else if (key.type() == DataType.STRING) {
            data.setString(name, (String) value);
        } else {
            data.setBoolean(name, (Boolean) value);
        }
    }

    @Override
    public void remove(DataKey<?> key) {
        NBTTagCompound data = stack.getSubCompound(ROOT);
        if (data == null) {
            return;
        }
        data.removeTag(key.id().toString());
        // 空のタグを残すと、一度も設定していないスタックと重ならなくなる
        if (data.isEmpty()) {
            stack.removeSubCompound(ROOT);
        }
    }

    @Override
    public int damage() {
        return stack.getItemDamage();
    }

    @Override
    public int maxDamage() {
        return stack.getMaxDamage();
    }

    @Override
    public boolean damage(int amount, CrossPlayer cause) {
        EntityPlayer player = ((ForgePlayer) cause).player();
        if (player.world.isRemote || stack.isEmpty()) {
            return false;
        }
        int before = stack.getItemDamage();
        stack.damageItem(amount, player);
        // 1.12.2 は残りが 0 でもまだ壊れず、次の使用で壊れる。API の約束と現代版に合わせ、0 になった時点で壊す。
        // 耐久が減らなかったとき（クリエイティブ、耐久力のエンチャント）は、元から残りが 0 でも壊さない
        int after = stack.getItemDamage();
        if (!stack.isEmpty() && stack.isItemStackDamageable() && after > before && after >= stack.getMaxDamage()) {
            player.renderBrokenItemStack(stack);
            stack.shrink(1);
        }
        return stack.isEmpty();
    }

    private static int tagType(DataType<?> type) {
        if (type == DataType.INT) return Constants.NBT.TAG_INT;
        if (type == DataType.STRING) return Constants.NBT.TAG_STRING;
        if (type == DataType.BOOL) return Constants.NBT.TAG_BYTE;
        throw new IllegalArgumentException("対応していない型です: " + type);
    }
}
