package com.example.showyard;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.ModContext;
import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.entity.CrossLiving;
import net.reiga7953.crossforge2.api.entity.Entities;
import net.reiga7953.crossforge2.api.event.ItemUseContext;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.mob.CrossMob;
import net.reiga7953.crossforge2.api.mob.CrossMobType;
import net.reiga7953.crossforge2.api.mob.MobBehavior;
import net.reiga7953.crossforge2.api.mob.MobDef;
import net.reiga7953.crossforge2.api.mob.MobRide;
import net.reiga7953.crossforge2.api.mob.MobStage;
import net.reiga7953.crossforge2.api.mob.Mobs;
import net.reiga7953.crossforge2.api.registry.CrossItem;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.Position;

import java.util.Comparator;
import java.util.Optional;

/** 育つ生き物。命令は、すべて pos から 12 ブロックの中の、いちばん近い 1 体に効く。手順は TckMobStages と TckClientMobs にある。 */
final class Wyrm {
    private static final DataField<Integer> STAGE = DataField.of("stage", DataType.INT, 0).synced();

    private final Entities entities;
    /** 使えないターゲットでは null。 */
    private Mobs mobs;
    private Handle<CrossMobType> type;
    /** 人の乗っているものの、前の tick の場所と、1 tick に動いたいちばん長い距離。 */
    private Position last;
    private double top;

    Wyrm(ModContext ctx, Handle<CrossItem> scale) {
        entities = ctx.module(Entities.class);
        if (ctx.capabilities().isUsable("mob.stages") && ctx.capabilities().isUsable("mob.orders") && ctx.capabilities().isUsable("mob.combat")
                && ctx.capabilities().isUsable("mob.ride")) {
            mobs = ctx.module(Mobs.class);
            type = mobs.mob("wyrm", MobDef.create().size(1, 0.8).health(5).speed(0.25)
                    .sounds("cf:entity.chicken.ambient", "cf:entity.chicken.hurt", "cf:entity.chicken.death")
                    .data(STAGE)
                    .stages(STAGE, new MobStage(0.5, 5), new MobStage(1, 20), new MobStage(2.5, 60))
                    .behaviors(MobBehavior.values()).food("cf:wheat_seeds")
                    .rideable(new MobRide(0.9, 0.3, 0.6)).onServerTick(this::measure)
                    .onDrops(mob -> mob.drop(scale.get().stack(mob.get(STAGE) + 1))));
        }
    }

    /** @return ここに無い命令なら null */
    String run(ItemUseContext use, String command, BlockPosition pos, String[] args) {
        switch (command) {
            case "wyrmSpawn":
                return String.valueOf(mobs.spawn(use.world(), type.get(), Position.of(pos.x() + 0.5, pos.y(), pos.z() + 0.5),
                        mob -> mob.set(STAGE, Integer.parseInt(args[0]))));
            case "wyrm":
                return find(use, pos).map(Wyrm::describe).orElse("none");
            case "wyrmStage":
                try {
                    wyrm(use, pos).set(STAGE, Integer.parseInt(args[0]));
                } catch (IllegalArgumentException e) {
                    return e.getMessage();
                }
                return describe(wyrm(use, pos));
            case "wyrmRoom":
                return String.valueOf(wyrm(use, pos).hasRoom(Integer.parseInt(args[0])));
            case "wyrmAge":
                wyrm(use, pos).setAge(Integer.parseInt(args[0]));
                return "";
            case "wyrmWalk":
                wyrm(use, pos).walkTo(Position.of(Integer.parseInt(args[0]) + 0.5, Integer.parseInt(args[1]), Integer.parseInt(args[2]) + 0.5),
                        Double.parseDouble(args[3]));
                return "";
            case "wyrmStay":
                wyrm(use, pos).stay();
                return "";
            case "wyrmRoam":
                wyrm(use, pos).roam();
                return "";
            case "wyrmAt":
                Position at = wyrm(use, pos).living().position();
                return at.x() + " " + at.y() + " " + at.z();
            case "wyrmSees":
                return String.valueOf(wyrm(use, pos).canAttack(prey(use, pos, args[0])));
            case "wyrmSeesMe":
                return String.valueOf(wyrm(use, pos).canAttack(entities.living(use.player())));
            case "wyrmBite":
                CrossLiving prey = prey(use, pos, args[0]);
                String before = attacker(prey);
                float dealt = wyrm(use, pos).strike(prey, Float.parseFloat(args[1]));
                return dealt + " -> " + prey.health() + ", attacker " + before + " -> " + attacker(prey);
            case "wyrmHeal":
                wyrm(use, pos).living().heal(Float.parseFloat(args[0]));
                return "";
            case "wyrmBurn":
                wyrm(use, pos).living().ignite(Integer.parseInt(args[0]));
                return "";
            case "wyrmMount":
                return String.valueOf(wyrm(use, pos).mount(use.player()));
            case "wyrmRider":
                return wyrm(use, pos).rider().map(CrossPlayer::name).orElse("none");
            case "wyrmTop":
                double fastest = top;
                top = 0;
                return String.valueOf(fastest);
            case "wyrmCount":
                return String.valueOf(entities.living(use.world(), pos, Integer.parseInt(args[0])).stream().filter(living -> mobs.of(living).isPresent()).count());
            case "wyrmKill":
                wyrm(use, pos).living().damage(1_000);
                return "";
            case "wyrmRemove":
                wyrm(use, pos).remove();
                return "";
            default:
                return null;
        }
    }

    private void measure(CrossMob mob) {
        if (mob.rider().isPresent()) {
            Position now = mob.living().position();
            if (last != null) {
                top = Math.max(top, Math.sqrt(Math.pow(now.x() - last.x(), 2) + Math.pow(now.y() - last.y(), 2) + Math.pow(now.z() - last.z(), 2)));
            }
            last = now;
        } else {
            last = null;
        }
    }

    private String attacker(CrossLiving prey) {
        return prey.attacker().map(from -> mobs.of(from).map(mob -> mob.type().id().toString()).orElse(from.kind().toString())).orElse("none");
    }

    private CrossLiving prey(ItemUseContext use, BlockPosition pos, String kind) {
        return entities.living(use.world(), pos, 12).stream()
                .filter(living -> living.kind().toString().equals(kind) && !mobs.of(living).isPresent()).findFirst().get();
    }

    private Optional<CrossMob> find(ItemUseContext use, BlockPosition pos) {
        return entities.living(use.world(), pos, 12).stream().flatMap(living -> mobs.of(living).stream()).filter(mob -> mob.type() == type.get())
                .min(Comparator.comparingDouble(mob -> distance(mob.living().position(), pos)));
    }

    private static double distance(Position a, BlockPosition pos) {
        return Math.abs(a.x() - pos.x() - 0.5) + Math.abs(a.y() - pos.y()) + Math.abs(a.z() - pos.z() - 0.5);
    }

    private CrossMob wyrm(ItemUseContext use, BlockPosition pos) {
        return find(use, pos).get();
    }

    private static String describe(CrossMob mob) {
        return mob.living().health() + "/" + mob.living().maxHealth() + " stage=" + mob.get(STAGE);
    }
}
