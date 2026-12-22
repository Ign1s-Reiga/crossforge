package net.reiga7953.crossforge2.runtime.neoforge1211;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.runtime.SimpleDataKey;

record NeoForgeStack(ItemStack stack) implements CrossItemStack {
    @Override
    public Id itemId() {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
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
    public <T> T get(DataKey<T> key) {
        return stack.getOrDefault(component(key), key.defaultValue());
    }

    @Override
    public <T> void set(DataKey<T> key, T value) {
        SimpleDataKey.check(key, value);
        // 空のスタックはゲーム全体で共有されている 1 つの実体なので、書き換えてはいけない
        if (!stack.isEmpty()) {
            stack.set(component(key), value);
        }
    }

    @Override
    public void remove(DataKey<?> key) {
        if (!stack.isEmpty()) {
            stack.remove(component(key));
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
        Player player = ((NeoForgePlayer) cause).player();
        // 1.21.1 は 0 でも上限に達しているかを調べ、使い切ったアイテムを壊してしまう。1.12.2 と 26.2 に合わせて何もしない
        if (amount == 0 || !(player.level() instanceof ServerLevel level)) {
            return false;
        }
        boolean[] broken = {false};
        EquipmentSlot slot = player.getOffhandItem() == stack ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND;
        stack.hurtAndBreak(amount, level, player, item -> {
            broken[0] = true;
            player.onEquippedItemBroken(item, slot);
        });
        return broken[0];
    }

    private static <T> DataComponentType<T> component(DataKey<T> key) {
        return ((ComponentKey<T>) key).component();
    }
}
