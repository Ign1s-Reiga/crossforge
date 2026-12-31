package com.example.showyard;

import net.reiga7953.crossforge2.api.ModContext;
import net.reiga7953.crossforge2.api.gear.Gear;
import net.reiga7953.crossforge2.api.gear.GearDef;
import net.reiga7953.crossforge2.api.gear.GearStats;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.recipe.Recipes;
import net.reiga7953.crossforge2.api.registry.CreativeTab;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.registry.ToolTier;
import net.reiga7953.crossforge2.api.registry.ToolType;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Direction;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** 性能が 1 つの値で決まる、道具と剣。手順は TckGear と TckClientGear にある。 */
final class Tools {
    private static final List<GearStats> STATS = Arrays.asList(
            GearStats.create(3).miningSpeed(2).attackDamage(2).attackSpeed(1),
            GearStats.create(5).miningSpeed(4).tier(ToolTier.STONE).attackDamage(3.5f).attackSpeed(1.2f),
            GearStats.create(250).miningSpeed(6).tier(ToolTier.IRON).attackDamage(6).attackSpeed(1.6f),
            GearStats.create(1500).miningSpeed(8).tier(ToolTier.DIAMOND).attackDamage(9));
    private static final List<Integer> COLORS = Arrays.asList(0xFF4040, 0x40FF40, 0x4040FF, 0xFFFF40);
    private static final int GRIP = 0x8A5A2B;

    /** 0 から 3 は {@link #STATS} の順。4 は空、5 は例外、6 は null。 */
    private final DataKey<Integer> level;
    /** 呼ばれた処理。順に書き足す。 */
    private final DataKey<String> calls;

    Tools(ModContext ctx) {
        Registrar r = ctx.module(Registrar.class);
        level = r.dataKey("gear_level", DataType.INT, 0);
        calls = r.dataKey("gear_calls", DataType.STRING, "");
        ctx.capabilities().ifUsable("gear.tool", () -> {
            Gear gear = ctx.module(Gear.class);
            ItemDef item = ItemDef.create().creativeTab(CreativeTab.TOOLS_AND_UTILITIES);
            if (ctx.capabilities().isUsable("item.colors")) {
                item.colors(stack -> stack.get(level) < COLORS.size() ? Arrays.asList(GRIP, COLORS.get(stack.get(level))) : Collections.emptyList());
            }
            gear.gear("gear_sword", item.copy().creativeTab(CreativeTab.COMBAT), define(GearDef.sword()));
            GearDef pickaxe = define(GearDef.tool(ToolType.PICKAXE));
            if (ctx.capabilities().isUsable("gear.drops")) {
                Recipes recipes = ctx.module(Recipes.class);
                pickaxe.changeDrops((context, drop) -> {
                    // 書いても、掘った道具には残らない
                    context.stack().set(calls, "dropped");
                    if (context.state().block().toString().equals("minecraft:gravel")) {
                        drop.shrink(drop.count());
                    }
                    // 金ブロックの上の土も、何も落とさない
                    if (context.state().block().path().equals("dirt")
                            && context.world().blockState(context.position().offset(Direction.DOWN)).get().block().path().equals("gold_block")) {
                        drop.shrink(drop.count());
                    }
                    return recipes.smeltingResult(context.world(), drop).orElse(drop);
                });
            }
            gear.gear("gear_pickaxe", item, pickaxe);
            for (ToolType tool : Arrays.asList(ToolType.AXE, ToolType.SHOVEL, ToolType.HOE)) {
                gear.gear("gear_" + tool.name().toLowerCase(Locale.ROOT), item, define(GearDef.tool(tool)));
            }
        });
    }

    private GearDef define(GearDef gear) {
        return gear.stats(this::stats)
                .onHit(hit -> log(hit.stack(), "hit " + hit.target().typeId() + " " + hit.target().health() + by(hit.player(), hit.world())))
                .onMined(mined -> log(mined.stack(), "mined " + mined.state().block() + " " + mined.position() + by(mined.player(), mined.world())));
    }

    private static String by(CrossPlayer player, CrossWorld world) {
        return " by " + player.name() + " on " + Machines.side(world);
    }

    private Optional<GearStats> stats(CrossItemStack stack) {
        switch (stack.get(level)) {
            case 4:
                return Optional.empty();
            case 5:
                throw new IllegalStateException("適合性テストがわざと出した例外です");
            case 6:
                return null;
            default:
                return Optional.of(STATS.get(stack.get(level)));
        }
    }

    private void log(CrossItemStack stack, String call) {
        String before = stack.get(calls);
        stack.set(calls, before.isEmpty() ? call : before + ", " + call);
    }
}
