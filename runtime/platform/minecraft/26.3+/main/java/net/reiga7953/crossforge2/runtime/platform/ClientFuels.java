package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.storage.loot.predicates.ExplosionCondition;
import net.minecraft.world.level.storage.loot.predicates.LootPredicates;
import net.minecraft.world.level.storage.loot.providers.number.ints.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import net.minecraft.world.level.storage.loot.providers.number.ints.Quotient;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

/**
 * ほかのサーバーに接続しただけのクライアントでの、燃える時間。26.3 からは、燃料かどうかはアイテムと一緒に届くが、
 * 時間の式はサーバーのデータパックにあって届かない。そのため、バニラの初めの値で答える。
 */
final class ClientFuels {
    /** 式の割る数は、かまどの種類で変わる。ふつうのかまどでは 1 なので、条件は調べず、形だけを置く。 */
    private static final HolderLookup.RegistryLookup<ContextIntProvider> DEFAULTS = new RegistrySetBuilder()
            .add(Registries.PREDICATE, context -> context.register(LootPredicates.FAST_FURNACE, ExplosionCondition.survivesExplosion().build()))
            .add(Registries.CONTEXT_INT_PROVIDER, ContextIntProviders::bootstrap)
            .build(RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY))
            .lookupOrThrow(Registries.CONTEXT_INT_PROVIDER);

    private ClientFuels() {
    }

    /** 燃料でなければ 0。バニラに無い式の燃料は、燃料であることだけが分かるように 1。 */
    static int burnTime(ItemStack stack) {
        CookingFuel fuel = stack.get(DataComponents.COOKING_FUEL);
        if (fuel == null) {
            return 0;
        }
        return switch (fuel.burnTime()) {
            case ResolvableInt.Constant constant -> constant.value();
            case ResolvableInt.Reference reference -> DEFAULTS.get(reference.key()).map(found -> normal(found.value())).orElse(1);
        };
    }

    private static int normal(ContextIntProvider time) {
        return time instanceof Quotient quotient && quotient.left().value() instanceof ConstantValue value ? value.value() : 1;
    }
}
