package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.gear.GearDef;
import net.reiga7953.crossforge2.api.gear.GearStats;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.registry.ToolType;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.spi.CrossForgeBackend;
import net.reiga7953.crossforge2.spi.EntityBackend;
import net.reiga7953.crossforge2.spi.GearBackend;
import net.reiga7953.crossforge2.spi.GearCore;
import net.reiga7953.crossforge2.spi.GearState;

import java.util.Optional;

/** 登録された道具か武器 1 種類。 */
final class GearType implements GearCore {
    private final Id id;
    private final GearDef def;
    private final CrossForgeRuntime runtime;
    private final CrossForgeBackend backend;

    /** @param def ほかから変えられない写し */
    GearType(Id id, GearDef def, CrossForgeRuntime runtime) {
        this.id = id;
        this.def = def;
        this.runtime = runtime;
        this.backend = runtime.backend();
    }

    @Override
    public Optional<ToolType> tool() {
        return def.toolType();
    }

    @Override
    public boolean changesDrops() {
        return def.dropHandler() != null;
    }

    @Override
    public GearState state(CrossItemStack stack) {
        return runtime.readStack(id, "GearDef.stats", stack, def.statsFunction())
                .flatMap(found -> found)
                .map(GearType::state).orElse(GearState.UNUSABLE);
    }

    private static GearState state(GearStats stats) {
        return new GearState(true, stats.uses(), stats.miningSpeed(), stats.tier().map(tier -> tier.ordinal() + 1).orElse(0),
                stats.attackDamage() - 1.0, stats.attackSpeed() - 4.0);
    }

    int usesLeft(CrossItemStack stack) {
        GearState state = state(stack);
        return state.valid() ? state.uses() - state.clamp(gear().rawDamage(stack)) : 0;
    }

    @Override
    public boolean wear(CrossItemStack stack, int amount) {
        GearState state = state(stack);
        if (!state.valid() || amount == 0) {
            return false;
        }
        int before = state.clamp(gear().rawDamage(stack));
        int after = state.clamp((long) before + amount);
        gear().setRawDamage(stack, after);
        return state.works(before) && !state.works(after);
    }

    private boolean works(CrossItemStack stack) {
        GearState state = state(stack);
        return state.works(state.clamp(gear().rawDamage(stack)));
    }

    private GearBackend gear() {
        return backend.gear().get();
    }

    @Override
    public void hit(CrossItemStack stack, CrossPlayer player, EntityBackend.LivingHost target, CrossWorld world, boolean creative) {
        if (!works(stack)) {
            return;
        }
        if (!creative) {
            wear(stack, tool().isPresent() ? 2 : 1);
        }
        if (def.hitHandler() != null) {
            try (EventScope scope = runtime.newScope()) {
                def.hitHandler().hit(SimpleGearContext.hit(scope, player, stack, runtime.living(scope, target), world));
            }
        }
    }

    @Override
    public void mined(CrossItemStack stack, CrossPlayer player, CrossWorld world, BlockPosition position, CrossBlockState state, boolean instant) {
        if (!works(stack)) {
            return;
        }
        if (!instant) {
            wear(stack, tool().isPresent() ? 1 : 2);
        }
        if (def.minedHandler() != null) {
            try (EventScope scope = runtime.newScope()) {
                def.minedHandler().mined(SimpleGearContext.mined(scope, player, stack, world, position, state));
            }
        }
    }

    @Override
    public CrossItemStack drop(CrossItemStack tool, CrossWorld world, BlockPosition position, CrossBlockState state, CrossItemStack drop) {
        if (def.dropHandler() == null || !works(tool)) {
            return drop;
        }
        CrossItemStack changed;
        try (EventScope scope = runtime.newScope()) {
            // 渡したものを書き替えてから null を返しても、元の物が落ちるように、写しを渡す
            changed = (CrossItemStack) EventScope.unwrap(def.dropHandler().change(SimpleGearContext.drop(scope, tool, world, position, state),
                    scope.bind(CrossItemStack.class, backend.stacks().copy(drop, drop.count()))));
        }
        if (changed != null && (changed.isEmpty() || changed.count() <= backend.stacks().maxStackSize(changed))) {
            return changed;
        }
        runtime.warnUnreadable(id, "GearDef.changeDrops が、" + (changed == null ? "null" : "1 つの枠に重ねられる数を超えるもの") + "を返しました。元の物を落とします");
        return drop;
    }
}
