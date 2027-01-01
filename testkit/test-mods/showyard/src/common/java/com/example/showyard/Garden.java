package com.example.showyard;

import net.reiga7953.crossforge2.api.ModContext;
import net.reiga7953.crossforge2.api.blockentity.BlockEntities;
import net.reiga7953.crossforge2.api.blockentity.BlockEntityDef;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.CreativeTab;
import net.reiga7953.crossforge2.api.registry.Registrar;

/** 草花。手順は TckPlants と TckClientProjectiles にある。 */
final class Garden {
    private Garden() {
    }

    /** 生え方の JSON は全部のターゲットに入り、書いたブロックが要る。草花が使えないターゲットでは、ただの土として登録する。 */
    static void register(ModContext ctx) {
        BlockMaterial material = ctx.capabilities().isUsable("block.plant") && ctx.capabilities().isUsable("worldgen.plant")
                ? BlockMaterial.PLANT : BlockMaterial.DIRT;
        Registrar r = ctx.module(Registrar.class);
        r.block("sprout", BlockDef.create(material).creativeTab(CreativeTab.NATURAL_BLOCKS));
        Machines.TYPES.add(ctx.module(BlockEntities.class).attach(r.block("bloom", BlockDef.create(material).creativeTab(CreativeTab.NATURAL_BLOCKS)), BlockEntityDef.create().data(Machines.LABEL)));
    }
}
