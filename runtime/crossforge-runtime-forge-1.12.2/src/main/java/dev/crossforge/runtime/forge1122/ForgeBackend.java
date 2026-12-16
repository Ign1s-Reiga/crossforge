package dev.crossforge.runtime.forge1122;

import dev.crossforge.api.Handle;
import dev.crossforge.api.Id;
import dev.crossforge.api.Side;
import dev.crossforge.api.Target;
import dev.crossforge.api.item.CrossItemStack;
import dev.crossforge.api.item.DataKey;
import dev.crossforge.api.item.DataType;
import dev.crossforge.api.registry.CrossItem;
import dev.crossforge.api.registry.ItemDef;
import dev.crossforge.api.world.CrossSound;
import dev.crossforge.runtime.CrossForgeRuntime;
import dev.crossforge.runtime.DeferredHandle;
import dev.crossforge.runtime.SimpleDataKey;
import dev.crossforge.spi.CrossForgeBackend;
import dev.crossforge.spi.RegistryBackend;
import dev.crossforge.spi.StackBackend;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 登録内容をためておき、{@link RegistryEvent.Register} で登録する。
 * 登録名は MOD の preInit の間に付ける。あとで付けると、Forge が別の MOD の名前空間だと警告する。
 */
public final class ForgeBackend implements CrossForgeBackend, RegistryBackend, StackBackend {
    private final Map<CrossForgeItem, DeferredHandle<CrossItem>> items = new LinkedHashMap<>();
    private final Map<SoundEvent, DeferredHandle<CrossSound>> sounds = new LinkedHashMap<>();

    @Override
    public Target target() {
        return Target.FORGE_1_12_2;
    }

    @Override
    public int spiLevel() {
        return SPI_LEVEL;
    }

    @Override
    public Side physicalSide() {
        return FMLCommonHandler.instance().getSide().isClient() ? Side.CLIENT : Side.DEDICATED_SERVER;
    }

    @Override
    public RegistryBackend registry() {
        return this;
    }

    @Override
    public StackBackend stacks() {
        return this;
    }

    @Override
    public <S> Optional<S> service(String modId, Class<S> type) {
        return Optional.empty();
    }

    @Override
    public Handle<CrossItem> registerItem(Id id, ItemDef def) {
        CrossForgeItem item = new CrossForgeItem(def);
        item.setRegistryName(location(id));
        item.setTranslationKey(id.namespace() + "." + id.path());
        DeferredHandle<CrossItem> handle = new DeferredHandle<>(id);
        items.put(item, handle);
        return handle;
    }

    @Override
    public Handle<CrossSound> registerSound(Id id) {
        SoundEvent sound = new SoundEvent(location(id));
        sound.setRegistryName(location(id));
        DeferredHandle<CrossSound> handle = new DeferredHandle<>(id);
        sounds.put(sound, handle);
        return handle;
    }

    @Override
    public <T> DataKey<T> registerDataKey(Id id, DataType<T> type, T defaultValue) {
        return new SimpleDataKey<>(id, type, defaultValue);
    }

    @Override
    public CrossItemStack wrap(Object nativeStack) {
        return new ForgeStack((ItemStack) nativeStack);
    }

    @Override
    public Object unwrap(CrossItemStack stack) {
        return ((ForgeStack) stack).stack();
    }

    Iterable<? extends Item> items() {
        return new ArrayList<>(items.keySet());
    }

    /** ブロックは最初に登録されるレジストリ。全 MOD の preInit が終わっているので、ここで登録を締め切る。 */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRegisterBlocks(RegistryEvent.Register<Block> event) {
        CrossForgeRuntime.get().freeze();
    }

    @SubscribeEvent
    public void onRegisterItems(RegistryEvent.Register<Item> event) {
        items.forEach((item, handle) -> {
            event.getRegistry().register(item);
            handle.bind(handle::id);
        });
    }

    @SubscribeEvent
    public void onRegisterSounds(RegistryEvent.Register<SoundEvent> event) {
        sounds.forEach((sound, handle) -> {
            event.getRegistry().register(sound);
            handle.bind(new ForgeSound(handle.id(), sound));
        });
    }

    private static ResourceLocation location(Id id) {
        return new ResourceLocation(id.namespace(), id.path());
    }
}
