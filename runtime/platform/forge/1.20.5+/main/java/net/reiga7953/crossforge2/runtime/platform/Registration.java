package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.BlockItem;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.registries.RegisterEvent;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.runtime.SimpleBlock;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/** 登録内容をためておき、{@link RegisterEvent} でまとめて登録する。 */
final class Registration extends RegistrationEvents {
    private final List<ComponentKey<?>> dataKeys = new ArrayList<>();
    final PlatformFluids fluids = new PlatformFluids();

    @Override
    public <T> DataKey<T> registerDataKey(Id id, DataType<T> type, T defaultValue) {
        DataComponentType<T> component = DataComponentType.<T>builder()
                .persistent(DataCodecs.saved(type))
                .networkSynchronized(DataStreamCodecs.sent(type))
                .build();
        ComponentKey<T> key = new ComponentKey<>(id, type, defaultValue, component);
        dataKeys.add(key);
        return key;
    }

    /** 最初の登録イベントは全 MOD の構築が終わったあとに来るので、ここで登録を締め切る。 */
    @Override
    void onRegister(RegisterEvent event) {
        CrossForgeRuntime.get().freeze();
        event.register(Registries.DATA_COMPONENT_TYPE, helper -> {
            // MOD は並列に構築され、順番が毎回違う。Forge 1.21 までは番号をサーバーに合わせないので、両側で同じ順にする
            dataKeys.sort(Comparator.comparing(key -> key.id().toString()));
            dataKeys.forEach(key -> helper.register(Locations.of(key.id()), key.component()));
        });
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
        fluids.onRegister(event);
        event.register(Registries.RECIPE_SERIALIZER, helper -> helper.register(Locations.of("crossforge2", "repair_item"), RepairRecipe.SERIALIZER));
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

    @Override
    void onAddPacks(AddPackFindersEvent event) {
        if (event.getPackType() == PackType.SERVER_DATA && !(blocks.isEmpty() && items.isEmpty() && !CrossForgeRuntime.get().hasExtraDataFiles())) {
            event.addRepositorySource(BlockDataPack.source(blocks.stream().collect(Collectors.toMap(Pending::id, Pending::def))));
        }
    }
}
