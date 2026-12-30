package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.runtime.SimpleDataKey;
import net.reiga7953.crossforge2.spi.GearCore;

import java.util.Optional;

/** 1.20.4 までは Data Component が無いので、NBT の crossforge2 複合タグに、キーの ID を名前にして保存する。 */
record PlatformStack(ItemStack stack) implements CrossItemStack {
    private static final String ROOT = "crossforge2";

    /** @return 登録されていなければ 0 */
    static int maxStackSize(Id item) {
        return ItemLookup.find(Locations.of(item)).map(Item::getMaxStackSize).orElse(0);
    }

    /** @return 登録されていなければ空 */
    static Optional<CrossItemStack> create(Id item, int count) {
        return ItemLookup.find(Locations.of(item)).map(found -> new PlatformStack(new ItemStack(found, count)));
    }

    /** 個数だけが違う別のスタック。0 なら空。 */
    static ItemStack copy(ItemStack stack, int count) {
        if (count <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack copy = stack.copy();
        copy.setCount(count);
        return copy;
    }

    static boolean same(ItemStack a, ItemStack b) {
        return ItemStack.isSameItemSameTags(a, b);
    }

    @Override
    public Id itemId() {
        var id = ItemLookup.id(stack.getItem());
        return Id.of(id.getNamespace(), id.getPath());
    }

    @Override
    public int count() {
        return stack.getCount();
    }

    @Override
    public boolean isEmpty() {
        return stack.isEmpty();
    }

    @Override
    public void shrink(int amount) {
        // 空のスタックはゲーム全体で共有されている 1 つの実体なので、書き換えてはいけない
        if (amount > 0 && !stack.isEmpty()) {
            stack.shrink(Math.min(amount, stack.getCount()));
        }
    }

    /** 型の違う値が入っていたら、未設定と同じに扱う。NBT は他の MOD やコマンドでも書き換えられる。 */
    @Override
    public <T> T get(DataKey<T> key) {
        CompoundTag data = stack.getTagElement(ROOT);
        String name = key.id().toString();
        if (data == null || !data.contains(name, tagType(key.type()))) {
            return key.defaultValue();
        }
        Object value = key.type() == DataType.INT ? data.getInt(name) : key.type() == DataType.LONG ? data.getLong(name)
                : key.type() == DataType.STRING ? data.getString(name) : (Object) data.getBoolean(name);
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
        } else if (key.type() == DataType.LONG) {
            data.putLong(name, (Long) value);
        } else if (key.type() == DataType.STRING) {
            data.putString(name, (String) value);
        } else {
            data.putBoolean(name, (Boolean) value);
        }
        clampDamage();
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
        clampDamage();
    }

    /** 道具の性能が下がり、減った分が新しい最大を超えたら切る。1.20.5 からは、部品を書き直すときに切る。 */
    private void clampDamage() {
        GearCore gear = GearTool.core(stack);
        if (gear != null) {
            int damage = gear.state(this).clamp(rawDamage());
            if (damage != rawDamage()) {
                setRawDamage(damage);
            }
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

    int rawDamage() {
        return stack.getDamageValue();
    }

    void setRawDamage(int damage) {
        stack.setDamageValue(damage);
    }

    @Override
    public boolean damage(int amount, CrossPlayer cause) {
        Player player = ((PlatformPlayer) cause).player();
        // この範囲の版は 0 でも上限に達しているかを調べ、使い切ったアイテムを壊してしまう。ほかのターゲットに合わせて何もしない
        if (amount == 0 || Levels.of(player).isClientSide()) {
            return false;
        }
        GearCore gear = GearTool.core(stack);
        if (gear != null) {
            return !player.getAbilities().instabuild && gear.wear(this, amount);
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
        if (type == DataType.LONG) return Tag.TAG_LONG;
        if (type == DataType.STRING) return Tag.TAG_STRING;
        return Tag.TAG_BYTE;
    }
}
