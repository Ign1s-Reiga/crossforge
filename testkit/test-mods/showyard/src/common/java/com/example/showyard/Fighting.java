package com.example.showyard;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.ModContext;
import net.reiga7953.crossforge2.api.enchantment.CrossEnchantment;
import net.reiga7953.crossforge2.api.enchantment.EnchantmentDef;
import net.reiga7953.crossforge2.api.enchantment.EnchantmentRarity;
import net.reiga7953.crossforge2.api.enchantment.Enchantments;
import net.reiga7953.crossforge2.api.equipment.BonusKind;
import net.reiga7953.crossforge2.api.equipment.BreakingContext;
import net.reiga7953.crossforge2.api.equipment.Equipment;
import net.reiga7953.crossforge2.api.equipment.EquipmentBonus;
import net.reiga7953.crossforge2.api.equipment.EquipmentKind;
import net.reiga7953.crossforge2.api.equipment.EquipmentSlot;
import net.reiga7953.crossforge2.api.equipment.SpawnContext;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.loot.ChestLootContext;
import net.reiga7953.crossforge2.api.loot.Loot;
import net.reiga7953.crossforge2.api.registry.CrossItem;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Direction;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/** 装備の力と戦いの通知、チェストの戦利品、エンチャント。手順は TckEquipment にある。印のデータが付いた装備にだけ働き、ほかの手順を変えない。 */
final class Fighting {
    /** 力。例: {@code ATTACK_DAMAGE=2,ATTACK_SPEED=0.5} */
    private final DataKey<String> power;
    /** 掘ったときに、続けて掘る場所。例: {@code 1,0,0 0,1,0} */
    private final DataKey<String> vein;
    /** 倒したときに足す経験値。0 なら何もしない。 */
    private final DataKey<Integer> reap;
    /** 持って湧いた敵を、強くする印。 */
    private final DataKey<Boolean> elite;
    private final List<String> log = new ArrayList<>();
    private final Map<String, Handle<CrossEnchantment>> enchantments = new LinkedHashMap<>();
    /** 使えないターゲットでは null。 */
    private Equipment equipment;
    private Handle<CrossItem> helmet;
    private Handle<CrossItem> chestplate;
    private Handle<CrossItem> leggings;
    private Handle<CrossItem> boots;

    Fighting(ModContext ctx) {
        Registrar r = ctx.module(Registrar.class);
        power = r.dataKey("power", DataType.STRING, "");
        vein = r.dataKey("vein", DataType.STRING, "");
        reap = r.dataKey("reap", DataType.INT, 0);
        elite = r.dataKey("elite", DataType.BOOL, false);
        helmet = r.vanillaItem("cf:iron_helmet");
        chestplate = r.vanillaItem("cf:iron_chestplate");
        leggings = r.vanillaItem("cf:iron_leggings");
        boots = r.vanillaItem("cf:iron_boots");
        ctx.capabilities().ifUsable("equipment.kind", () -> equipment = ctx.module(Equipment.class));
        ctx.capabilities().ifUsable("equipment.bonus", () -> ctx.module(Equipment.class).bonuses(this::bonuses));
        ctx.capabilities().ifUsable("equipment.tooltip", () -> ctx.module(Equipment.class).tooltip("tooltip.showyard.power",
                stack -> stack.get(power).isEmpty() ? null : Arrays.asList(stack.get(power))));
        ctx.capabilities().ifUsable("equipment.strike", () -> ctx.module(Equipment.class).onStrike(strike -> {
            if (!strike.stack().get(power).isEmpty()) {
                log.add("strike " + strike.target().typeId() + String.format(Locale.ROOT, " %.3f", strike.damage()) + " by " + strike.player().name());
            }
        }));
        ctx.capabilities().ifUsable("equipment.breaking", () -> ctx.module(Equipment.class).onBreaking(this::breaking));
        ctx.capabilities().ifUsable("equipment.kill", () -> ctx.module(Equipment.class).onKill(kill -> {
            if (kill.stack().get(reap) > 0) {
                log.add("kill " + kill.target().typeId() + " by " + kill.player().name());
                kill.gatherDrops();
                kill.addExperience(kill.stack().get(reap));
            }
        }));
        ctx.capabilities().ifUsable("equipment.spawn", () -> ctx.module(Equipment.class).onHostileSpawn(this::spawn));
        ctx.capabilities().ifUsable("loot.chest", () -> {
            Handle<CrossItem> gear = r.vanillaItem("cf:nether_star");
            ctx.module(Loot.class).onChestLoot(chest -> loot(chest, gear));
        });
        ctx.capabilities().ifUsable("enchantment", () -> {
            enchantment(ctx, "keen", EnchantmentDef.create(EquipmentKind.SWORD).maxLevel(5).rarity(EnchantmentRarity.COMMON).cost(1, 11));
            enchantment(ctx, "delve", EnchantmentDef.create(EquipmentKind.PICKAXE, EquipmentKind.SHOVEL).maxLevel(2));
            // 斧には、出やすさだけが違うものを 4 つ付けられる
            enchantment(ctx, "hew", EnchantmentDef.create(EquipmentKind.AXE).rarity(EnchantmentRarity.COMMON).cost(1, 0));
            enchantment(ctx, "notch", EnchantmentDef.create(EquipmentKind.AXE).rarity(EnchantmentRarity.UNCOMMON).cost(1, 0));
            enchantment(ctx, "glaze", EnchantmentDef.create(EquipmentKind.AXE, EquipmentKind.HELMET, EquipmentKind.CHESTPLATE, EquipmentKind.LEGGINGS, EquipmentKind.BOOTS)
                    .rarity(EnchantmentRarity.RARE).cost(1, 0));
            enchantment(ctx, "splinter", EnchantmentDef.create(EquipmentKind.AXE).rarity(EnchantmentRarity.VERY_RARE).cost(1, 0));
        });
    }

