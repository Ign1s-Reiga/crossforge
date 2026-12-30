package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.Constants.NBT;
import net.minecraftforge.registries.ForgeRegistries;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.runtime.SimpleDataKey;
import net.reiga7953.crossforge2.spi.GearCore;

import java.util.Optional;

/** 1.16.5 には Data Component が無いので、NBT の crossforge2 複合タグに、キーの ID を名前にして保存する。 */
final class PlatformStack implements CrossItemStack {
    private final ItemStack stack;

    PlatformStack(ItemStack stack) {
        this.stack = stack;
    }

    ItemStack stack() {
        return stack;
    }

    private static final String ROOT = "crossforge2";

    /** @return 登録されていなければ 0 */
    static int maxStackSize(Id item) {
        ResourceLocation location = Locations.of(item);
        return ForgeRegistries.ITEMS.containsKey(location) ? ForgeRegistries.ITEMS.getValue(location).getMaxStackSize() : 0;
    }

    /** @return 登録されていなければ空 */
    static Optional<CrossItemStack> create(Id item, int count) {
        ResourceLocation location = Locations.of(item);
        return ForgeRegistries.ITEMS.containsKey(location)
                ? Optional.of(new PlatformStack(new ItemStack(ForgeRegistries.ITEMS.getValue(location), count))) : Optional.empty();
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
        return a.getItem() == b.getItem() && ItemStack.tagMatches(a, b);
    }

    @Override
    public Id itemId() {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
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
        CompoundNBT data = stack.getTagElement(ROOT);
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
        CompoundNBT data = stack.getOrCreateTagElement(ROOT);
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
        CompoundNBT data = stack.getTagElement(ROOT);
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

    /** 道具の性能が下がり、減った分が新しい最大を超えたら切る。 */
    private void clampDamage() {
        GearCore gear = GearItem.core(stack);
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
        PlayerEntity player = ((PlatformPlayer) cause).player();
        // 1.16.5 は 0 でも上限に達しているかを調べ、使い切ったアイテムを壊してしまう。ほかのターゲットに合わせて何もしない
        if (amount == 0 || player.level.isClientSide()) {
            return false;
        }
        GearCore gear = GearItem.core(stack);
        if (gear != null) {
            return !player.abilities.instabuild && gear.wear(this, amount);
        }
        boolean[] broken = {false};
        EquipmentSlotType slot = player.getOffhandItem() == stack ? EquipmentSlotType.OFFHAND : EquipmentSlotType.MAINHAND;
        stack.hurtAndBreak(amount, player, user -> {
            broken[0] = true;
            user.broadcastBreakEvent(slot);
        });
        return broken[0];
    }

    private static int tagType(DataType<?> type) {
        if (type == DataType.INT) return NBT.TAG_INT;
        if (type == DataType.LONG) return NBT.TAG_LONG;
        if (type == DataType.STRING) return NBT.TAG_STRING;
        return NBT.TAG_BYTE;
    }
}
