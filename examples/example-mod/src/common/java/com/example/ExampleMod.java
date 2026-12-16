package com.example;

import dev.crossforge.api.Handle;
import dev.crossforge.api.ModContext;
import dev.crossforge.api.ModInitializer;
import dev.crossforge.api.event.UseResult;
import dev.crossforge.api.item.CrossItemStack;
import dev.crossforge.api.item.DataKey;
import dev.crossforge.api.item.DataType;
import dev.crossforge.api.registry.CreativeTab;
import dev.crossforge.api.registry.ItemDef;
import dev.crossforge.api.registry.Registrar;
import dev.crossforge.api.world.CrossSound;
import dev.crossforge.api.world.SoundCategory;

/**
 * MVP のテストMOD。右クリックで音を鳴らし、耐久を減らし、使用回数を ItemStack に保存する。
 */
public final class ExampleMod implements ModInitializer {
    public static final String MOD_ID = "examplemod";

    @Override
    public void onInitialize(ModContext ctx) {
        Registrar r = ctx.module(Registrar.class);
        final DataKey<Integer> uses = r.dataKey("uses", DataType.INT, 0);
        final Handle<CrossSound> clang = r.sound("copper_hammer_use");

        r.item("copper_hammer", ItemDef.create()
                .durability(128)
                .creativeTab(CreativeTab.TOOLS)
                .onUse(use -> {
                    if (use.isClientWorld()) return UseResult.SUCCESS;
                    CrossItemStack stack = use.stack();
                    stack.set(uses, stack.get(uses) + 1);
                    stack.damage(1, use.player());
                    use.world().playSound(use.player().position(), clang, SoundCategory.PLAYERS, 1.0f, 1.0f);
                    return UseResult.SUCCESS;
                }));
    }
}
