package com.example.showyard;

import net.reiga7953.crossforge2.api.ModContext;
import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.entity.Entities;
import net.reiga7953.crossforge2.api.event.ItemUseContext;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.mob.CrossMob;
import net.reiga7953.crossforge2.api.mob.CrossMobType;
import net.reiga7953.crossforge2.api.mob.MobBehavior;
import net.reiga7953.crossforge2.api.mob.MobDef;
import net.reiga7953.crossforge2.api.mob.Mobs;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.api.world.Position;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 独自の生き物。手順は TckMobs と TckClientMobs にある。 */
final class Flock {
    private static final DataField<String> COAT = DataField.of("coat", DataType.STRING, "faces").synced();
    private static final DataField<Integer> POWER = DataField.of("power", DataType.INT, 1);
    /** onSpawn、onBreed、onServerTick が呼ばれた回数。 */
    private static final DataField<Integer> SPAWNED = DataField.of("spawned", DataType.INT, 0);
    private static final DataField<Integer> BRED = DataField.of("bred", DataType.INT, 0);
    private static final DataField<Integer> TICKS = DataField.of("ticks", DataType.INT, 0);

    private final Entities entities;
    private final Map<String, Handle<CrossMobType>> types = new HashMap<>();
    /** 使えないターゲットでは null。 */
    private Mobs mobs;

    Flock(ModContext ctx) {
        entities = ctx.module(Entities.class);
        ctx.capabilities().ifUsable("mob.register", () -> {
            mobs = ctx.module(Mobs.class);
            MobDef fowl = MobDef.create().size(0.6, 0.9).health(12).speed(0.25)
                    .sounds("cf:entity.chicken.ambient", "cf:entity.chicken.hurt", "cf:entity.chicken.death")
                    .data(COAT, POWER, SPAWNED, BRED, TICKS)
                    .onSpawn(mob -> add(mob, SPAWNED))
                    .onServerTick(mob -> add(mob, TICKS));
            if (ctx.capabilities().isUsable("mob.breed") && ctx.capabilities().isUsable("mob.behavior")
                    && ctx.capabilities().isUsable("mob.model") && ctx.capabilities().isUsable("mob.spawn")) {
                fowl.texturedBy(COAT).behaviors(MobBehavior.values()).food("cf:wheat_seeds").onBreed((first, second, child) -> {
                    child.set(BRED, 1);
                    child.set(POWER, first.get(POWER) + second.get(POWER));
                });
            }
            types.put("fowl", mobs.mob("fowl", fowl));
            types.put("lizard", mobs.mob("lizard", fowl.copy().size(1.2, 0.6)));
        });
    }

    private static void add(CrossMob mob, DataField<Integer> count) {
        mob.set(count, mob.get(count) + 1);
    }

    /** @return ここに無い命令なら null */
    String run(ItemUseContext use, String command, BlockPosition pos, String[] args) {
        switch (command) {
            case "mobSpawn":
                return String.valueOf(mobs.spawn(use.world(), types.get(args[0]).get(), Position.of(pos.x() + 0.5, pos.y(), pos.z() + 0.5),
                        mob -> mob.set(POWER, Integer.parseInt(args[1]))));
            case "mobs":
                return find(use, pos, Integer.parseInt(args[0])).stream().map(Flock::describe).sorted().collect(Collectors.joining(", "));
            case "mobStands":
                return nearest(use, pos).world().blockState(pos.offset(Direction.DOWN)).get().block().toString();
            case "mobAge":
                CrossMob aged = nearest(use, pos);
                if (args.length > 0) {
                    aged.setAge(Integer.parseInt(args[0]));
                }
                return String.valueOf(aged.age());
            case "mobCoat":
                nearest(use, pos).set(COAT, args[0]);
                return "";
            case "mobDrop":
                nearest(use, pos).drop(use.stack());
                return "";
            case "mobRemove":
                find(use, pos, args.length > 0 ? Integer.parseInt(args[0]) : 1).get(0).remove();
                return "";
            default:
                return null;
        }
    }

    private List<CrossMob> find(ItemUseContext use, BlockPosition pos, int radius) {
        return entities.living(use.world(), pos, radius).stream().flatMap(living -> mobs.of(living).stream()).collect(Collectors.toList());
    }

    private CrossMob nearest(ItemUseContext use, BlockPosition pos) {
        return find(use, pos, 1).get(0);
    }

    private static String describe(CrossMob mob) {
        return mob.type().id() + " " + mob.living().health() + "/" + mob.living().maxHealth() + (mob.age() < 0 ? " child " : mob.age() > 0 ? " resting " : " adult ")
                + mob.get(COAT) + " power=" + mob.get(POWER) + " spawned=" + mob.get(SPAWNED) + " bred=" + mob.get(BRED)
                + " ticking=" + (mob.get(TICKS) > 0) + (mob.hasCustomName() ? " named" : "");
    }
}
