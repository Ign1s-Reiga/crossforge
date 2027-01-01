package com.example.showyard;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.ModContext;
import net.reiga7953.crossforge2.api.blockentity.Beam;
import net.reiga7953.crossforge2.api.blockentity.BlockEntities;
import net.reiga7953.crossforge2.api.blockentity.BlockEntityDef;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntityType;
import net.reiga7953.crossforge2.api.blockentity.ItemStorage;
import net.reiga7953.crossforge2.api.entity.CrossEffect;
import net.reiga7953.crossforge2.api.entity.CrossLiving;
import net.reiga7953.crossforge2.api.entity.Entities;
import net.reiga7953.crossforge2.api.event.ItemUseContext;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.api.fluid.FluidDef;
import net.reiga7953.crossforge2.api.fluid.Fluids;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.CreativeTab;
import net.reiga7953.crossforge2.api.registry.CrossItem;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.values.ValueTable;
import net.reiga7953.crossforge2.api.values.Values;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.api.worlddata.ChunkData;
import net.reiga7953.crossforge2.api.worlddata.WorldData;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** 傷む道具、スタックを作ること、独自の液体、鉱脈、空、体の効果、光線、チャンクごとの値、値の表。手順は TckNature にある。 */
final class Nature {
    private static final int INTERVAL = 20;

    private final Entities entities;
    /** 命令 make で作れるアイテム。 */
    final Map<String, Handle<CrossItem>> items = new HashMap<>();
    /** 作ったスタックに付けるデータ。 */
    private final DataKey<String> mark;
    private final Map<String, Handle<CrossEffect>> effects = new HashMap<>();
    /** プレイヤーの名前と、onPlayerInterval に呼ばれた回数。 */
    private final Map<String, Integer> calls = new HashMap<>();
    /** 空と時刻を読めて、ブロックを壊せるか。 */
    private final boolean worlds;
    /** 光線を出すブロック。 */
    private final Handle<CrossBlockEntityType> lens;
    private final ChunkData<Integer> field;
    private final ValueTable worth;

    /** 使えないターゲットでも、レシピとブロックの名前は同じにする。 */
    Nature(ModContext ctx) {
        Registrar registrar = ctx.module(Registrar.class);
        ItemDef file = ItemDef.create().creativeTab(CreativeTab.TOOLS_AND_UTILITIES).durability(3);
        ctx.capabilities().ifUsable("item.damaged-by-crafting", file::damagedByCrafting);
        items.put("file", registrar.item("file", file));
        for (String name : List.of("birch_planks", "oak_planks", "charcoal")) {
            items.put(name, registrar.vanillaItem("cf:" + name));
        }
        mark = registrar.dataKey("mark", DataType.STRING, "none");
        registrar.block("vein_ore", BlockDef.create(BlockMaterial.STONE).creativeTab(CreativeTab.NATURAL_BLOCKS));
        ctx.module(Fluids.class).fluid("brine", FluidDef.create().color(0x40C0A0));
        worlds = ctx.capabilities().isUsable("world.sky") && ctx.capabilities().isUsable("world.break");
        lens = ctx.module(BlockEntities.class).attach(registrar.block("lens", BlockDef.create(BlockMaterial.METAL).creativeTab(CreativeTab.FUNCTIONAL_BLOCKS)), BlockEntityDef.create().beams());
        field = ctx.module(WorldData.class).perChunk("field", DataType.INT, 100);
        worth = ctx.module(Values.class).table("worth", "soft", "bright");
        entities = ctx.module(Entities.class);
        DataKey<String> answer = registrar.dataKey("answer", DataType.STRING, "PASS");
        DataKey<Integer> uses = registrar.dataKey("uses", DataType.INT, 0);
        DataKey<String> context = registrar.dataKey("use_context", DataType.STRING, "");
        entities.onItemUse(registrar.item("prod", ItemDef.create().creativeTab(CreativeTab.TOOLS_AND_UTILITIES)), use -> {
            if (!use.isClientWorld()) {
                use.stack().set(uses, use.stack().get(uses) + 1);
                use.stack().set(context, use.player().name() + " " + use.hand() + " " + use.target().typeId() + " " + Machines.side(use.world()));
            }
            return UseResult.valueOf(use.stack().get(answer));
        });
        if (ctx.capabilities().isUsable("entity.effect")) {
            for (String name : List.of("speed", "haste")) {
                effects.put(name, entities.vanillaEffect("cf:" + name));
            }
        }
        if (ctx.capabilities().isUsable("player.interval")) {
            entities.onPlayerInterval(INTERVAL, (world, player) -> calls.merge(player.name(), 1, Integer::sum));
        }
    }

