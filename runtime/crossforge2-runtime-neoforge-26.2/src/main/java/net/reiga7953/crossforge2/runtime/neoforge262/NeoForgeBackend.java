package net.reiga7953.crossforge2.runtime.neoforge262;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.PackType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.Side;
import net.reiga7953.crossforge2.api.Target;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.modern.AttachmentDef;
import net.reiga7953.crossforge2.api.modern.PlayerAttachment;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.CreativeTab;
import net.reiga7953.crossforge2.api.registry.CrossBlock;
import net.reiga7953.crossforge2.api.registry.CrossItem;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.api.world.CrossSound;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.runtime.DeferredHandle;
import net.reiga7953.crossforge2.spi.AttachmentBackend;
import net.reiga7953.crossforge2.spi.CrossForgeBackend;
import net.reiga7953.crossforge2.spi.RegistryBackend;
import net.reiga7953.crossforge2.spi.StackBackend;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/** 登録内容をためておき、{@link RegisterEvent} でまとめて登録する。 */
public final class NeoForgeBackend implements CrossForgeBackend, RegistryBackend, StackBackend, AttachmentBackend {
    /** 登録待ちの要素。 */
    private record Pending<D, T>(D def, DeferredHandle<T> handle) {
    }

    /** 登録が終わったアイテムと、それを並べるクリエイティブタブ。ブロックのアイテムも含む。 */
    private record TabEntry(CreativeTab tab, Item item) {
    }

    private static final Logger LOG = LoggerFactory.getLogger("CrossForge");

    private final NeoForgeNetwork network = new NeoForgeNetwork();
    private final List<Pending<ItemDef, CrossItem>> items = new ArrayList<>();
    private final List<Pending<BlockDef, CrossBlock>> blocks = new ArrayList<>();
    private final List<TabEntry> tabEntries = new ArrayList<>();
    private final List<DeferredHandle<CrossSound>> sounds = new ArrayList<>();
    private final List<ComponentKey<?>> dataKeys = new ArrayList<>();
    private final List<NeoForgeAttachment<?>> attachments = new ArrayList<>();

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
    public boolean isDevelopment() {
        return !FMLEnvironment.isProduction();
    }

    @Override
    public void warn(String message) {
        LOG.warn(message);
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
    public Handle<CrossItem> registerItem(Id id, ItemDef def) {
        DeferredHandle<CrossItem> handle = new DeferredHandle<>(id);
        items.add(new Pending<>(def, handle));
        return handle;
    }

    @Override
    public Handle<CrossBlock> registerBlock(Id id, BlockDef def) {
        DeferredHandle<CrossBlock> handle = new DeferredHandle<>(id);
        blocks.add(new Pending<>(def, handle));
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

    @Override
    public NeoForgeNetwork network() {
        return network;
    }

    @Override
    public Optional<AttachmentBackend> attachments() {
        return Optional.of(this);
    }

    @Override
    public <T> PlayerAttachment<T> registerPlayerAttachment(Id id, AttachmentDef<T> def) {
        AttachmentType.Builder<T> type = AttachmentType.builder(def::defaultValue).serialize(codec(def.type()).fieldOf("value"));
        NeoForgeAttachment<T> attachment = new NeoForgeAttachment<>(id, (def.isKeptOnDeath() ? type.copyOnDeath() : type).build(), def.defaultValue());
        attachments.add(attachment);
        return attachment;
    }

    @Override
    public int maxStackSize(Id item) {
        return BuiltInRegistries.ITEM.getOptional(NativeValues.identifier(item)).map(Item::getDefaultMaxStackSize).orElse(0);
    }

    /** 最初の登録イベントは全 MOD の構築が終わったあとに来るので、ここで登録を締め切る。 */
    void onRegister(RegisterEvent event) {
        CrossForgeRuntime.get().freeze();
        event.register(Registries.DATA_COMPONENT_TYPE, helper ->
                dataKeys.forEach(key -> helper.register(NativeValues.identifier(key.id()), key.component())));
        event.register(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, helper ->
                attachments.forEach(attachment -> helper.register(NativeValues.identifier(attachment.id()), attachment.type())));
        event.register(Registries.SOUND_EVENT, helper -> sounds.forEach(handle -> {
            SoundEvent sound = SoundEvent.createVariableRangeEvent(NativeValues.identifier(handle.id()));
            helper.register(NativeValues.identifier(handle.id()), sound);
            handle.bind(new NeoForgeSound(handle.id(), sound));
        }));
        // ブロックのレジストリはアイテムより先に来る
        event.register(Registries.BLOCK, helper -> blocks.forEach(pending -> {
            Identifier id = NativeValues.identifier(pending.handle().id());
            BlockBehaviour.Properties properties = BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id));
            helper.register(id, new CrossForgeBlock(properties, pending.def()));
            pending.handle().bind(pending.handle()::id);
        }));
        event.register(Registries.ITEM, helper -> {
            for (Pending<ItemDef, CrossItem> pending : items) {
                Identifier id = NativeValues.identifier(pending.handle().id());
                Item item = new CrossForgeItem(itemProperties(id), pending.def());
                helper.register(id, item);
                tabEntries.add(new TabEntry(pending.def().creativeTab(), item));
                pending.handle().bind(pending.handle()::id);
            }
            for (Pending<BlockDef, CrossBlock> pending : blocks) {
                Identifier id = NativeValues.identifier(pending.handle().id());
                Item item = new BlockItem(BuiltInRegistries.BLOCK.getValue(id), itemProperties(id).useBlockDescriptionPrefix());
                helper.register(id, item);
                tabEntries.add(new TabEntry(pending.def().creativeTab(), item));
            }
        });
    }

    void onAddPacks(AddPackFindersEvent event) {
        if (event.getPackType() == PackType.SERVER_DATA && !blocks.isEmpty()) {
            Map<Id, BlockDef> defs = blocks.stream().collect(Collectors.toMap(pending -> pending.handle().id(), Pending::def));
            event.addRepositorySource(consumer -> consumer.accept(BlockDataPack.create(defs)));
        }
    }

    void onBuildCreativeTab(BuildCreativeModeTabContentsEvent event) {
        for (TabEntry entry : tabEntries) {
            if (event.getTabKey().equals(tab(entry.tab()))) {
                event.accept(entry.item());
            }
        }
    }

    private static Item.Properties itemProperties(Identifier id) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id));
    }

    private static ResourceKey<CreativeModeTab> tab(CreativeTab tab) {
        return switch (tab) {
            case BUILDING_BLOCKS -> CreativeModeTabs.BUILDING_BLOCKS;
            case COLORED_BLOCKS -> CreativeModeTabs.COLORED_BLOCKS;
            case NATURAL_BLOCKS -> CreativeModeTabs.NATURAL_BLOCKS;
            case FUNCTIONAL_BLOCKS -> CreativeModeTabs.FUNCTIONAL_BLOCKS;
            case REDSTONE_BLOCKS -> CreativeModeTabs.REDSTONE_BLOCKS;
            case TOOLS_AND_UTILITIES -> CreativeModeTabs.TOOLS_AND_UTILITIES;
            case COMBAT -> CreativeModeTabs.COMBAT;
            case FOOD_AND_DRINKS -> CreativeModeTabs.FOOD_AND_DRINKS;
            case INGREDIENTS -> CreativeModeTabs.INGREDIENTS;
            case SPAWN_EGGS -> CreativeModeTabs.SPAWN_EGGS;
        };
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
}
