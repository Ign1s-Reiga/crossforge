package dev.crossforge.runtime.neoforge262;

import com.mojang.serialization.Codec;
import dev.crossforge.api.Handle;
import dev.crossforge.api.Id;
import dev.crossforge.api.Side;
import dev.crossforge.api.Target;
import dev.crossforge.api.item.CrossItemStack;
import dev.crossforge.api.item.DataKey;
import dev.crossforge.api.item.DataType;
import dev.crossforge.api.registry.CreativeTab;
import dev.crossforge.api.registry.CrossItem;
import dev.crossforge.api.registry.ItemDef;
import dev.crossforge.api.world.CrossSound;
import dev.crossforge.runtime.CrossForgeRuntime;
import dev.crossforge.runtime.DeferredHandle;
import dev.crossforge.spi.CrossForgeBackend;
import dev.crossforge.spi.RegistryBackend;
import dev.crossforge.spi.StackBackend;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** 登録内容をためておき、{@link RegisterEvent} でまとめて登録する。 */
public final class NeoForgeBackend implements CrossForgeBackend, RegistryBackend, StackBackend {
    private record PendingItem(ItemDef def, DeferredHandle<CrossItem> handle) {
    }

    private final List<PendingItem> items = new ArrayList<>();
    private final List<DeferredHandle<CrossSound>> sounds = new ArrayList<>();
    private final List<ComponentKey<?>> dataKeys = new ArrayList<>();

    @Override
    public Target target() {
        return Target.NEOFORGE_26_2;
    }

    @Override
    public int spiLevel() {
        return SPI_LEVEL;
    }

    @Override
    public Side physicalSide() {
        return FMLEnvironment.getDist().isClient() ? Side.CLIENT : Side.DEDICATED_SERVER;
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
        DeferredHandle<CrossItem> handle = new DeferredHandle<>(id);
        items.add(new PendingItem(def, handle));
        return handle;
    }

    @Override
    public Handle<CrossSound> registerSound(Id id) {
        DeferredHandle<CrossSound> handle = new DeferredHandle<>(id);
        sounds.add(handle);
        return handle;
    }

    @Override
    public <T> DataKey<T> registerDataKey(Id id, DataType<T> type, T defaultValue) {
        DataComponentType<T> component = DataComponentType.<T>builder()
                .persistent(codec(type))
                .networkSynchronized(streamCodec(type))
                .build();
        ComponentKey<T> key = new ComponentKey<>(id, type, defaultValue, component);
        dataKeys.add(key);
        return key;
    }

    @Override
    public CrossItemStack wrap(Object nativeStack) {
        return new NeoForgeStack((ItemStack) nativeStack);
    }

    @Override
    public Object unwrap(CrossItemStack stack) {
        return ((NeoForgeStack) stack).stack();
    }

    /** 最初の登録イベントは全 MOD の構築が終わったあとに来るので、ここで登録を締め切る。 */
    void onRegister(RegisterEvent event) {
        CrossForgeRuntime.get().freeze();
        event.register(Registries.DATA_COMPONENT_TYPE, helper ->
                dataKeys.forEach(key -> helper.register(identifier(key.id()), key.component())));
        event.register(Registries.SOUND_EVENT, helper -> sounds.forEach(handle -> {
            SoundEvent sound = SoundEvent.createVariableRangeEvent(identifier(handle.id()));
            helper.register(identifier(handle.id()), sound);
            handle.bind(new NeoForgeSound(handle.id(), sound));
        }));
        event.register(Registries.ITEM, helper -> items.forEach(pending -> {
            CrossForgeItem item = new CrossForgeItem(properties(pending), pending.def());
            helper.register(identifier(pending.handle().id()), item);
            pending.handle().bind(new RegisteredItem(pending.handle().id(), item));
        }));
    }

    void onBuildCreativeTab(BuildCreativeModeTabContentsEvent event) {
        for (PendingItem pending : items) {
            if (event.getTabKey().equals(tab(pending.def().creativeTab()))) {
                event.accept(((RegisteredItem) pending.handle().get()).item());
            }
        }
    }

    private static Item.Properties properties(PendingItem pending) {
        Item.Properties properties = new Item.Properties()
                .setId(ResourceKey.create(Registries.ITEM, identifier(pending.handle().id())));
        return pending.def().durability() > 0
                ? properties.durability(pending.def().durability())
                : properties.stacksTo(pending.def().maxStackSize());
    }

    // shortcut: クリエイティブタブの対応表は仮のもの。設計書 22 章の未解決事項が決まったら見直す
    private static ResourceKey<CreativeModeTab> tab(CreativeTab tab) {
        return switch (tab) {
            case BUILDING_BLOCKS -> CreativeModeTabs.BUILDING_BLOCKS;
            case DECORATIONS -> CreativeModeTabs.FUNCTIONAL_BLOCKS;
            case REDSTONE -> CreativeModeTabs.REDSTONE_BLOCKS;
            case TOOLS -> CreativeModeTabs.TOOLS_AND_UTILITIES;
            case COMBAT -> CreativeModeTabs.COMBAT;
            case FOOD -> CreativeModeTabs.FOOD_AND_DRINKS;
            case MATERIALS, MISC -> CreativeModeTabs.INGREDIENTS;
        };
    }

    private static Identifier identifier(Id id) {
        return Identifier.fromNamespaceAndPath(id.namespace(), id.path());
    }

    @SuppressWarnings("unchecked")
    private static <T> Codec<T> codec(DataType<T> type) {
        if (type == DataType.INT) return (Codec<T>) Codec.INT;
        if (type == DataType.STRING) return (Codec<T>) Codec.STRING;
        if (type == DataType.BOOL) return (Codec<T>) Codec.BOOL;
        throw new IllegalArgumentException("対応していない型です: " + type);
    }

    @SuppressWarnings("unchecked")
    private static <T> StreamCodec<ByteBuf, T> streamCodec(DataType<T> type) {
        if (type == DataType.INT) return (StreamCodec<ByteBuf, T>) (StreamCodec<ByteBuf, ?>) ByteBufCodecs.VAR_INT;
        if (type == DataType.STRING) return (StreamCodec<ByteBuf, T>) (StreamCodec<ByteBuf, ?>) ByteBufCodecs.STRING_UTF8;
        if (type == DataType.BOOL) return (StreamCodec<ByteBuf, T>) (StreamCodec<ByteBuf, ?>) ByteBufCodecs.BOOL;
        throw new IllegalArgumentException("対応していない型です: " + type);
    }

    private record RegisteredItem(Id id, Item item) implements CrossItem {
    }
}
