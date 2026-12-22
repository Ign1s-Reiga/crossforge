package com.example;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.ModContext;
import net.reiga7953.crossforge2.api.ModInitializer;
import net.reiga7953.crossforge2.api.event.ItemUseContext;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.CreativeTab;
import net.reiga7953.crossforge2.api.registry.CrossItem;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.world.CrossSound;
import net.reiga7953.crossforge2.api.world.SoundCategory;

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
                .creativeTab(CreativeTab.TOOLS_AND_UTILITIES)
                .onUse(use -> {
                    if (use.isClientWorld()) return UseResult.SUCCESS;
                    strike(use);
                    use.world().playSound(use.player().position(), clang, SoundCategory.PLAYERS, 1.0f, 1.0f);
                    return UseResult.SUCCESS;
                }));

        r.block("copper_bell", BlockDef.create(BlockMaterial.METAL)
                .strength(3.0f, 6.0f)
                .creativeTab(CreativeTab.FUNCTIONAL_BLOCKS)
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
