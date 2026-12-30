package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.gear.Gear;
import net.reiga7953.crossforge2.api.gear.GearDef;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.registry.CrossItem;
import net.reiga7953.crossforge2.api.registry.ItemDef;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

/** 1 つの MOD から見た、道具と武器の入口。 */
final class SimpleGear implements Gear {
    /** アイテムを登録する。 */
    interface Items {
        Handle<CrossItem> register(String path, ItemDef item, GearDef gear);
    }

    private final CrossForgeRuntime runtime;
    private final Items items;

    SimpleGear(CrossForgeRuntime runtime, Items items) {
        this.runtime = runtime;
        this.items = items;
    }

    @Override
    public Handle<CrossItem> gear(String path, ItemDef item, GearDef gear) {
        Objects.requireNonNull(gear, "gear");
        // スタック数を書いていなければ、既定の 64 になっている
        if (item.durability() > 0 || item.maxStackSize() != 1 && item.maxStackSize() != ItemDef.create().maxStackSize()) {
            throw problem(path, "の ItemDef に、耐久かスタック数が書いてあります", "durability と maxStackSize を消します。スタック数は 1、使える回数は GearDef.stats で決まります");
        }
        if (gear.statsFunction() == null) {
            throw problem(path, "の性能がありません", "GearDef.stats に、性能を返す関数を渡します");
        }
        // ゲームに耐久のあるアイテムと思わせるための仮の値。本当の値は、スタックごとに GearCore.state で決まる
        return items.register(path, item.copy().durability(2), gear.copy());
    }

    private static CrossForgeException problem(String path, String message, String help) {
        return new CrossForgeException("CF2110", "道具 '" + path + "' " + message, help);
    }

    @Override
    public OptionalInt usesLeft(CrossItemStack stack) {
        return find(stack).map(gear -> OptionalInt.of(gear.usesLeft(raw(stack)))).orElse(OptionalInt.empty());
    }

    @Override
    public int repair(CrossItemStack stack, int uses) {
        if (uses < 0) {
            throw new IllegalArgumentException("直す回数は 0 以上です: " + uses);
        }
        return find(stack).map(gear -> {
            int before = gear.usesLeft(raw(stack));
            gear.wear(raw(stack), -uses);
            return gear.usesLeft(raw(stack)) - before;
        }).orElse(0);
    }

    private Optional<GearType> find(CrossItemStack stack) {
        return runtime.gear(stack.itemId());
    }

    private static CrossItemStack raw(CrossItemStack stack) {
        return (CrossItemStack) EventScope.unwrap(stack);
    }
}
