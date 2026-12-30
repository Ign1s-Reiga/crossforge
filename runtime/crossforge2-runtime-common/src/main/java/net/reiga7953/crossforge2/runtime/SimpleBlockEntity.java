package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.blockentity.Beam;
import net.reiga7953.crossforge2.api.blockentity.CacheKey;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.blockentity.EnergyDef;
import net.reiga7953.crossforge2.api.blockentity.EnergyPort;
import net.reiga7953.crossforge2.api.blockentity.EnergyStorage;
import net.reiga7953.crossforge2.api.blockentity.FluidPort;
import net.reiga7953.crossforge2.api.blockentity.FluidStorage;
import net.reiga7953.crossforge2.api.blockentity.ItemPort;
import net.reiga7953.crossforge2.api.blockentity.ItemStorage;
import net.reiga7953.crossforge2.api.blockentity.SlotsDef;
import net.reiga7953.crossforge2.api.blockentity.TankDef;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.BlockProperty;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Direction;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** 処理 1 回の範囲の、{@link BlockEntityInstance} への窓口。 */
final class SimpleBlockEntity implements CrossBlockEntity {
    /** どの処理に渡した窓口か。できることが違う。 */
    enum Access {
        ALL,
        /** 状態と保存した値だけを読む。 */
        PORT_RULE,
        /** 外れる途中なので、ワールドとインベントリは使えない。 */
        UNLOAD
    }

    private final BlockEntityInstance owner;
    private final EventScope scope;
    private final Access access;

    private SimpleBlockEntity(BlockEntityInstance owner, EventScope scope, Access access) {
        this.owner = owner;
        this.scope = scope;
        this.access = access;
    }

    static CrossBlockEntity create(BlockEntityInstance owner, EventScope scope, Access access) {
        return scope.bind(CrossBlockEntity.class, new SimpleBlockEntity(owner, scope, access));
    }

    private void require(boolean allowed, String method) {
        if (!allowed) {
            throw new IllegalStateException(owner + " の " + (access == Access.UNLOAD ? "onUnload" : "PortRule や SideLevel") + " の中では、" + method + " を使えません");
        }
    }

    /** @param method 使おうとしているもの。すべてを使える窓口でなければ拒む */
    BlockEntityInstance owner(String method) {
        require(access == Access.ALL, method);
        return owner;
    }

    /** この窓口と同じ範囲でだけ有効な窓口。 */
    <T> T bind(Class<T> type, T wrapper) {
        return scope.bind(type, wrapper);
    }

    @Override
    public CrossWorld world() {
        require(access == Access.ALL, "world");
        return scope.bind(CrossWorld.class, owner.host.world());
    }

    @Override
    public BlockPosition position() {
        return owner.host.position();
    }

    @Override
    public CrossBlockState state() {
        require(access != Access.UNLOAD, "state");
        return owner.host.state();
    }

    @Override
    public <V> void setState(BlockProperty<V> property, V value) {
        require(access == Access.ALL, "setState");
        if (!owner.isUsable()) {
            // 壊れたブロックを置き直すと、落としたアイテムとブロックの両方が残る
            return;
        }
        CrossBlockState state = owner.host.state();
        CrossBlockState changed = state.with(property, value);
        if (!changed.equals(state)) {
            owner.host.world().setBlockState(owner.host.position(), changed);
        }
    }

    @Override
    public boolean replaceBlock(CrossBlockState state) {
        require(access == Access.ALL, "replaceBlock");
        return owner.replaceBlock(Objects.requireNonNull(state, "state"));
    }

    @Override
    public <T> T get(DataField<T> field) {
        return access == Access.PORT_RULE ? owner.getForPortRule(field) : owner.get(field);
    }

    @Override
    public <T> void set(DataField<T> field, T value) {
        require(access == Access.ALL, "set");
        owner.set(field, value);
    }

    @Override
    public <T> T cache(CacheKey<T> key) {
        require(access != Access.PORT_RULE, "cache");
        return owner.cache(key);
    }

    @Override
    public ItemStorage items(SlotsDef slots) {
        require(access == Access.ALL, "items");
        return scope.bind(ItemStorage.class, new SimpleItemStorage(owner, owner.inventory(slots)));
    }

    @Override
    public EnergyStorage energy(EnergyDef energy) {
        require(access == Access.ALL, "energy");
        return scope.bind(EnergyStorage.class, new SimpleEnergyStorage(owner.energy(energy)));
    }

    @Override
    public FluidStorage tank(TankDef tank) {
        require(access == Access.ALL, "tank");
        return scope.bind(FluidStorage.class, new SimpleFluidStorage(owner, owner.tank(tank)));
    }

    @Override
    public Optional<ItemPort> itemPort(Direction side) {
        require(access == Access.ALL, "itemPort");
        return owner.host.itemPort(Objects.requireNonNull(side, "side"))
                .map(port -> scope.bind(ItemPort.class, new SimpleItemPort(owner.type.stacks, owner.host::drop, port)));
    }

    @Override
    public Optional<EnergyPort> energyPort(Direction side) {
        require(access == Access.ALL, "energyPort");
        return owner.host.energyPort(Objects.requireNonNull(side, "side")).map(port -> scope.bind(EnergyPort.class, new SimpleEnergyPort(port)));
    }

    @Override
    public Optional<FluidPort> fluidPort(Direction side) {
        require(access == Access.ALL, "fluidPort");
        return owner.host.fluidPort(Objects.requireNonNull(side, "side")).map(port -> scope.bind(FluidPort.class, new SimpleFluidPort(port)));
    }

    @Override
    public void setBeams(List<Beam> beams) {
        require(access == Access.ALL, "setBeams");
        owner.setBeams(beams);
    }
}
