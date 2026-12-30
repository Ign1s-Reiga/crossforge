package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.projectile.CrossProjectileType;
import net.reiga7953.crossforge2.api.projectile.ProjectileDef;

import java.util.HashSet;
import java.util.Set;

/** 登録済みの弾の種類。 */
final class ProjectileType implements CrossProjectileType {
    static final int MAX_LIFETIME = 1_200;

    final Id id;
    final ProjectileDef def;

    /** @param def ほかから変えられない写し */
    ProjectileType(Id id, ProjectileDef def) {
        this.id = id;
        this.def = def;
        if (def.lifetimeTicks() < 1 || def.lifetimeTicks() > MAX_LIFETIME) {
            throw problem("の寿命は 1 から " + MAX_LIFETIME + " tick です: " + def.lifetimeTicks(), "ProjectileDef.lifetime の値を直します");
        }
        Set<String> names = new HashSet<>();
        for (DataField<?> field : def.dataFields()) {
            if (!names.add(field.name())) {
                throw problem("に、同じ名前のデータが 2 つあります: " + field, "名前は保存に使うので、片方の名前を変えます");
            }
            if (field.isKeptOnItem() || field.isSynced()) {
                throw problem("のデータ " + field + " に keptOnItem() か synced() が付いています", "弾はアイテムにならず、値をクライアントに送らないので、外します");
            }
        }
    }

    private CrossForgeException problem(String message, String help) {
        return new CrossForgeException("CF2111", "弾 " + id + " " + message, help);
    }

    @Override
    public Id id() {
        return id;
    }
}
