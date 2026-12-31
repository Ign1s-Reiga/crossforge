package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.runtime.SimpleDataKey;
import net.reiga7953.crossforge2.spi.GearCore;

import java.util.Optional;

record PlatformStack(ItemStack stack) implements CrossItemStack {
    /** @return 登録されていなければ 0 */
    static int maxStackSize(Id item) {
        return BuiltInRegistries.ITEM.getOptional(Locations.of(item)).map(Item::getDefaultMaxStackSize).orElse(0);
    }

    /** @return 登録されていなければ空 */
    static Optional<CrossItemStack> create(Id item, int count) {
        return BuiltInRegistries.ITEM.getOptional(Locations.of(item)).map(found -> {
            ItemStack stack = new ItemStack(found, count);
            GearSupport.refresh(stack);
            return new PlatformStack(stack);
        });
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
        return ItemStack.isSameItemSameComponents(a, b);
    }

    @Override
    public Id itemId() {
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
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

    @Override
    public <T> T get(DataKey<T> key) {
        return stack.getOrDefault(component(key), key.defaultValue());
    }

    @Override
    public <T> void set(DataKey<T> key, T value) {
        SimpleDataKey.check(key, value);
        // 空のスタックはゲーム全体で共有されている 1 つの実体なので、書き換えてはいけない
        if (!stack.isEmpty()) {
            stack.set(component(key), value);
            GearSupport.refresh(stack);
        }
    }

    @Override
    public void remove(DataKey<?> key) {
        if (!stack.isEmpty()) {
            stack.remove(component(key));
            GearSupport.refresh(stack);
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

    /** 部品に書いてあるまま。{@code getDamageValue} は、まだ書き直していない最大耐久で切ってしまう。 */
    int rawDamage() {
        return stack.getOrDefault(DataComponents.DAMAGE, 0);
    }

    void setRawDamage(int damage) {
        stack.set(DataComponents.DAMAGE, damage);
        GearSupport.refresh(stack);
    }

    @Override
    public boolean damage(int amount, CrossPlayer cause) {
        // 0 でも上限に達しているかを調べて、使い切ったアイテムを壊してしまう版がある（1.21.1 など）。何もしない版に合わせる
        if (amount == 0 || !(((PlatformPlayer) cause).player() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) {
            return false;
        }
        // 1.20.5 と 1.20.6 のゲームは、クリエイティブモードかどうかを、呼ぶ側に任せている
        if (player.getAbilities().instabuild) {
            return false;
        }
        GearCore gear = GearTool.core(stack);
        if (gear != null) {
            return gear.wear(this, amount);
        }
        return ToolWear.hurt(stack, amount, level, player, player.getOffhandItem() == stack ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND);
    }

    private static <T> DataComponentType<T> component(DataKey<T> key) {
        return ((ComponentKey<T>) key).component();
    }
}
