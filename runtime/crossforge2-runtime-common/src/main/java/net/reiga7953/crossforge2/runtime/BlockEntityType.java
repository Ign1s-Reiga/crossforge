package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.blockentity.BlockEntityDef;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntityType;
import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.blockentity.EnergyDef;
import net.reiga7953.crossforge2.api.blockentity.PortRule;
import net.reiga7953.crossforge2.api.blockentity.SlotsDef;
import net.reiga7953.crossforge2.api.blockentity.TankDef;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.spi.BlockEntityBackend;
import net.reiga7953.crossforge2.spi.BlockEntityCore;
import net.reiga7953.crossforge2.spi.BlockEntityFactory;
import net.reiga7953.crossforge2.spi.BlockEntityHost;
import net.reiga7953.crossforge2.spi.StackBackend;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/** 登録済みのブロックエンティティの種類。MOD から見た窓口と、backend に渡す作り方を兼ねる。 */
final class BlockEntityType implements CrossBlockEntityType, BlockEntityFactory {
    final Id id;
    final BlockEntityDef def;
    final StackBackend stacks;
    final FluidTable fluids;
    final RuntimeWarnings warnings;
    final Supplier<EventScope> scopes;
    /** 面ごとの扱いを決める規則。インベントリ、エネルギー、タンクの順に並べる。指定が無ければ空。 */
    final List<Optional<PortRule>> portRules = new ArrayList<>();
    /** 同じ MOD が登録した種類。キーはブロックの ID。 */
    final Map<Id, BlockEntityType> siblings;
    private final BlockEntityBackend backend;
    private CrossItemStack empty;

    BlockEntityType(Id id, BlockEntityDef def, BlockEntityBackend backend, StackBackend stacks, FluidTable fluids, RuntimeWarnings warnings, Supplier<EventScope> scopes,
            Map<Id, BlockEntityType> siblings) {
        this.id = id;
        this.def = def;
        this.backend = backend;
        this.stacks = stacks;
        this.fluids = fluids;
        this.warnings = warnings;
        this.scopes = scopes;
        this.siblings = siblings;
        Set<String> names = new HashSet<>();
        for (DataField<?> field : def.dataFields()) {
            rejectDuplicate(names.add(field.name()), "データ", field.name());
        }
        names.clear();
        for (SlotsDef slots : def.itemSlots()) {
            rejectDuplicate(names.add(slots.name()), "インベントリ", slots.name());
            portRules.add(slots.portRule());
        }
        def.energyDef().map(EnergyDef::portRule).ifPresent(portRules::add);
        names.clear();
        for (TankDef tank : def.tanks()) {
            rejectDuplicate(names.add(tank.name()), "タンク", tank.name());
            portRules.add(tank.portRule());
        }
    }

    private void rejectDuplicate(boolean added, String kind, String name) {
        if (!added) {
            throw new CrossForgeException("CF2106", id + " のブロックエンティティに、同じ名前の" + kind + "が 2 つあります: " + name,
                    "名前は保存に使うので、片方の名前を変えます");
        }
    }

    /** 書き換えてはいけない、共有の空のスタック。 */
    CrossItemStack empty() {
        if (empty == null) {
            empty = stacks.create(Id.of("minecraft", "air"), 0).get();
        }
        return empty;
    }

    @Override
    public Id id() {
        return id;
    }

    @Override
    public BlockEntityCore create(BlockEntityHost host) {
        return new BlockEntityInstance(this, host);
    }

    @Override
    public boolean ticks() {
        return def.serverTickHandler() != null || def.neighborHandler() != null;
    }

    @Override
    public boolean emitsRedstone() {
        return def.redstoneOutput().isPresent();
    }

    @Override
    public boolean hasBeams() {
        return def.hasBeams();
    }

    /** @param world backend が作った窓口 */
    Optional<BlockEntityInstance> find(CrossWorld world, BlockPosition pos) {
        BlockEntityCore core = backend.find(world, pos).orElse(null);
        return core instanceof BlockEntityInstance found && found.type == this && found.isUsable() ? Optional.of(found) : Optional.empty();
    }

    /** 窓口は、渡されたワールドと同じ範囲でだけ有効にする。 */
    @Override
    public Optional<CrossBlockEntity> at(CrossWorld world, BlockPosition pos) {
        EventScope scope = EventScope.of(world);
        return find((CrossWorld) EventScope.unwrap(world), pos)
                .map(found -> SimpleBlockEntity.create(found, scope == null ? new EventScope(null) : scope, SimpleBlockEntity.Access.ALL));
    }
}
