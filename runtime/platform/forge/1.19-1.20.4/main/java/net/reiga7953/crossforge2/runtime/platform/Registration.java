package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.BlockItem;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.Side;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.runtime.RegistrationQueue;
import net.reiga7953.crossforge2.runtime.SimpleBlock;
import net.reiga7953.crossforge2.runtime.SimpleDataKey;

import java.util.stream.Collectors;

/** 登録内容をためておき、{@link RegisterEvent} でまとめて登録する。 */
final class Registration extends RegistrationQueue {
    private final CreativeTabs tabs = new CreativeTabs();
    final PlatformBlockEntities blockEntities = new PlatformBlockEntities();
    final PlatformScreens screens = new PlatformScreens();
    final PlatformFluids fluids = new PlatformFluids();

    void listen(IEventBus modBus) {
        modBus.addListener(this::onRegister);
        modBus.addListener(this::onAddPacks);
        tabs.listen(modBus);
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
        return new SimpleDataKey<>(id, type, defaultValue);
    }

    /** 最初の登録イベントは全 MOD の構築が終わったあとに来るので、ここで登録を締め切る。 */
    private void onRegister(RegisterEvent event) {
        CrossForgeRuntime.get().freeze();
        event.register(ForgeRegistries.Keys.SOUND_EVENTS, helper -> sounds.forEach(handle -> {
            PlatformSound sound = PlatformSound.of(handle.id());
            helper.register(Locations.of(handle.id()), sound.event());
            handle.bind(sound);
        }));
        // ブロックのレジストリはアイテムより先に来る
        event.register(ForgeRegistries.Keys.BLOCKS, helper -> blocks.forEach(pending -> {
            helper.register(Locations.of(pending.id()),
                    blockEntities.createBlock(pending.id(), NamedProperties.block(pending.id(), BlockProperties.of(pending.def())), pending.def()));
            pending.handle().bind(SimpleBlock.of(pending.id(), pending.def()));
        }));
        event.register(ForgeRegistries.Keys.BLOCK_ENTITY_TYPES, helper -> blockEntities.kinds.forEach((id, kind) -> {
            kind.type = BlockEntityTypes.create(kind);
            helper.register(Locations.of(id), kind.type);
        }));
        event.register(ForgeRegistries.Keys.MENU_TYPES, helper -> screens.kinds.forEach((id, kind) -> {
            kind.type = MenuTypes.create(kind);
            helper.register(Locations.of(id), kind.type);
        }));
        fluids.onRegister(event);
        event.register(ForgeRegistries.Keys.FEATURES, helper -> helper.register(Locations.of("crossforge2", "ores"), new OreFeature()));
        event.register(ForgeRegistries.Keys.ITEMS, helper -> {
            items.forEach(pending -> {
                helper.register(Locations.of(pending.id()), tabs.create(pending.def().creativeTab(), NamedProperties.item(pending.id()),
                        properties -> GearSupport.item(properties, pending.id(), pending.def())));
                pending.handle().bind(CrossForgeRuntime.get().registeredItem(pending.id()));
            });
            blocks.stream().filter(pending -> pending.def().hasItem()).forEach(pending -> {
                var id = Locations.of(pending.id());
                helper.register(id, tabs.create(pending.def().creativeTab(), NamedProperties.blockItem(pending.id()),
                        properties -> new BlockItem(ForgeRegistries.BLOCKS.getValue(id), properties)));
            });
        });
    }

    private void onAddPacks(AddPackFindersEvent event) {
        if (event.getPackType() == PackType.SERVER_DATA && !(blocks.isEmpty() && items.isEmpty() && !CrossForgeRuntime.get().hasExtraDataFiles())) {
            event.addRepositorySource(BlockDataPack.source(blocks.stream().collect(Collectors.toMap(Pending::id, Pending::def))));
        }
    }
}
