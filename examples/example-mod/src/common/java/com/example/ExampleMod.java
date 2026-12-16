package com.example;

import dev.crossforge.api.Handle;
import dev.crossforge.api.ModContext;
import dev.crossforge.api.ModInitializer;
import dev.crossforge.api.event.ItemUseContext;
import dev.crossforge.api.event.UseResult;
import dev.crossforge.api.item.DataKey;
import dev.crossforge.api.item.DataType;
import dev.crossforge.api.registry.BlockDef;
import dev.crossforge.api.registry.BlockMaterial;
import dev.crossforge.api.registry.CreativeTab;
import dev.crossforge.api.registry.CrossItem;
import dev.crossforge.api.registry.ItemDef;
import dev.crossforge.api.registry.Registrar;
import dev.crossforge.api.world.CrossSound;
import dev.crossforge.api.world.SoundCategory;

/**
 * テストMOD。ハンマーは右クリックで音を鳴らし、耐久を減らし、使用回数を ItemStack に保存する。
 * 鐘のブロックは、ハンマーで叩いたときだけ鳴る。
 */
public final class ExampleMod implements ModInitializer {
    public static final String MOD_ID = "examplemod";

    private DataKey<Integer> uses;

    @Override
    public void onInitialize(ModContext ctx) {
        Registrar r = ctx.module(Registrar.class);
        uses = r.dataKey("uses", DataType.INT, 0);
        Handle<CrossSound> clang = r.sound("copper_hammer_use");
        Handle<CrossSound> ring = r.sound("copper_bell_ring");

        Handle<CrossItem> hammer = r.item("copper_hammer", ItemDef.create()
                .durability(128)
                .creativeTab(CreativeTab.TOOLS)
                .onUse(use -> {
                    if (use.isClientWorld()) return UseResult.SUCCESS;
                    strike(use);
                    use.world().playSound(use.player().position(), clang, SoundCategory.PLAYERS, 1.0f, 1.0f);
                    return UseResult.SUCCESS;
                }));

        r.block("copper_bell", BlockDef.create(BlockMaterial.METAL)
                .strength(3.0f, 6.0f)
                .creativeTab(CreativeTab.DECORATIONS)
                .onUse(use -> {
                    if (!use.stack().itemId().equals(hammer.id())) return UseResult.PASS;
                    if (use.isClientWorld()) return UseResult.SUCCESS;
                    strike(use);
                    use.world().playSound(use.position().center(), ring, SoundCategory.BLOCKS, 2.0f, 1.0f);
                    return UseResult.SUCCESS;
                }));
    }

    private void strike(ItemUseContext use) {
        use.stack().set(uses, use.stack().get(uses) + 1);
        use.stack().damage(1, use.player());
    }
}