    private void enchantment(ModContext ctx, String name, EnchantmentDef def) {
        enchantments.put(name, ctx.module(Enchantments.class).enchantment(name, def));
    }

    private List<EquipmentBonus> bonuses(CrossItemStack stack) {
        String powers = stack.get(power);
        return powers.isEmpty() ? Collections.emptyList() : Arrays.stream(powers.split(","))
                .map(one -> new EquipmentBonus(BonusKind.valueOf(one.replaceFirst("=.*", "")), Double.parseDouble(one.replaceFirst(".*=", ""))))
                .collect(Collectors.toList());
    }

    private void breaking(BreakingContext mined) {
        String offsets = mined.stack().get(vein);
        if (offsets.isEmpty()) {
            return;
        }
        List<Boolean> also = new ArrayList<>();
        BlockPosition from = mined.position();
        for (String offset : offsets.split(" ")) {
            int[] by = Arrays.stream(offset.split(",")).mapToInt(Integer::parseInt).toArray();
            also.add(mined.mineAlso(BlockPosition.of(from.x() + by[0], from.y() + by[1], from.z() + by[2])));
        }
        log.add("breaking " + mined.state().block() + " on " + mined.world().blockState(from.offset(Direction.DOWN)).get().block() + " by " + mined.player().name() + " " + also);
    }

    private void spawn(SpawnContext spawned) {
        CrossItemStack held = spawned.equipment(EquipmentSlot.MAIN_HAND);
        if (held.isEmpty() || !held.get(elite)) {
            return;
        }
        log.add("spawn " + spawned.living().typeId() + " " + spawned.random().nextInt(1000) + " on " + Machines.side(spawned.world()));
        CrossItemStack worn = helmet.get().stack(1);
        worn.set(power, "MAX_HEALTH=4");
        spawned.setEquipment(EquipmentSlot.HEAD, worn, true);
        spawned.setEquipment(EquipmentSlot.CHEST, chestplate.get().stack(1), true);
        spawned.setEquipment(EquipmentSlot.LEGS, leggings.get().stack(1), true);
        spawned.setEquipment(EquipmentSlot.FEET, boots.get().stack(1), true);
        spawned.addBonus(new EquipmentBonus(BonusKind.MAX_HEALTH, 20));
        spawned.setName("entity.showyard.elite");
    }

    private void loot(ChestLootContext chest, Handle<CrossItem> gear) {
        log.add(chest.table() + " " + chest.random().nextInt());
        if (chest.table().equals(Id.of("minecraft", "chests/simple_dungeon"))) {
            chest.add(gear.get().stack(1));
        }
    }

    String run(CrossWorld world, String command, BlockPosition pos) {
        switch (command) {
            case "fights":
                String seen = String.join(", ", log);
                log.clear();
                return seen;
            case "levels":
                CrossItemStack stack = Machines.storage(Machines.find(world, pos)).get(0);
                return stack.itemId().path() + enchantments.entrySet().stream().filter(one -> one.getValue().get().level(stack) > 0)
                        .map(one -> " " + one.getKey() + "=" + one.getValue().get().level(stack)).collect(Collectors.joining());
            case "kind":
                return equipment.kind(Machines.storage(Machines.find(world, pos)).get(0)).map(Enum::name).orElse("none");
            default:
                return null;
        }
    }
}
