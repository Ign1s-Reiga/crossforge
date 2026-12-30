package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.oredict.OreDictionary;
import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.CrossBlock;
import net.reiga7953.crossforge2.api.registry.CrossItem;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.api.registry.ToolType;
import net.reiga7953.crossforge2.api.world.CrossSound;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.runtime.DeferredHandle;
import net.reiga7953.crossforge2.runtime.SimpleBlock;
import net.reiga7953.crossforge2.runtime.SimpleDataKey;
import net.reiga7953.crossforge2.spi.GearCore;
import net.reiga7953.crossforge2.spi.RegistryBackend;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 登録内容をためておき、{@link RegistryEvent.Register} で登録する。
 * 登録名は MOD の preInit の間に付ける。あとで付けると、Forge が別の MOD の名前空間だと警告する。
 */
public final class Registration implements RegistryBackend {
    private final Map<CrossForgeItem, DeferredHandle<CrossItem>> items = new LinkedHashMap<>();
    private final Map<Id, CrossForgeBlock> blocks = new LinkedHashMap<>();
    private final Map<Id, DeferredHandle<CrossBlock>> blockHandles = new LinkedHashMap<>();
    private final List<ItemBlock> blockItems = new ArrayList<>();
    private final Map<SoundEvent, DeferredHandle<CrossSound>> sounds = new LinkedHashMap<>();
    final PlatformGears gears = new PlatformGears();
    final PlatformBlockEntities blockEntities = new PlatformBlockEntities(blocks);

    @Override
    public Handle<CrossItem> registerItem(Id id, ItemDef def) {
        GearCore core = gears.cores.get(id);
        CrossForgeItem item = core == null ? new CrossForgeItem(def) : new GearItem(def, core);
        item.setRegistryName(NativeValues.location(id));
        item.setUnlocalizedName(NativeValues.translationKey(id));
        DeferredHandle<CrossItem> handle = new DeferredHandle<>(id);
        items.put(item, handle);
        return handle;
    }

    @Override
    public Handle<CrossBlock> registerBlock(Id id, BlockDef def) {
        CrossForgeBlock block = new CrossForgeBlock(id, def);
        block.setRegistryName(NativeValues.location(id));
        block.setUnlocalizedName(NativeValues.translationKey(id));
        blocks.put(id, block);
        if (def.hasItem()) {
            ItemBlock item = new ItemBlock(block);
            item.setRegistryName(NativeValues.location(id));
            blockItems.add(item);
        }
        DeferredHandle<CrossBlock> handle = new DeferredHandle<>(id);
        blockHandles.put(id, handle);
        return handle;
    }

    @Override
    public Handle<CrossSound> registerSound(Id id) {
        SoundEvent sound = new SoundEvent(NativeValues.location(id));
        sound.setRegistryName(NativeValues.location(id));
        DeferredHandle<CrossSound> handle = new DeferredHandle<>(id);
        sounds.put(sound, handle);
        return handle;
    }

    @Override
    public <T> DataKey<T> registerDataKey(Id id, DataType<T> type, T defaultValue) {
        return new SimpleDataKey<>(id, type, defaultValue);
    }

    /** 登録したすべてのアイテム。ブロックのアイテムも含む。 */
    List<Item> items() {
        List<Item> all = new ArrayList<>(items.keySet());
        all.addAll(blockItems);
        return all;
    }

    Item[] coloredItems() {
        return items.keySet().stream().filter(item -> item.def.colors() != null).toArray(Item[]::new);
    }

    boolean usesHoes() {
        return blocks.values().stream().anyMatch(block -> block.def.tool() == ToolType.HOE);
    }

    /** ブロックは最初に登録されるレジストリ。全 MOD の preInit が終わっているので、ここで登録を締め切る。 */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRegisterBlocks(RegistryEvent.Register<Block> event) {
        CrossForgeRuntime.get().freeze();
        blocks.forEach((id, block) -> {
            event.getRegistry().register(block);
            blockHandles.get(id).bind(SimpleBlock.of(id, block.def));
        });
        GameRegistry.registerTileEntity(CrossForgeBlockEntity.class, new ResourceLocation("crossforge2", "block_entity"));
    }

    @SubscribeEvent
    public void onRegisterItems(RegistryEvent.Register<Item> event) {
        items.forEach((item, handle) -> {
            event.getRegistry().register(item);
            handle.bind(CrossForgeRuntime.get().registeredItem(handle.id()));
        });
        blockItems.forEach(event.getRegistry()::register);
        CrossForgeRuntime.get().itemTags().forEach((name, ids) ->
                ids.forEach(id -> OreDictionary.registerOre(name, event.getRegistry().getValue(NativeValues.location(id)))));
    }

    @SubscribeEvent
    public void onRegisterSounds(RegistryEvent.Register<SoundEvent> event) {
        sounds.forEach((sound, handle) -> {
            event.getRegistry().register(sound);
            handle.bind(new PlatformSound(handle.id(), sound));
        });
    }
}
