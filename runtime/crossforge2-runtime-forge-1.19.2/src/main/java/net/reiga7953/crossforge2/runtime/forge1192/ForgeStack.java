package net.reiga7953.crossforge2.runtime.forge1192;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.runtime.SimpleDataKey;

/** 1.19 には Data Component が無いので、NBT の crossforge2 複合タグに、キーの ID を名前にして保存する。 */
record ForgeStack(ItemStack stack) implements CrossItemStack {
    private static final String ROOT = "crossforge2";

    @Override
    public Id itemId() {
        return NativeValues.id(ForgeRegistries.ITEMS.getKey(stack.getItem()));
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
        CompoundTag data = stack.getTagElement(ROOT);
        String name = key.id().toString();
        if (data == null || !data.contains(name, tagType(key.type()))) {
            return key.defaultValue();
        }
        Object value = key.type() == DataType.INT ? data.getInt(name) : key.type() == DataType.STRING ? data.getString(name) : data.getBoolean(name);
        return key.type().javaType().cast(value);
    }

    @Override
    public <T> void set(DataKey<T> key, T value) {
        SimpleDataKey.check(key, value);
        // 空のスタックはゲーム全体で共有されている 1 つの実体なので、書き換えてはいけない
        if (stack.isEmpty()) {
            return;
        }
        CompoundTag data = stack.getOrCreateTagElement(ROOT);
        String name = key.id().toString();
        if (key.type() == DataType.INT) {
            data.putInt(name, (Integer) value);
        } else if (key.type() == DataType.STRING) {
            data.putString(name, (String) value);
        } else {
            data.putBoolean(name, (Boolean) value);
        }
    }

    @Override
    public void remove(DataKey<?> key) {
        CompoundTag data = stack.getTagElement(ROOT);
        if (data == null) {
            return;
        }
        data.remove(key.id().toString());
        // 空のタグを残すと、一度も設定していないスタックと重ならなくなる
        if (data.isEmpty()) {
            stack.removeTagKey(ROOT);
        }
    }

    @Override
    public int damage() {
        return stack.getDamageValue();
    }

    @Override
    public int maxDamage() {
        return stack.getMaxDamage();
    }

    @Override
    public boolean damage(int amount, CrossPlayer cause) {
        Player player = ((ForgePlayer) cause).player();
        // 1.19 は 0 でも上限に達しているかを調べ、使い切ったアイテムを壊してしまう。ほかのターゲットに合わせて何もしない
        if (amount == 0 || player.level.isClientSide()) {
            return false;
        }
        boolean[] broken = {false};
        EquipmentSlot slot = player.getOffhandItem() == stack ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND;
        stack.hurtAndBreak(amount, player, user -> {
            broken[0] = true;
            user.broadcastBreakEvent(slot);
        });
        return broken[0];
    }

    private static int tagType(DataType<?> type) {
        if (type == DataType.INT) return Tag.TAG_INT;
        if (type == DataType.STRING) return Tag.TAG_STRING;
        return Tag.TAG_BYTE;
    }
}
