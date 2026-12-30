package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.server.packs.PackType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddPackFindersEvent;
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
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.runtime.RegistrationQueue;
import net.reiga7953.crossforge2.runtime.SimpleBlock;
import net.reiga7953.crossforge2.runtime.SimpleDataKey;

import java.util.stream.Collectors;

/** 登録内容をためておき、レジストリごとの {@link RegistryEvent.Register} で登録する。 */
final class Registration extends RegistrationQueue {
    private final CreativeTabs tabs = new CreativeTabs();
    final PlatformBlockEntities blockEntities = new PlatformBlockEntities();
    final PlatformScreens screens = new PlatformScreens();
    final PlatformFluids fluids = new PlatformFluids();

    void listen(IEventBus modBus) {
        modBus.addGenericListener(Block.class, this::onBlocks);
        modBus.addGenericListener(Item.class, this::onItems);
        modBus.addGenericListener(BlockEntityType.class, this::onBlockEntities);
        modBus.addGenericListener(MenuType.class, this::onScreens);
        modBus.addGenericListener(SoundEvent.class, this::onSounds);
        modBus.addGenericListener(Fluid.class, this::onFluids);
        modBus.addGenericListener(Feature.class, this::onFeatures);
        modBus.addListener(this::onAddPacks);
        MinecraftForge.EVENT_BUS.addListener(OreBiomes::onBiome);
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
            register(event.getRegistry(), pending.id(),
                    blockEntities.createBlock(pending.id(), NamedProperties.block(pending.id(), BlockProperties.of(pending.def())), pending.def()));
            pending.handle().bind(SimpleBlock.of(pending.id(), pending.def()));
        });
    }

    private void onItems(RegistryEvent.Register<Item> event) {
        items.forEach(pending -> {
            register(event.getRegistry(), pending.id(), tabs.create(pending.def().creativeTab(), NamedProperties.item(pending.id()),
                    properties -> GearSupport.item(properties, pending.id(), pending.def())));
            pending.handle().bind(CrossForgeRuntime.get().registeredItem(pending.id()));
        });
        blocks.stream().filter(pending -> pending.def().hasItem()).forEach(pending -> register(event.getRegistry(), pending.id(), tabs.create(pending.def().creativeTab(), NamedProperties.blockItem(pending.id()),
                properties -> new BlockItem(ForgeRegistries.BLOCKS.getValue(Locations.of(pending.id())), properties))));
    }

    private void onBlockEntities(RegistryEvent.Register<BlockEntityType<?>> event) {
        blockEntities.kinds.forEach((id, kind) -> {
            kind.type = BlockEntityTypes.create(kind);
            register(event.getRegistry(), id, kind.type);
        });
    }

    private void onScreens(RegistryEvent.Register<MenuType<?>> event) {
        screens.kinds.forEach((id, kind) -> {
            kind.type = MenuTypes.create(kind);
            register(event.getRegistry(), id, kind.type);
        });
    }

    private void onSounds(RegistryEvent.Register<SoundEvent> event) {
        sounds.forEach(handle -> {
            PlatformSound sound = PlatformSound.of(handle.id());
            register(event.getRegistry(), handle.id(), sound.event());
            handle.bind(sound);
        });
    }

    private void onFluids(RegistryEvent.Register<Fluid> event) {
        fluids.defs.forEach((id, def) -> register(event.getRegistry(), id, PlatformFluids.create(def)));
    }

    private void onFeatures(RegistryEvent.Register<Feature<?>> event) {
        OreFeature feature = new OreFeature();
        register(event.getRegistry(), Id.of("crossforge2", "ores"), feature);
        OreBiomes.register(feature);
    }

    private void onAddPacks(AddPackFindersEvent event) {
        if (event.getPackType() == PackType.SERVER_DATA && !(blocks.isEmpty() && items.isEmpty() && !CrossForgeRuntime.get().hasExtraDataFiles())) {
            event.addRepositorySource(BlockDataPack.source(blocks.stream().collect(Collectors.toMap(Pending::id, Pending::def))));
        }
    }

    /** Forge は、動いている MOD と違う名前空間の登録名を「壊れた MOD かもしれない」とログに書く。名前を付ける間だけ、持ち主の MOD に替える。 */
    static <T extends IForgeRegistryEntry<T>> void register(IForgeRegistry<T> registry, Id id, T entry) {
        ModLoadingContext context = ModLoadingContext.get();
        ModContainer runtime = context.getActiveContainer();
        ModList.get().getModContainerById(id.namespace()).ifPresent(context::setActiveContainer);
        try {
            entry.setRegistryName(Locations.of(id));
        } finally {
            context.setActiveContainer(runtime);
        }
        registry.register(entry);
    }
}
