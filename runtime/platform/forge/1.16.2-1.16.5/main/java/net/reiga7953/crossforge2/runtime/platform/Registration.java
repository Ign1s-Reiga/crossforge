package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.Block;
import net.minecraft.fluid.Fluid;
import net.minecraft.inventory.container.ContainerType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.IForgeRegistryEntry;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.Side;
import net.reiga7953.crossforge2.api.fluid.FluidDef;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.runtime.RegistrationQueue;
import net.reiga7953.crossforge2.runtime.SimpleBlock;
import net.reiga7953.crossforge2.runtime.SimpleDataKey;

import java.util.LinkedHashMap;
import java.util.Map;

/** 登録内容をためておき、レジストリごとの {@link RegistryEvent.Register} で登録する。 */
final class Registration extends RegistrationQueue {
    final PlatformBlockEntities blockEntities = new PlatformBlockEntities();
    final PlatformScreens screens = new PlatformScreens();
    final Map<Id, FluidDef> fluids = new LinkedHashMap<>();

    void listen(IEventBus modBus) {
        modBus.addGenericListener(Block.class, this::onBlocks);
        modBus.addGenericListener(Item.class, this::onItems);
        modBus.addGenericListener(TileEntityType.class, this::onBlockEntities);
        modBus.addGenericListener(ContainerType.class, this::onScreens);
        modBus.addGenericListener(SoundEvent.class, this::onSounds);
        modBus.addGenericListener(Fluid.class, this::onFluids);
        GearSupport.listen(modBus);
        LootSupport.listen(modBus);
        EnchantmentSupport.listen(modBus);
        if (PlatformEnvironment.side() == Side.CLIENT) {
            ClientScreens.listen(modBus, screens);
            ClientBeams.listen(modBus, blockEntities);
            ClientPlants.listen(modBus);
        }
    }

    @Override
    public <T> DataKey<T> registerDataKey(Id id, DataType<T> type, T defaultValue) {
        return new SimpleDataKey<>(id, type, defaultValue);
    }

    /** 最初の登録イベントはブロックで、全 MOD の構築が終わったあとに来るので、ここで登録を締め切る。次がアイテム、残りはそのあと。 */
    private void onBlocks(RegistryEvent.Register<Block> event) {
        CrossForgeRuntime.get().freeze();
        blocks.forEach(pending -> {
            register(event.getRegistry(), pending.id(), blockEntities.createBlock(pending.id(), BlockProperties.of(pending.def()), pending.def()));
            pending.handle().bind(SimpleBlock.of(pending.id(), pending.def()));
        });
    }

    private void onItems(RegistryEvent.Register<Item> event) {
        items.forEach(pending -> {
            register(event.getRegistry(), pending.id(),
                    GearSupport.item(new Item.Properties().tab(CreativeTabs.of(pending.def().creativeTab())), pending.id(), pending.def()));
            pending.handle().bind(CrossForgeRuntime.get().registeredItem(pending.id()));
        });
        blocks.stream().filter(pending -> pending.def().hasItem()).forEach(pending -> register(event.getRegistry(), pending.id(), new BlockItem(ForgeRegistries.BLOCKS.getValue(Locations.of(pending.id())),
                new Item.Properties().tab(CreativeTabs.of(pending.def().creativeTab())))));
    }

    private void onBlockEntities(RegistryEvent.Register<TileEntityType<?>> event) {
        blockEntities.kinds.forEach((id, kind) -> {
            kind.type = TileEntityType.Builder.of(() -> new CrossForgeBlockEntity(kind), kind.block).build(null);
            register(event.getRegistry(), id, kind.type);
        });
    }

    private void onScreens(RegistryEvent.Register<ContainerType<?>> event) {
        screens.kinds.forEach((id, kind) -> register(event.getRegistry(), id, kind.type));
    }

    private void onSounds(RegistryEvent.Register<SoundEvent> event) {
        sounds.forEach(handle -> {
            PlatformSound sound = PlatformSound.of(handle.id());
            register(event.getRegistry(), handle.id(), sound.event());
            handle.bind(sound);
        });
    }

    /** ほかの MOD の管とタンクにつなぐための登録。CrossForge のタンクどうしは ID だけで運ぶ。 */
    private void onFluids(RegistryEvent.Register<Fluid> event) {
        fluids.forEach((id, def) -> register(event.getRegistry(), id, new StoredFluid(0xFF000000 | def.color())));
    }

    /** Forge は、動いている MOD と違う名前空間の登録名を「壊れた MOD かもしれない」とログに書く。名前を付ける間だけ、持ち主の MOD に替える。 */
    static <T extends IForgeRegistryEntry<T>> void register(IForgeRegistry<T> registry, Id id, T entry) {
        ModLoadingContext context = ModLoadingContext.get();
        ModContainer runtime = context.getActiveContainer();
        Object extension = context.extension();
        ModList.get().getModContainerById(id.namespace()).ifPresent(owner -> context.setActiveContainer(owner, extension));
        try {
            entry.setRegistryName(Locations.of(id));
        } finally {
            context.setActiveContainer(runtime, extension);
        }
        registry.register(entry);
    }
}
