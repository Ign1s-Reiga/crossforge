package net.reiga7953.crossforge.runtime.forge1122;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.FMLLaunchHandler;
import net.reiga7953.crossforge.api.Handle;
import net.reiga7953.crossforge.api.Id;
import net.reiga7953.crossforge.api.Side;
import net.reiga7953.crossforge.api.Target;
import net.reiga7953.crossforge.api.item.CrossItemStack;
import net.reiga7953.crossforge.api.item.DataKey;
import net.reiga7953.crossforge.api.item.DataType;
import net.reiga7953.crossforge.api.registry.BlockDef;
import net.reiga7953.crossforge.api.registry.CrossBlock;
import net.reiga7953.crossforge.api.registry.CrossItem;
import net.reiga7953.crossforge.api.registry.ItemDef;
import net.reiga7953.crossforge.api.world.CrossSound;
import net.reiga7953.crossforge.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge.runtime.DeferredHandle;
import net.reiga7953.crossforge.runtime.SimpleDataKey;
import net.reiga7953.crossforge.spi.CrossForgeBackend;
import net.reiga7953.crossforge.spi.NetworkBackend;
import net.reiga7953.crossforge.spi.RegistryBackend;
import net.reiga7953.crossforge.spi.StackBackend;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 登録内容をためておき、{@link RegistryEvent.Register} で登録する。
 * 登録名は MOD の preInit の間に付ける。あとで付けると、Forge が別の MOD の名前空間だと警告する。
 */
public final class ForgeBackend implements CrossForgeBackend, RegistryBackend, StackBackend {
    private static final Logger LOG = LogManager.getLogger("CrossForge");

    private final NetworkBackend network = new ForgeNetwork();
    private final Map<CrossForgeItem, DeferredHandle<CrossItem>> items = new LinkedHashMap<>();
    private final Map<CrossForgeBlock, DeferredHandle<CrossBlock>> blocks = new LinkedHashMap<>();
    private final List<ItemBlock> blockItems = new ArrayList<>();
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
    public boolean isDevelopment() {
        return FMLLaunchHandler.isDeobfuscatedEnvironment();
    }

    @Override
    public void warn(String message) {
        LOG.warn(message);
    }

    /** この版のローダーは、専用の例外でなければエラー画面ではなくクラッシュレポートになる。 */
    @Override
    public RuntimeException startupFailure(RuntimeException problem) {
        return physicalSide() == Side.CLIENT ? StartupErrorScreen.create(problem) : problem;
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
        CrossForgeItem item = new CrossForgeItem(def);
        item.setRegistryName(NativeValues.location(id));
        item.setTranslationKey(NativeValues.translationKey(id));
        DeferredHandle<CrossItem> handle = new DeferredHandle<>(id);
        items.put(item, handle);
        return handle;
    }

    @Override
    public Handle<CrossBlock> registerBlock(Id id, BlockDef def) {
        CrossForgeBlock block = new CrossForgeBlock(def);
        block.setRegistryName(NativeValues.location(id));
        block.setTranslationKey(NativeValues.translationKey(id));
        ItemBlock item = new ItemBlock(block);
        item.setRegistryName(NativeValues.location(id));
        blockItems.add(item);
        DeferredHandle<CrossBlock> handle = new DeferredHandle<>(id);
        blocks.put(block, handle);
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

    @Override
    public CrossItemStack wrap(Object nativeStack) {
        return new ForgeStack((ItemStack) nativeStack);
    }

    @Override
    public Object unwrap(CrossItemStack stack) {
        return ((ForgeStack) stack).stack();
    }

    @Override
    public NetworkBackend network() {
        return network;
    }

    /** 種類をメタデータ値で分けるアイテムも、上限は種類によらない。 */
    @Override
    public int maxStackSize(Id item) {
        Item found = Item.REGISTRY.getObject(new ResourceLocation(item.namespace(), item.path()));
        return found == null ? 0 : new ItemStack(found).getMaxStackSize();
    }

    /** 登録したすべてのアイテム。ブロックのアイテムも含む。 */
    Iterable<Item> items() {
        List<Item> all = new ArrayList<>(items.keySet());
        all.addAll(blockItems);
        return all;
    }

    /** ブロックは最初に登録されるレジストリ。全 MOD の preInit が終わっているので、ここで登録を締め切る。 */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRegisterBlocks(RegistryEvent.Register<Block> event) {
        CrossForgeRuntime.get().freeze();
        blocks.forEach((block, handle) -> {
            event.getRegistry().register(block);
            handle.bind(handle::id);
        });
    }

    @SubscribeEvent
    public void onRegisterItems(RegistryEvent.Register<Item> event) {
        items.forEach((item, handle) -> {
            event.getRegistry().register(item);
            handle.bind(handle::id);
        });
        blockItems.forEach(event.getRegistry()::register);
    }

    @SubscribeEvent
    public void onRegisterSounds(RegistryEvent.Register<SoundEvent> event) {
        sounds.forEach((sound, handle) -> {
            event.getRegistry().register(sound);
            handle.bind(new ForgeSound(handle.id(), sound));
        });
    }
}
