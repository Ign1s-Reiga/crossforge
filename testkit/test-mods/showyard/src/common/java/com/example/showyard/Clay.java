package com.example.showyard;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.ModContext;
import net.reiga7953.crossforge2.api.Target;
import net.reiga7953.crossforge2.api.event.BlockUseContext;
import net.reiga7953.crossforge2.api.event.ItemUseContext;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.modern.AttachmentDef;
import net.reiga7953.crossforge2.api.modern.Attachments;
import net.reiga7953.crossforge2.api.modern.PlayerAttachment;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.BlockSound;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.api.registry.Placement;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.registry.ToolTier;
import net.reiga7953.crossforge2.api.registry.ToolType;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.CrossSound;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.api.world.SoundCategory;

import java.util.Arrays;

/** 粘土の玉、粘土のタイル、右クリックで向きの変わる重い箱と、MOD 自身についての命令。手順は TckNature、TckMachines、TckClientLiving にある。 */
final class Clay {
    private final ModContext ctx;
    /** その人が、湿った粘土をこねた回数。 */
    private final PlayerAttachment<Integer> kneaded;
    /** 使った手。使っていなければ none。 */
    private final DataKey<String> hand;
    final Handle<CrossSound> squelch;

    Clay(ModContext ctx, Nature nature) {
        this.ctx = ctx;
        kneaded = ctx.module(Attachments.class).player("kneaded", AttachmentDef.create(DataType.INT, 0));
        Registrar r = ctx.module(Registrar.class);
        hand = r.dataKey("hand", DataType.STRING, "none");
        squelch = r.sound("squelch");
        String side = ctx.physicalSide().name();
        ItemDef wet = ItemDef.create().maxStackSize(16).tooltip("item.showyard.clay.side", stack -> Arrays.asList(side)).onUse(use -> {
            if (!use.isClientWorld()) {
                use.stack().set(hand, use.hand().name());
                kneaded.set(use.player(), kneaded.get(use.player()) + 1);
                use.world().playSound(use.player().position(), squelch, SoundCategory.PLAYERS, 1, 1);
            }
            return UseResult.CONSUME;
        });
        // 乾くと、こねられない
        ItemDef dry = wet.copy().onUse(use -> {
            if (!use.isClientWorld()) {
                use.stack().set(hand, use.hand().name());
            }
            return UseResult.FAIL;
        });
        nature.items.put("wet_clay", r.item("wet_clay", wet));
        nature.items.put("dry_clay", r.item("dry_clay", dry));

        BlockDef tile = BlockDef.create(BlockMaterial.STONE).strength(2.0f, 3.0f)
                .sound(BlockSound.WOOL).tool(ToolType.SHOVEL).toolTier(ToolTier.IRON).requiresTool(true);
        BlockDef crate = tile.copy().sound(BlockSound.METAL).tool(ToolType.AXE)
                .facing(Machines.DIRECTION, Placement.CLICKED_FACE).onUse(Clay::turn);
        r.block("tile", tile);
        r.block("crate_heavy", crate);
    }

    /** 横向きなら時計回りに、上下なら逆さに変える。 */
    private static UseResult turn(BlockUseContext use) {
        if (!use.isClientWorld()) {
            CrossBlockState state = use.world().blockState(use.position()).get();
            Direction front = state.get(Machines.DIRECTION);
            use.world().setBlockState(use.position(), state.with(Machines.DIRECTION, front.isHorizontal() ? front.clockwise() : front.opposite()));
        }
        return UseResult.SUCCESS;
    }

    /** @return ここに無い命令なら null */
    String run(ItemUseContext use, String command) {
        switch (command) {
            case "modId":
                return ctx.modId();
            case "target":
                Target target = ctx.target();
                return target.loader() + "-" + target.minecraftVersion();
            case "kneaded":
                return String.valueOf(kneaded.get(use.player()));
            default:
                return null;
        }
    }
}
