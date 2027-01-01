package com.example.showyard;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.ModContext;
import net.reiga7953.crossforge2.api.blockentity.BlockEntities;
import net.reiga7953.crossforge2.api.blockentity.BlockEntityDef;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntityType;
import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.blockentity.PortMode;
import net.reiga7953.crossforge2.api.blockentity.SlotsDef;
import net.reiga7953.crossforge2.api.event.BlockUseContext;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.network.MessageCodec;
import net.reiga7953.crossforge2.api.network.MessageReader;
import net.reiga7953.crossforge2.api.network.MessageToServer;
import net.reiga7953.crossforge2.api.network.Networking;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.BlockShape;
import net.reiga7953.crossforge2.api.registry.CreativeTab;
import net.reiga7953.crossforge2.api.registry.CrossBlock;
import net.reiga7953.crossforge2.api.registry.Placement;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.structure.BlockMatch;
import net.reiga7953.crossforge2.api.structure.StructurePattern;
import net.reiga7953.crossforge2.api.structure.StructureResult;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.BlockProperty;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Direction;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** 隣とつながるブロック。隣に合わせて形を変える管（pipe）と、1 つの面だけに信号を出し、アイテムを持たないブロック（signal と、同じ中身の signal_copy）。 */
final class Links {
    /** 置いた人の名前。クライアントにも届く。 */
    static final DataField<String> OWNER = DataField.of("owner", DataType.STRING, "none").synced();
    static final DataField<Integer> CALLS = DataField.of("calls", DataType.INT, 0);
    /** 信号の強さ。クライアントにも届く。 */
    static final DataField<Integer> STRENGTH = DataField.of("strength", DataType.INT, 0).validIf(n -> n >= 0 && n <= 15).synced();
    /** どの面からも出し入れできない枠。 */
    static final SlotsDef HIDDEN = SlotsDef.create("hidden", 1).connect((be, side) -> PortMode.NONE);

    private final Handle<CrossBlockEntityType> pipe;
    private final StructurePattern structure;
    /** クライアントで読めた値を、サーバーに知らせる。 */
    private final MessageToServer<String> seen;

    /** @param sides 6 面の接続。{@link Direction} の順 */
    Links(ModContext ctx, Map<Direction, BlockProperty<Boolean>> sides, Consumer<String> log) {
        Registrar r = ctx.module(Registrar.class);
        BlockEntities entities = ctx.module(BlockEntities.class);
        seen = ctx.module(Networking.class).toServer("seen", MessageCodec.of((value, out) -> out.writeString(value), MessageReader::readString),
                (value, use) -> log.accept(value));

        BlockShape shape = BlockShape.box(6, 6, 6, 10, 10, 10)
                .and(sides.get(Direction.DOWN), 6, 0, 6, 10, 6, 10).and(sides.get(Direction.UP), 6, 10, 6, 10, 16, 10)
                .and(sides.get(Direction.NORTH), 6, 6, 0, 10, 10, 6).and(sides.get(Direction.SOUTH), 6, 6, 10, 10, 10, 16)
                .and(sides.get(Direction.WEST), 0, 6, 6, 6, 10, 10).and(sides.get(Direction.EAST), 10, 6, 6, 16, 10, 10);
        BlockDef pipeDef = BlockDef.create(BlockMaterial.METAL).creativeTab(CreativeTab.FUNCTIONAL_BLOCKS).shape(shape);
        sides.values().forEach(pipeDef::property);
        Handle<CrossBlock> pipeBlock = r.block("pipe", pipeDef);
        Machines.REPLACEMENTS.put("pipe", pipeBlock);
        pipe = entities.attach(pipeBlock, BlockEntityDef.create().data(OWNER, CALLS)
                .onPlaced((be, player) -> be.set(OWNER, player.name()))
                .onLoad(be -> connect(be, sides))
                .onNeighborChanged(be -> {
                    be.set(CALLS, be.get(CALLS) + 1);
                    connect(be, sides);
                }));
        Machines.TYPES.add(pipe);
        for (String name : Arrays.asList("signal", "signal_copy")) {
            Handle<CrossBlock> block = r.block(name, BlockDef.create(BlockMaterial.METAL).withoutItem()
                    .facing(Machines.DIRECTION, Placement.CLICKED_FACE).onUse(this::use));
            Machines.TYPES.add(entities.attach(block, BlockEntityDef.create().data(OWNER, CALLS, STRENGTH).items(HIDDEN)
                    .redstoneOutput((be, side) -> side == be.state().get(Machines.DIRECTION) ? be.get(STRENGTH) : 0)));
            Machines.REPLACEMENTS.put(name, block);
        }

        Handle<CrossBlock> lamp = Machines.REPLACEMENTS.get("lamp");
        BlockMatch bricks = BlockMatch.block(r.vanillaBlock("cf:stone_bricks"));
        BlockMatch gold = BlockMatch.block(r.vanillaBlock("cf:gold_block"));
        structure = StructurePattern.create()
                .layer("BCB", "BBB", "BBB")
                .layer("BBB", "BAB", "B?B").repeat(1, 2)
                .layer("NNN", "NNN", "NNN")
                .where('B', bricks.or(gold)).where('A', BlockMatch.air()).where('?', BlockMatch.any())
                // 屋根には、点いた lamp もはめられる
                .where('N', BlockMatch.block(r.vanillaBlock("cf:nether_bricks"))
                        .or(BlockMatch.where(state -> lamp.get().matches(state) && state.get(Machines.LIT))))
                .count(gold, 0, 1)
                .controller('C');
    }

    /** クライアントで読めた値を知らせ、サーバーでは手のものをしまう。 */
    private UseResult use(BlockUseContext use) {
        CrossBlockEntity be = Machines.find(use.world(), use.position());
        if (!use.isClientWorld()) {
            use.stack().shrink(be.items(HIDDEN).insert(0, use.stack()));
        } else if (be != null) {
            seen.send(be.get(OWNER) + ":" + be.get(STRENGTH) + ":" + be.get(CALLS));
        }
        return UseResult.SUCCESS;
    }

    /** 6 面をまとめて 1 回で変える。 */
    private void connect(CrossBlockEntity be, Map<Direction, BlockProperty<Boolean>> sides) {
        CrossBlockState state = be.state();
        for (Direction side : Direction.values()) {
            boolean joined = pipe.get().at(be.world(), be.position().offset(side)).isPresent() || be.itemPort(side).isPresent();
            state = state.with(sides.get(side), joined);
        }
        be.world().setBlockState(be.position(), state);
    }

    /** 正面を北にして調べる。 */
    String check(CrossWorld world, BlockPosition controller) {
        StructureResult result = structure.check(world, controller, Direction.NORTH);
        return result.status() + " " + result.mismatch().map(pos -> (pos.x() - controller.x()) + "," + (pos.y() - controller.y()) + "," + (pos.z() - controller.z()))
                .orElse("-") + " " + result.positions().values().stream().mapToInt(List::size).sum();
    }
}
