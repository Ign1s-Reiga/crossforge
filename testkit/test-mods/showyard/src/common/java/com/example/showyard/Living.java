package com.example.showyard;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.ModContext;
import net.reiga7953.crossforge2.api.blockentity.ItemStorage;
import net.reiga7953.crossforge2.api.entity.CrossLiving;
import net.reiga7953.crossforge2.api.entity.DroppedItem;
import net.reiga7953.crossforge2.api.entity.Entities;
import net.reiga7953.crossforge2.api.event.ItemUseContext;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.world.BlockHit;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.api.worlddata.OwnerData;
import net.reiga7953.crossforge2.api.worlddata.WorldData;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;

/** wand の命令のうち、生き物、プレイヤー、ワールドのデータを使うもの。手順は TckLiving にある。 */
final class Living {
    private final Entities entities;
    private final OwnerData<Integer> points;

    Living(ModContext ctx) {
        entities = ctx.module(Entities.class);
        points = ctx.module(WorldData.class).perOwner("points", DataType.INT, 0);
    }

    /** @return ここに無い命令なら null */
    String run(ItemUseContext use, String command, BlockPosition pos, String[] args) {
        CrossWorld world = use.world();
        CrossPlayer player = use.player();
        switch (command) {
            case "living":
                return entities.living(world, pos, Integer.parseInt(args[0])).stream()
                        .map(living -> living.kind() + " " + living.health() + "/" + living.maxHealth()).collect(Collectors.joining(", "));
            case "hurt":
                return hurt(entities.living(world, pos, 1).get(0), args[0]);
            case "ignite":
                entities.living(world, pos, 1).get(0).ignite(Integer.parseInt(args[0]));
                return entities.living(world, pos, 1).get(0).attacker().isPresent() ? "attacked" : "";
            case "attacker":
                return entities.living(world, pos, 1).get(0).attacker().map(from -> from.kind() + " me=" + from.uuid().equals(player.uuid())).orElse("none");
            case "hurtMe":
                return hurt(entities.living(player), args[0]);
            case "health":
                return String.valueOf(entities.living(player).health());
            case "dropped":
                Map<String, Integer> counts = new TreeMap<>();
                entities.droppedItems(world, pos, 5).forEach(item -> counts.merge(item.stack().itemId().toString(), item.stack().count(), Integer::sum));
                return counts.entrySet().stream().map(entry -> entry.getKey() + " x" + entry.getValue()).collect(Collectors.joining(", "));
            case "droppedAt":
                return entities.droppedItems(world, pos, 5).stream().map(item -> item.position())
                        .map(at -> words(BlockPosition.of((int) Math.floor(at.x()), (int) Math.floor(at.y()), (int) Math.floor(at.z())))).distinct().collect(Collectors.joining(", "));
            case "collect":
                return String.valueOf(collect(world, pos, Integer.parseInt(args[0]), args[1]));
            case "look":
                return player.lookedAtBlock(Boolean.parseBoolean(args[0])).map(hit -> words(hit.position()) + " " + hit.side()).orElse("none");
            case "sight":
                return describe(player.pointInSight(Double.parseDouble(args[0])));
            case "launch":
                player.launch(Double.parseDouble(args[0]), Double.parseDouble(args[1]), Double.parseDouble(args[2]));
                return "";
            case "teleport":
                return player.teleport(Position.of(pos.x() + 0.5, pos.y(), pos.z() + 0.5)) + " " + describe(entities.living(player).position());
            case "message":
                player.showMessage("message.showyard.hello", args[0], 5);
                return "";
            case "placeBlock":
                return player.placeBlock(new BlockHit(pos, Direction.valueOf(args[0])), Machines.REPLACEMENTS.get(args.length > 1 ? args[1] : "chest").get().defaultState())
                        .map(placed -> words(placed) + " " + (Machines.find(world, placed) != null)).orElse("none");
            case "dust":
                world.showDust(Position.of(pos.x() + 0.5, pos.y() + 0.5, pos.z() + 0.5), 0xFF2040, 16, 1);
                return "";
            case "flood":
                return String.valueOf(world.placeFluid(pos, Id.parse(args[0])));
            case "dry":
                return String.valueOf(world.removeFluid(pos));
            case "grow":
                return String.valueOf(world.grow(pos));
            case "points":
                UUID owner = args[0].equals("me") ? player.uuid() : UUID.fromString(args[0]);
                if (args.length > 1) {
                    points.set(world, owner, Integer.parseInt(args[1]));
                }
                return String.valueOf(points.get(world, owner));
            case "pointsElsewhere":
                return elsewhere(() -> points.get(world, new UUID(0, 0)));
            default:
                return null;
        }
    }

    private static String hurt(CrossLiving target, String amount) {
        return target.damage(Float.parseFloat(amount)) + " -> " + target.health();
    }

    /** 落ちているものを、chest に集める。 @return 移した数 */
    private int collect(CrossWorld world, BlockPosition pos, int max, String item) {
        ItemStorage chest = Machines.storage(Machines.find(world, pos));
        int moved = 0;
        List<DroppedItem> dropped = entities.droppedItems(world, pos, 5);
        for (DroppedItem from : dropped) {
            moved += from.moveTo(chest, max - moved, id -> item.equals("any") || id.toString().equals(item));
        }
        return moved;
    }

    private static String elsewhere(Runnable action) {
        String[] problem = {"none"};
        Thread thread = new Thread(() -> {
            try {
                action.run();
            } catch (IllegalStateException e) {
                problem[0] = e.getMessage().substring(0, 8);
            }
        });
        thread.start();
        try {
            thread.join();
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
        return problem[0];
    }

    private static String words(BlockPosition pos) {
        return pos.x() + " " + pos.y() + " " + pos.z();
    }

    private static String describe(Position pos) {
        return hundredths(pos.x()) + " " + hundredths(pos.y()) + " " + hundredths(pos.z());
    }

    private static double hundredths(double value) {
        return Math.round(value * 100) / 100.0;
    }
}