    /** @return ここに無い命令なら null */
    String run(ItemUseContext use, String command, BlockPosition pos, String[] args) {
        CrossWorld world = use.world();
        if (!worlds && List.of("sky", "clock", "seed", "smash").contains(command)) {
            return "unsupported";
        }
        switch (command) {
            case "make":
                return make(Machines.storage(Machines.find(world, pos)), Integer.parseInt(args[0]), items.get(args[1]).get(), Integer.parseInt(args[2]));
            case "sky":
                return "sky=" + world.canSeeSky(pos) + " rain=" + world.isRaining();
            case "clock":
                return String.valueOf(world.dayTime());
            case "seed":
                return String.valueOf(world.seed());
            case "now":
                return String.valueOf(world.gameTime());
            case "field":
                if (args.length > 0) {
                    field.set(world, pos, Integer.parseInt(args[0]));
                }
                return String.valueOf(field.get(world, pos));
            case "worth":
                return (args[0].equals("item") ? worth.item(world, Id.parse(args[1])) : worth.living(world, Id.parse(args[1])))
                        .map(row -> row.name() + " " + row.values()).orElse("none");
            case "types":
                return entities.living(world, pos, Integer.parseInt(args[0])).stream().map(living -> living.typeId().toString()).sorted().collect(Collectors.joining(", "));
            case "smash":
                return String.valueOf(world.breakBlock(pos));
            case "cure":
                CrossLiving target = args[1].equals("me") ? entities.living(use.player()) : entities.living(world, pos, 1).get(0);
                target.heal(Float.parseFloat(args[0]));
                return String.valueOf(target.health());
            case "affect":
                entities.living(use.player()).addEffect(effects.get(args[0]).get(), Integer.parseInt(args[1]), Integer.parseInt(args[2]));
                return "";
            case "called":
                // 名前を渡すと、その人の回数
                Integer times = calls.remove(args.length == 0 ? use.player().name() : args[0]);
                return String.valueOf(times == null ? 0 : times);
            case "shine":
                lens.get().at(world, pos).get().setBeams(beams(pos, Integer.parseInt(args[0])));
                return "";
            default:
                return null;
        }
    }

    /** 作ったスタックにデータを付け、枠に入れる。 @return 入った数と、枠から読んだデータ */
    private String make(ItemStorage slots, int slot, CrossItem item, int count) {
        CrossItemStack made;
        try {
            made = item.stack(count);
        } catch (IllegalArgumentException e) {
            return "refused";
        }
        made.set(mark, "made");
        return made.itemId().equals(item.id()) + " " + slots.insert(slot, made) + " " + slots.get(slot).get(mark);
    }

    /** 扇の形に並ぶ、count 本の光線。色と太さが 1 本ずつ違う。 */
    private static List<Beam> beams(BlockPosition pos, int count) {
        Position from = pos.center();
        return IntStream.range(0, count).mapToObj(i -> new Beam(from, Position.of(from.x() + i - (count - 1) / 2.0, from.y() + 5, from.z()),
                i % 2 == 0 ? 0xFF4020 : 0x40A0FF, (1 + i % 4) / 16.0)).collect(Collectors.toList());
    }
}
