package com.example.showyard;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.ModContext;
import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.event.ItemUseContext;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.projectile.CrossProjectile;
import net.reiga7953.crossforge2.api.projectile.CrossProjectileType;
import net.reiga7953.crossforge2.api.projectile.ProjectileDef;
import net.reiga7953.crossforge2.api.projectile.Projectiles;
import net.reiga7953.crossforge2.api.registry.CreativeTab;
import net.reiga7953.crossforge2.api.registry.CrossItem;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.world.BlockHit;
import net.reiga7953.crossforge2.api.world.BlockPosition;

import java.util.ArrayList;
import java.util.List;

/** 飛んでいく弾。手順は TckProjectiles と TckClientProjectiles にある。 */
final class Shots {
    private static final DataField<Integer> POWER = DataField.of("power", DataType.INT, 0);
    private static final DataField<String> NOTE = DataField.of("note", DataType.STRING, "none");

    private final List<String> hits = new ArrayList<>();
    /** 使えないターゲットでは null。 */
    private Projectiles projectiles;
    private Handle<CrossProjectileType> pellet;

    Shots(ModContext ctx) {
        Handle<CrossItem> item = ctx.module(Registrar.class).item("pellet", ItemDef.create().creativeTab(CreativeTab.COMBAT));
        ctx.capabilities().ifUsable("projectile", () -> {
            projectiles = ctx.module(Projectiles.class);
            pellet = projectiles.projectile("pellet", ProjectileDef.create(item).data(POWER, NOTE).lifetime(60).onHitBlock(this::hit));
        });
    }

    private void hit(CrossProjectile shot, BlockHit hit) {
        hits.add(shot.world().blockState(hit.position()).get().block() + " " + hit.position() + " " + hit.side() + " power=" + shot.get(POWER) + " " + shot.get(NOTE));
    }

    /** @return ここに無い命令なら null */
    String run(ItemUseContext use, String command, BlockPosition pos, String[] args) {
        switch (command) {
            case "shoot":
                return String.valueOf(projectiles.launch(use.world(), pellet.get(), pos.center(), Double.parseDouble(args[0]), Double.parseDouble(args[1]),
                        Double.parseDouble(args[2]), shot -> {
                            shot.set(POWER, Integer.parseInt(args[3]));
                            shot.set(NOTE, "日本語");
                        }));
            case "hits":
                String found = String.join(", ", hits);
                hits.clear();
                return found;
            default:
                return null;
        }
    }
}
