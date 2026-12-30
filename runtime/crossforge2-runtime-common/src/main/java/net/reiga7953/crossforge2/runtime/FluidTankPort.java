package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.blockentity.PortMode;
import net.reiga7953.crossforge2.spi.TankPort;

import java.util.List;
import java.util.Optional;
import java.util.function.IntFunction;

/** {@link FluidTank} を外から見た口。確定するまで MOD に知らせない。 */
final class FluidTankPort implements TankPort {
    private final BlockEntityInstance owner;
    private final List<FluidTank> tanks;
    private final IntFunction<PortMode> modes;
    private final boolean hasOutput;

    /** @param modes タンクの番号から、いまの扱いを返す。面の扱いは変わるので、出し入れのたびに調べる。MOD 自身の口なら null で、output と accept にも縛られない */
    FluidTankPort(BlockEntityInstance owner, List<FluidTank> tanks, IntFunction<PortMode> modes) {
        this.owner = owner;
        this.tanks = tanks;
        this.modes = modes;
        this.hasOutput = tanks.stream().anyMatch(tank -> tank.def.isOutput());
    }

    private FluidTank.Contents contents(int tank) {
        return tank >= 0 && tank < tanks.size() && owner.isUsable() ? tanks.get(tank).contents() : FluidTank.Contents.EMPTY;
    }

    @Override
    public int size() {
        return tanks.size();
    }

    @Override
    public Optional<Id> fluid(int tank) {
        return Optional.ofNullable(contents(tank).fluid());
    }

    @Override
    public int amount(int tank) {
        return contents(tank).amount();
    }

    @Override
    public int capacity(int tank) {
        return tank >= 0 && tank < tanks.size() ? tanks.get(tank).def.capacity() : 0;
    }

    @Override
    public boolean accepts(int tank, Id fluid) {
        if (tank < 0 || tank >= tanks.size()) {
            return false;
        }
        PortMode mode = modes == null ? null : modes.apply(tank);
        return owner.type.fluids.contains(fluid) && (modes == null || (mode == PortMode.INSERT || mode == PortMode.BOTH)
                && !tanks.get(tank).def.isOutput() && tanks.get(tank).def.isAccepted(fluid));
    }

    private boolean canExtract(int tank) {
        PortMode mode = modes == null ? PortMode.BOTH : modes.apply(tank);
        return modes == null || (mode == PortMode.EXTRACT || mode == PortMode.BOTH) && (!hasOutput || tanks.get(tank).def.isOutput());
    }

    /** 番号を指定しなければ、同じ液体の入ったタンク、空のタンクの順に入れる。 */
    @Override
    public int insert(int tank, Id fluid, int amount, boolean simulate) {
        int added = insert(tank, fluid, amount, simulate, false);
        return added + insert(tank, fluid, amount - added, simulate, true);
    }

    private int insert(int tank, Id fluid, int amount, boolean simulate, boolean empty) {
        int left = Math.max(0, amount);
        for (int number = 0; number < tanks.size() && left > 0; number++) {
            if ((tank == ANY || tank == number) && tanks.get(number).contents().isEmpty() == empty && accepts(number, fluid)) {
                left -= tanks.get(number).insert(fluid, left, simulate);
            }
        }
        return Math.max(0, amount) - left;
    }

    @Override
    public int extract(int tank, Id fluid, int amount, boolean simulate) {
        int left = Math.max(0, amount);
        for (int number = 0; number < tanks.size() && left > 0; number++) {
            if ((tank == ANY || tank == number) && canExtract(number)) {
                left -= tanks.get(number).extract(fluid, left, simulate);
            }
        }
        return Math.max(0, amount) - left;
    }

    @Override
    public void committed() {
        owner.host.markChanged();
    }
}
