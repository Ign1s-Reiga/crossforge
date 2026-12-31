package com.example.showyard;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.ModContext;
import net.reiga7953.crossforge2.api.blockentity.BlockEntities;
import net.reiga7953.crossforge2.api.blockentity.BlockEntityDef;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntityType;
import net.reiga7953.crossforge2.api.blockentity.EnergyDef;
import net.reiga7953.crossforge2.api.blockentity.SlotsDef;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.api.recipe.Recipes;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.CreativeTab;
import net.reiga7953.crossforge2.api.registry.CrossBlock;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.screen.CrossScreen;
import net.reiga7953.crossforge2.api.screen.ScreenDef;
import net.reiga7953.crossforge2.api.screen.Screens;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossPlayer;

/** int に入らない量を蓄え、画面で見せるブロック。燃料だけが入る枠もある。 */
final class Battery {
    static final EnergyDef POWER = EnergyDef.create("power", 5_000_000_000L);

    private final Handle<CrossScreen> screen;
    final Handle<CrossBlockEntityType> type;

    Battery(ModContext ctx) {
        Handle<CrossBlock> block = ctx.module(Registrar.class).block("battery", BlockDef.create(BlockMaterial.METAL).creativeTab(CreativeTab.FUNCTIONAL_BLOCKS).onUse(use -> {
            if (!use.isClientWorld()) {
                open(use.player(), use.position());
            }
            return UseResult.SUCCESS;
        }));
        Recipes recipes = ctx.module(Recipes.class);
        SlotsDef fuel = SlotsDef.create("fuel", 1).accept(0, item -> recipes.burnTime(item) > 0);
        type = ctx.module(BlockEntities.class).attach(block, BlockEntityDef.create().items(fuel).energy(POWER));
        screen = ctx.module(Screens.class).screen(type, ScreenDef.create(176, 166).energyBar(80, 17, POWER).slot(fuel, 0, 44, 35).playerInventory(8, 84));
    }

    private void open(CrossPlayer player, BlockPosition pos) {
        screen.get().open(player, pos);
    }
}
