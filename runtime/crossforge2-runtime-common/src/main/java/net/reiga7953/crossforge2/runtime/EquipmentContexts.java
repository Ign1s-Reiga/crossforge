package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.entity.CrossLiving;
import net.reiga7953.crossforge2.api.equipment.BonusKind;
import net.reiga7953.crossforge2.api.equipment.BreakingContext;
import net.reiga7953.crossforge2.api.equipment.EquipmentBonus;
import net.reiga7953.crossforge2.api.equipment.EquipmentSlot;
import net.reiga7953.crossforge2.api.equipment.KillContext;
import net.reiga7953.crossforge2.api.equipment.SpawnContext;
import net.reiga7953.crossforge2.api.equipment.StrikeContext;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.spi.EquipmentBackend;
import net.reiga7953.crossforge2.spi.StackBackend;

import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.function.Predicate;

/** 装備の処理に渡す文脈。窓口は、呼び出し側が範囲に結び付けておく。 */
final class EquipmentContexts {
    private EquipmentContexts() {
    }

    record Strike(CrossPlayer player, CrossItemStack stack, CrossLiving target, float damage) implements StrikeContext {
    }

    record Breaking(CrossPlayer player, CrossItemStack stack, CrossWorld world, BlockPosition position, CrossBlockState state,
                    Predicate<BlockPosition> also) implements BreakingContext {
        @Override
        public boolean mineAlso(BlockPosition at) {
            return also.test(Objects.requireNonNull(at, "position"));
        }
    }

    record Kill(CrossPlayer player, CrossItemStack stack, CrossLiving target, EquipmentBackend.KillHost host) implements KillContext {
        @Override
        public void gatherDrops() {
            host.gatherDrops();
        }

        @Override
        public void addExperience(int points) {
            if (points < 1 || points > 1_000) {
                throw new IllegalArgumentException("足す経験値は 1 から 1000 です: " + points);
            }
            host.addExperience(points);
        }
    }

    static final class Spawn implements SpawnContext {
        private final EventScope scope;
        private final StackBackend stacks;
        private final CrossLiving living;
        private final CrossWorld world;
        private final Random random;
        private final EquipmentBackend.SpawnHost host;

        Spawn(EventScope scope, StackBackend stacks, CrossLiving living, CrossWorld world, long seed, EquipmentBackend.SpawnHost host) {
            this.scope = scope;
            this.stacks = stacks;
            this.living = living;
            this.world = world;
            this.random = new Random(seed);
            this.host = host;
        }

        @Override
        public CrossLiving living() {
            return living;
        }

        @Override
        public CrossWorld world() {
            return world;
        }

        @Override
        public Random random() {
            return random;
        }

        @Override
        public CrossItemStack equipment(EquipmentSlot slot) {
            return scope.bind(CrossItemStack.class, host.equipment(Objects.requireNonNull(slot, "slot")));
        }

        @Override
        public void setEquipment(EquipmentSlot slot, CrossItemStack stack, boolean alwaysDrops) {
            CrossItemStack raw = (CrossItemStack) EventScope.unwrap(stack);
            host.setEquipment(Objects.requireNonNull(slot, "slot"), stacks.copy(raw, raw.count()), alwaysDrops);
        }

        @Override
        public void addBonus(EquipmentBonus bonus) {
            if (bonus.kind() == BonusKind.MINING_SPEED) {
                throw new IllegalArgumentException("掘る速さは、敵には足せません");
            }
            host.addBonus(bonus.kind(), bonus.amount());
        }

        @Override
        public void setName(String key) {
            host.setName(new TranslatedText(key, List.of()).key());
        }
    }
}
