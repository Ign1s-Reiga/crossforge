package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.blockentity.PortMode;
import net.reiga7953.crossforge2.api.item.CrossItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/** {@link Inventory} を外から見た口。インベントリがいくつあっても、枠を続き番号で見せる。確定するまで MOD に知らせない。 */
final class InventoryPort implements SimpleItemPort.Returnable {
    /** 続き番号の 1 つ。number はインベントリの番号。 */
    private record Place(Inventory inventory, int number, int slot) {
    }

    private final BlockEntityInstance owner;
    private final IntFunction<PortMode> modes;
    private final boolean player;
    private final List<Place> places = new ArrayList<>();

    /**
     * @param modes  インベントリの番号から、いまの扱いを返す。面の扱いは変わるので、出し入れのたびに調べる
     * @param player プレイヤーの画面なら true。どの枠からも取り出せる
     */
    InventoryPort(BlockEntityInstance owner, List<Inventory> inventories, IntFunction<PortMode> modes, boolean player) {
        this.owner = owner;
        this.modes = modes;
        this.player = player;
        for (int number = 0; number < inventories.size(); number++) {
            for (int slot = 0; slot < inventories.get(number).def.size(); slot++) {
                places.add(new Place(inventories.get(number), number, slot));
            }
        }
    }

    private boolean isOutside(int slot) {
        return slot < 0 || slot >= places.size();
    }

    private boolean canInsert(Place place, CrossItemStack stack) {
        PortMode mode = modes.apply(place.number());
        return (mode == PortMode.INSERT || mode == PortMode.BOTH) && !place.inventory().def.isOutput(place.slot())
                && place.inventory().def.isAccepted(place.slot(), stack.itemId());
    }

    private boolean canExtract(Place place) {
        PortMode mode = modes.apply(place.number());
        return (mode == PortMode.EXTRACT || mode == PortMode.BOTH)
                && (player || !place.inventory().def.hasOutput() || place.inventory().def.isOutput(place.slot()));
    }

    @Override
    public int size() {
        return places.size();
    }

    @Override
    public CrossItemStack get(int slot) {
        if (isOutside(slot)) {
            return owner.type.stacks.copy(owner.type.empty(), 0);
        }
        return places.get(slot).inventory().get(places.get(slot).slot());
    }

    @Override
    public int limit(int slot, CrossItemStack stack) {
        if (isOutside(slot) || !owner.isUsable()) {
            return 0;
        }
        Place place = places.get(slot);
        if (stack.isEmpty()) {
            return place.inventory().def.limit(place.slot());
        }
        return canInsert(place, stack) ? place.inventory().limit(place.slot(), stack) : 0;
    }

    @Override
    public int insert(int slot, CrossItemStack stack, boolean simulate) {
        if (isOutside(slot) || stack.isEmpty() || !canInsert(places.get(slot), stack)) {
            return 0;
        }
        return places.get(slot).inventory().insert(places.get(slot).slot(), stack, simulate);
    }

    @Override
    public int extract(int slot, int count, boolean simulate) {
        if (isOutside(slot) || !canExtract(places.get(slot))) {
            return 0;
        }
        return places.get(slot).inventory().extract(places.get(slot).slot(), count, simulate);
    }

    @Override
    public int putBack(int slot, CrossItemStack stack) {
        return places.get(slot).inventory().insert(places.get(slot).slot(), stack, false);
    }

    @Override
    public void committed() {
        owner.host.markChanged();
    }
}
