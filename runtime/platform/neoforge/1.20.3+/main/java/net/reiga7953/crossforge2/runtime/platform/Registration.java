package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.BlockItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.Side;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.runtime.RegistrationQueue;
import net.reiga7953.crossforge2.runtime.SimpleBlock;

import java.util.stream.Collectors;

/** 登録内容をためておき、{@link RegisterEvent} でまとめて登録する。 */
final class Registration extends RegistrationQueue {
    private final DataKeys dataKeys = new DataKeys();
    private final CreativeTabs tabs = new CreativeTabs();
    final PlatformBlockEntities blockEntities = new PlatformBlockEntities();
    final PlatformScreens screens = new PlatformScreens();
    final PlatformFluids fluids = new PlatformFluids();

    void listen(IEventBus modBus) {
        modBus.addListener(this::onRegister);
        modBus.addListener(this::onAddPacks);
        modBus.addListener(this::onRegisterCapabilities);
        tabs.listen(modBus);
        fluids.listen(modBus);
        GearSupport.listen(modBus);
        LootSupport.listen(modBus);
        EnchantmentSupport.listen(modBus);
        if (PlatformEnvironment.side() == Side.CLIENT) {
            ClientScreens.listen(modBus, screens);
            ClientBeams.listen(modBus, blockEntities);
        }
    }

    @Override
    public <T> DataKey<T> registerDataKey(Id id, DataType<T> type, T defaultValue) {
        return dataKeys.create(id, type, defaultValue);
    }

    /** 最初の登録イベントは全 MOD の構築が終わったあとに来るので、ここで登録を締め切る。 */
    private void onRegister(RegisterEvent event) {
        CrossForgeRuntime.get().freeze();
        dataKeys.onRegister(event);
        event.register(Registries.SOUND_EVENT, helper -> sounds.forEach(handle -> {
            PlatformSound sound = PlatformSound.of(handle.id());
            helper.register(Locations.of(handle.id()), sound.event());
            handle.bind(sound);
        }));
        // ブロックのレジストリはアイテムより先に来る
        event.register(Registries.BLOCK, helper -> blocks.forEach(pending -> {
            helper.register(Locations.of(pending.id()),
                    blockEntities.createBlock(pending.id(), NamedProperties.block(pending.id(), BlockProperties.of(pending.def())), pending.def()));
            pending.handle().bind(SimpleBlock.of(pending.id(), pending.def()));
        }));
        event.register(Registries.BLOCK_ENTITY_TYPE, helper -> blockEntities.kinds.forEach((id, kind) -> {
            kind.type = BlockEntityTypes.create(kind);
            helper.register(Locations.of(id), kind.type);
        }));
        event.register(Registries.MENU, helper -> screens.kinds.forEach((id, kind) -> {
            kind.type = MenuTypes.create(kind);
            helper.register(Locations.of(id), kind.type);
        }));
        event.register(FeatureEntry.REGISTRY, helper -> helper.register(Locations.of("crossforge2", "ores"), FeatureEntry.ores()));
        event.register(Registries.ITEM, helper -> {
            items.forEach(pending -> {
                helper.register(Locations.of(pending.id()), tabs.create(pending.def().creativeTab(), NamedProperties.item(pending.id()),
                        properties -> GearSupport.item(properties, pending.id(), pending.def())));
                pending.handle().bind(CrossForgeRuntime.get().registeredItem(pending.id()));
            });
            blocks.stream().filter(pending -> pending.def().hasItem()).forEach(pending -> {
                var id = Locations.of(pending.id());
                helper.register(id, tabs.create(pending.def().creativeTab(), NamedProperties.blockItem(pending.id()),
                        properties -> new BlockItem(BuiltInRegistries.BLOCK.getOptional(id).orElseThrow(), properties)));
            });
        });
    }

    private void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        blockEntities.kinds.values().forEach(kind -> BlockCapabilities.register(event, kind));
    }

    private void onAddPacks(AddPackFindersEvent event) {
        if (event.getPackType() == PackType.SERVER_DATA && !(blocks.isEmpty() && items.isEmpty() && !CrossForgeRuntime.get().hasExtraDataFiles())) {
            event.addRepositorySource(BlockDataPack.source(blocks.stream().collect(Collectors.toMap(Pending::id, Pending::def))));
        }
    }
}
