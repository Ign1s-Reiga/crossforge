package net.reiga7953.crossforge2.api.recipe;

import net.reiga7953.crossforge2.api.Requires;
import net.reiga7953.crossforge2.api.blockentity.SlotsDef;
import net.reiga7953.crossforge2.api.blockentity.TankDef;

import java.util.HashSet;
import java.util.List;

/**
 * レシピがどこから素材を取り、どこに完成品を入れるか。{@link SlotsDef#output} の枠と
 * {@link TankDef#output} のタンクに入れ、残りのすべての枠とタンクから取る。
 * 変わらないので、定数に置いてよい。燃料のように素材ではない枠は、別の {@link SlotsDef} に分けて、ここには渡さない。
 */
public final class MachineIo {
    private final List<SlotsDef> slots;
    private final List<TankDef> tanks;

    private MachineIo(List<SlotsDef> slots, List<TankDef> tanks) {
        this.slots = slots;
        this.tanks = tanks;
    }

    /** アイテムを使わない機械なら、何も渡さずに {@link #tanks} を続ける。 */
    public static MachineIo of(SlotsDef... slots) {
        if (new HashSet<>(List.of(slots)).size() != slots.length) {
            throw new IllegalArgumentException("インベントリを、重ならないように指定します: " + List.of(slots));
        }
        return new MachineIo(List.of(slots), List.of());
    }

    /** 液体のレシピに使うタンクを決めた、新しい MachineIo を返す。 */
    @Requires("transfer.fluid")
    public MachineIo tanks(TankDef... tanks) {
        if (new HashSet<>(List.of(tanks)).size() != tanks.length) {
            throw new IllegalArgumentException("タンクを、重ならないように指定します: " + List.of(tanks));
        }
        return new MachineIo(slots, List.of(tanks));
    }

    public List<SlotsDef> slots() {
        return slots;
    }

    public List<TankDef> tanks() {
        return tanks;
    }
}
