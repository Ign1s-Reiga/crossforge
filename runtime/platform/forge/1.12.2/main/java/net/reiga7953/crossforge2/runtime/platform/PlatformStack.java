package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.items.ItemHandlerHelper;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.runtime.SimpleDataKey;
import net.reiga7953.crossforge2.spi.GearCore;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** データは、API 1 と同じく、NBT の crossforge 複合タグに、キーの ID を名前にして保存する。 */
final class PlatformStack implements CrossItemStack {
    private static final String ROOT = "crossforge";
    /** 種類をメタデータ値で分けるアイテムの ID。設計書 26 章。 */
    private static final Pattern WITH_META = Pattern.compile("(.+)/([1-9][0-9]{0,4})");

    private final ItemStack stack;

    PlatformStack(ItemStack stack) {
        this.stack = stack;
    }

    ItemStack stack() {
        return stack;
    }

    /** @return 登録されていなければ空 */
    static Optional<ItemStack> find(Id id, int count) {
        Item item = Item.REGISTRY.getObject(NativeValues.location(id));
        if (item != null) {
            return Optional.of(new ItemStack(item, count));
        }
        Matcher name = WITH_META.matcher(id.path());
        item = name.matches() ? Item.REGISTRY.getObject(new ResourceLocation(id.namespace(), name.group(1))) : null;
        return item != null && item.getHasSubtypes() ? Optional.of(new ItemStack(item, count, Integer.parseInt(name.group(2)))) : Optional.empty();
    }

    static boolean same(ItemStack a, ItemStack b) {
        return ItemHandlerHelper.canItemStacksStack(a, b);
    }

    /** 種類の分かれていないアイテムのメタデータ値は耐久の減りなので、ID には入れない。 */
    @Override
    public Id itemId() {
        Id id = NativeValues.id(stack.getItem().getRegistryName());
        return stack.getHasSubtypes() && stack.getMetadata() > 0 ? Id.of(id.namespace(), id.path() + "/" + stack.getMetadata()) : id;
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
        NBTTagCompound data = stack.getSubCompound(ROOT);
        String name = key.id().toString();
        if (data == null || !data.hasKey(name, tagType(key.type()))) {
            return key.defaultValue();
        }
        Object value = key.type() == DataType.INT ? data.getInteger(name) : key.type() == DataType.LONG ? data.getLong(name)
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
        NBTTagCompound data = stack.getOrCreateSubCompound(ROOT);
        String name = key.id().toString();
        if (key.type() == DataType.INT) {
            data.setInteger(name, (Integer) value);
        } else if (key.type() == DataType.LONG) {
            data.setLong(name, (Long) value);
        } else if (key.type() == DataType.STRING) {
            data.setString(name, (String) value);
        } else {
            data.setBoolean(name, (Boolean) value);
        }
        clampDamage();
    }

    @Override
    public void remove(DataKey<?> key) {
        NBTTagCompound data = stack.getSubCompound(ROOT);
        if (data == null) {
            return;
        }
        data.removeTag(key.id().toString());
        // 空のタグを残すと、一度も設定していないスタックと重ならなくなる
        if (data.hasNoTags()) {
            stack.removeSubCompound(ROOT);
        }
        clampDamage();
    }

    /** 道具の性能が下がり、減った分が新しい最大を超えたら切る。切るのは {@link GearItem#setDamage}。 */
    private void clampDamage() {
        if (GearItem.core(stack) != null) {
            stack.setItemDamage(stack.getItemDamage());
        }
    }

    @Override
    public int damage() {
        return stack.isItemStackDamageable() ? stack.getItemDamage() : 0;
    }

    @Override
    public int maxDamage() {
        return stack.getMaxDamage();
    }

    @Override
    public boolean damage(int amount, CrossPlayer cause) {
        EntityPlayer player = ((PlatformPlayer) cause).player();
        if (player.world.isRemote || stack.isEmpty()) {
            return false;
        }
        GearCore gear = GearItem.core(stack);
        if (gear != null) {
            return !player.capabilities.isCreativeMode && gear.wear(this, amount);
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
        if (type == DataType.LONG) return Constants.NBT.TAG_LONG;
        if (type == DataType.STRING) return Constants.NBT.TAG_STRING;
        return Constants.NBT.TAG_BYTE;
    }
}
