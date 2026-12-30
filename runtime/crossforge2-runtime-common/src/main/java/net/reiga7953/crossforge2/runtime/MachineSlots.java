package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.blockentity.SlotsDef;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.blockentity.TankDef;
import net.reiga7953.crossforge2.api.recipe.MachineIo;
import net.reiga7953.crossforge2.runtime.Recipe.FluidIngredient;
import net.reiga7953.crossforge2.runtime.Recipe.FluidResult;

import java.util.ArrayList;
import java.util.List;

/** {@link MachineIo} を、1 つのブロックエンティティの枠とタンクに当てはめたもの。素材の枠は、続き番号で数える。 */
final class MachineSlots {
    private final BlockEntityInstance owner;
    private final List<Inventory> inventories = new ArrayList<>();
    private final List<FluidTank> tanks = new ArrayList<>();

    MachineSlots(BlockEntityInstance owner, MachineIo io) {
        this.owner = owner;
        for (SlotsDef slots : io.slots()) {
            inventories.add(owner.inventory(slots));
        }
        for (TankDef tank : io.tanks()) {
            tanks.add(owner.tank(tank));
        }
    }

    /** いまの中身。枠の配列のあとに、タンクの中身を並べる。どれも書き換えられないので、同じ実体なら中身も同じ。変えたあとで {@link #restore} に渡すと、元に戻る。 */
    Object[] contents() {
        Object[] contents = new Object[inventories.size() + tanks.size()];
        for (int i = 0; i < contents.length; i++) {
            contents[i] = i < inventories.size() ? inventories.get(i).contents() : tanks.get(i - inventories.size()).contents();
        }
        return contents;
    }

    void restore(Object[] contents) {
        for (int i = 0; i < contents.length; i++) {
            if (i < inventories.size()) {
                inventories.get(i).restore((CrossItemStack[]) contents[i]);
            } else {
                tanks.get(i - inventories.size()).restore((FluidTank.Contents) contents[i]);
            }
        }
    }

    /** その液体が足りる、素材のタンク。無ければ null。 */
    FluidTank source(FluidIngredient ingredient) {
        for (FluidTank tank : tanks) {
            if (!tank.def.isOutput() && tank.extract(ingredient.fluid(), ingredient.amount(), true) == ingredient.amount()) {
                return tank;
            }
        }
        return null;
    }

    /** 液体の素材を減らす。足りることは、先に確かめておく。 */
    void drain(List<FluidIngredient> ingredients) {
        for (FluidIngredient ingredient : ingredients) {
            if (ingredient.consume()) {
                source(ingredient).extract(ingredient.fluid(), ingredient.amount(), false);
            }
        }
    }

    /** 同じ液体のタンク、空のタンクの順に入れる。全部入らなければ、途中まで入れたまま false を返す。 */
    boolean fill(List<FluidResult> results) {
        for (FluidResult result : results) {
            int left = fill(result.fluid(), result.amount(), false);
            if (left > 0 && fill(result.fluid(), left, true) > 0) {
                return false;
            }
        }
        return true;
    }

    /** @return 入らなかった量 */
    private int fill(Id fluid, int amount, boolean empty) {
        int left = amount;
        for (FluidTank tank : tanks) {
            if (tank.def.isOutput() && tank.contents().isEmpty() == empty) {
                left -= tank.insert(fluid, left, false);
            }
        }
        return left;
    }

    /** 素材の枠の中身。書き換えてはいけない。 */
    List<CrossItemStack> inputs() {
        List<CrossItemStack> inputs = new ArrayList<>();
        for (Inventory inventory : inventories) {
            for (int slot = 0; slot < inventory.def.size(); slot++) {
                if (!inventory.def.isOutput(slot)) {
                    inputs.add(inventory.contents()[slot]);
                }
            }
        }
        return inputs;
    }

    /** @param input {@link #inputs} の番号 */
    void take(int input, int count) {
        int number = 0;
        for (Inventory inventory : inventories) {
            for (int slot = 0; slot < inventory.def.size(); slot++) {
                if (!inventory.def.isOutput(slot) && number++ == input) {
                    inventory.extract(slot, count, false);
                    return;
                }
            }
        }
    }

    /** 同じアイテムの枠、空の枠の順に入れる。全部入らなければ、途中まで入れたまま false を返す。 */
    boolean put(List<CrossItemStack> stacks) {
        for (CrossItemStack stack : stacks) {
            int left = put(stack, stack.count(), false);
            if (left > 0 && put(stack, left, true) > 0) {
                return false;
            }
        }
        return true;
    }

    /** @return 入らなかった数 */
    private int put(CrossItemStack stack, int count, boolean empty) {
        int left = count;
        for (Inventory inventory : inventories) {
            for (int slot = 0; slot < inventory.def.size() && left > 0; slot++) {
                if (inventory.def.isOutput(slot) && inventory.contents()[slot].isEmpty() == empty) {
                    left -= inventory.insert(slot, owner.type.stacks.copy(stack, left), false);
                }
            }
        }
        return left;
    }
}
