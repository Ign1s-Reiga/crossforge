package net.reiga7953.crossforge2.runtime.forge1194;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.event.CreativeModeTabEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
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
import net.reiga7953.crossforge2.runtime.SimpleDataKey;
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
public final class ForgeBackend implements CrossForgeBackend, RegistryBackend, StackBackend, AttachmentBackend {
    /** 登録待ちの要素。 */
    private record Pending<D, T>(D def, DeferredHandle<T> handle) {
    }

    /** 登録が終わったアイテムと、それを並べるクリエイティブタブ。ブロックのアイテムも含む。 */
    private record TabEntry(CreativeTab tab, Item item) {
    }

    private static final Logger LOG = LoggerFactory.getLogger("CrossForge");

    private final ForgeNetwork network = new ForgeNetwork();
    private final List<Pending<ItemDef, CrossItem>> items = new ArrayList<>();
    private final List<Pending<BlockDef, CrossBlock>> blocks = new ArrayList<>();
    private final List<DeferredHandle<CrossSound>> sounds = new ArrayList<>();
    private final List<ForgeAttachment<?>> attachments = new ArrayList<>();
    private final List<TabEntry> tabEntries = new ArrayList<>();

    @Override
    public Target target() {
        return Target.FORGE_1_19_4;
    }

    @Override
    public int spiLevel() {
        return SPI_LEVEL;
    }

    @Override
    public Side physicalSide() {
        return FMLEnvironment.dist.isClient() ? Side.CLIENT : Side.DEDICATED_SERVER;
    }

    @Override
    public boolean isDevelopment() {
        return !FMLEnvironment.production;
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

    @Override
    public ForgeNetwork network() {
        return network;
    }

    @Override
    public Optional<AttachmentBackend> attachments() {
        return Optional.of(this);
    }

    @Override
    public <T> PlayerAttachment<T> registerPlayerAttachment(Id id, AttachmentDef<T> def) {
        ForgeAttachment<T> attachment = new ForgeAttachment<>(id, def.type(), def.defaultValue(), def.isKeptOnDeath());
        attachments.add(attachment);
        return attachment;
    }

    @Override
    public int maxStackSize(Id item) {
        ResourceLocation location = NativeValues.location(item);
        return ForgeRegistries.ITEMS.containsKey(location) ? ForgeRegistries.ITEMS.getValue(location).getMaxStackSize() : 0;
    }

    /** 最初の登録イベントは全 MOD の構築が終わったあとに来るので、ここで登録を締め切る。 */
    void onRegister(RegisterEvent event) {
        CrossForgeRuntime.get().freeze();
        event.register(ForgeRegistries.Keys.SOUND_EVENTS, helper -> sounds.forEach(handle -> {
            SoundEvent sound = SoundEvent.createVariableRangeEvent(NativeValues.location(handle.id()));
            helper.register(NativeValues.location(handle.id()), sound);
            handle.bind(new ForgeSound(handle.id(), sound));
        }));
        // ブロックのレジストリはアイテムより先に来る
        event.register(ForgeRegistries.Keys.BLOCKS, helper -> blocks.forEach(pending -> {
            helper.register(NativeValues.location(pending.handle().id()), new CrossForgeBlock(pending.def()));
            pending.handle().bind(pending.handle()::id);
        }));
        event.register(ForgeRegistries.Keys.ITEMS, helper -> {
            for (Pending<ItemDef, CrossItem> pending : items) {
                ResourceLocation id = NativeValues.location(pending.handle().id());
                Item item = new CrossForgeItem(new Item.Properties(), pending.def());
                helper.register(id, item);
                tabEntries.add(new TabEntry(pending.def().creativeTab(), item));
                pending.handle().bind(pending.handle()::id);
            }
            for (Pending<BlockDef, CrossBlock> pending : blocks) {
                ResourceLocation id = NativeValues.location(pending.handle().id());
                Item item = new BlockItem(ForgeRegistries.BLOCKS.getValue(id), new Item.Properties());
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

    /** 死んだときは、死んでも残す値だけを写す。エンドから戻ったときなど、死んでいなければすべて写す。 */
    void onClone(PlayerEvent.Clone event) {
        CompoundTag from = event.getOriginal().getPersistentData().getCompound(ForgeAttachment.ROOT);
        CompoundTag to = new CompoundTag();
        for (ForgeAttachment<?> attachment : attachments) {
            Tag value = from.get(attachment.id().toString());
            if (value != null && (!event.isWasDeath() || attachment.keptOnDeath())) {
                to.put(attachment.id().toString(), value.copy());
            }
        }
        if (!to.isEmpty()) {
            event.getEntity().getPersistentData().put(ForgeAttachment.ROOT, to);
        }
    }

    void onBuildCreativeTab(CreativeModeTabEvent.BuildContents event) {
        for (TabEntry entry : tabEntries) {
            if (event.getTab() == tab(entry.tab())) {
                event.accept(entry::item);
            }
        }
    }

    /** 1.19.4 のタブは、1.20 以降と同じ 10 区分。 */
    private static CreativeModeTab tab(CreativeTab tab) {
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
}
