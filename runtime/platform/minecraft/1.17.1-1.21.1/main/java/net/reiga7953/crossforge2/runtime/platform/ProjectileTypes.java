package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.entity.EntityType;
import net.reiga7953.crossforge2.api.Id;

/** 弾の種類を作る。1.21.2 から、登録名のキーを渡す。 */
final class ProjectileTypes {
    private ProjectileTypes() {
    }

    static EntityType<CrossForgeProjectile> build(Id id, EntityType.Builder<CrossForgeProjectile> builder) {
        // 引数は、データ変換にある名前かの確認にだけ使われる。自分の名前を渡すと、無いという警告が出る
        return builder.build("snowball");
    }
}
