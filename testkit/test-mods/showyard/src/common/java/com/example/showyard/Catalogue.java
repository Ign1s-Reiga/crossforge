package com.example.showyard;

import net.reiga7953.crossforge2.api.Capabilities;
import net.reiga7953.crossforge2.api.CapabilityStatus;
import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.ModContext;
import net.reiga7953.crossforge2.api.blockentity.BlockEntities;
import net.reiga7953.crossforge2.api.blockentity.BlockEntityDef;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntityType;
import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.api.item.DataType;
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
import net.reiga7953.crossforge2.api.world.CrossSound;
import net.reiga7953.crossforge2.api.world.SoundCategory;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** 全機能の一覧と、このターゲットで使えるかと、試し方を見せるブロック。手順は TckClientCatalogue にある。 */
final class Catalogue {
    /**
     * Capability の名前。並べる順。翻訳キーは {@code feature.showyard.<名前>} と、{@code .try.1}、{@code .try.2}。
     * 状態を聞くメソッドには書かない。同じメソッドにあると、CLI の検査が、確かめてから使っているものとみなして警告しなくなる。
     */
    static final String[] NAMES = {
            "core.entrypoint", "core.side", "registry.item", "registry.block.simple", "registry.block.properties", "registry.vanilla-block", "registry.tag", "registry.sound", "sound.play", "networking.message",
            "content.lang", "content.model.item", "content.model.block", "content.recipe.crafting", "content.recipe.smelting", "content.recipe.group", "worldgen.ore", "worldgen.plant", "loot.chest", "values.table",
            "item.use", "item.use.consume", "item.shrink", "item.create", "item.durability", "item.damaged-by-crafting", "item.colors", "item.tooltip", "gear.tool", "gear.drops",
            "itemdata.int", "itemdata.long", "itemdata.string", "itemdata.bool", "itemdata.default-on-item", "modern.data-attachment", "world-data.owner", "world-data.chunk", "player.actions", "player.interval",
            "block.interact", "block.state", "block.light", "block.shape", "block.plant", "blockentity.data", "blockentity.tick", "blockentity.items", "blockentity.replace", "blockentity.placed",
            "blockentity.redstone-output", "blockentity.sync", "blockentity.kept-on-item", "transfer.items", "transfer.items.read", "transfer.energy", "transfer.fluid", "registry.fluid", "screen.container", "screen.controls",
            "screen.stock", "recipe.machine", "recipe.machine.datapack", "recipe.smelting", "world.redstone", "world.fluid", "world.sky", "world.time", "world.break", "world.grow",
            "entity.living", "entity.type", "entity.item-use", "entity.attacker", "entity.ignite", "entity.effect", "entity.dropped-items", "particle.dust", "render.beam", "projectile",
            "mob.register", "mob.behavior", "mob.breed", "mob.model", "mob.spawn", "mob.stages", "mob.orders", "mob.combat", "mob.ride", "enchantment",
            "equipment.kind", "equipment.bonus", "equipment.tooltip", "equipment.strike", "equipment.breaking", "equipment.kill", "equipment.spawn"
    };
    private static final int ROWS = 10;
    private static final int PAGES = (NAMES.length + ROWS - 1) / ROWS;
    private static final int NONE = -1;
    private static final DataField<Integer> PAGE = DataField.of("page", DataType.INT, 0).validIf(page -> page >= 0 && page < PAGES);
    /** 試し方を出している機能の番号。 */
    private static final DataField<Integer> CHOSEN = DataField.of("chosen", DataType.INT, NONE);

    private final Handle<CrossSound> sound;
    private final Handle<CrossScreen> screen;

    Catalogue(ModContext ctx, Handle<CrossSound> sound) {
        this.sound = sound;
        Handle<CrossBlock> block = ctx.module(Registrar.class).block("catalogue", BlockDef.create(BlockMaterial.WOOD).creativeTab(CreativeTab.FUNCTIONAL_BLOCKS).onUse(use -> {
            if (!use.isClientWorld()) {
                open(use.player(), use.position());
            }
            return UseResult.SUCCESS;
        }));
        Handle<CrossBlockEntityType> type = ctx.module(BlockEntities.class).attach(block, BlockEntityDef.create().data(PAGE, CHOSEN));

        List<String> states = Arrays.asList("screen.showyard.catalogue.usable", "screen.showyard.catalogue.partly", "screen.showyard.catalogue.unusable");
        int[] groups = groups(ctx.capabilities());
        ScreenDef def = ScreenDef.create(320, 228);
        for (int row = 0; row < ROWS; row++) {
            int offset = row;
            def.button(8, 18 + row * 16, 226, 16, keys(""), be -> feature(be, offset), (be, player) -> choose(be, player, feature(be, offset)))
                    .choice(240, 22 + row * 16, states, be -> feature(be, offset) < NAMES.length ? groups[feature(be, offset)] : NONE);
        }
        def.choice(8, 183, Arrays.asList("screen.showyard.catalogue.hint"), be -> be.get(CHOSEN) == NONE ? 0 : NONE)
                .choice(8, 183, keys(".try.1"), be -> be.get(CHOSEN))
                .choice(8, 194, keys(".try.2"), be -> be.get(CHOSEN))
                .button(8, 206, 60, 16, Arrays.asList("screen.showyard.catalogue.previous"), be -> 0, (be, player) -> turn(be, PAGES - 1))
                .text(128, 210, "screen.showyard.catalogue.page", Arrays.asList(be -> be.get(PAGE) + 1, be -> PAGES))
                .button(252, 206, 60, 16, Arrays.asList("screen.showyard.catalogue.next"), be -> 0, (be, player) -> turn(be, 1));
        screen = ctx.module(Screens.class).screen(type, def);
    }

    /** 使えるは 0、一部だけは 1、使えないは 2。 */
    private static int[] groups(Capabilities capabilities) {
        return Stream.of(NAMES).map(capabilities::status)
                .mapToInt(status -> status == CapabilityStatus.LIMITED ? 1 : status == CapabilityStatus.UNSUPPORTED ? 2 : 0).toArray();
    }

    private static List<String> keys(String suffix) {
        return Stream.of(NAMES).map(name -> "feature.showyard." + name + suffix).collect(Collectors.toList());
    }

    /** 最後のページでは、NAMES の外の番号にもなる。 */
    private static int feature(CrossBlockEntity be, int row) {
        return be.get(PAGE) * ROWS + row;
    }

    private void choose(CrossBlockEntity be, CrossPlayer player, int feature) {
        if (feature < NAMES.length) {
            be.set(CHOSEN, feature);
            be.world().playSound(player.position(), sound, SoundCategory.PLAYERS, 1, 1);
        }
    }

    private static void turn(CrossBlockEntity be, int pages) {
        be.set(PAGE, (be.get(PAGE) + pages) % PAGES);
        be.set(CHOSEN, NONE);
    }

    private void open(CrossPlayer player, BlockPosition pos) {
        screen.get().open(player, pos);
    }
}
