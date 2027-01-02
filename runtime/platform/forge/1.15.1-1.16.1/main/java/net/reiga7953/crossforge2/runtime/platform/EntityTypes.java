package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityClassification;
import net.minecraft.entity.EntityType;
import net.minecraft.world.World;
import net.minecraftforge.fml.network.FMLPlayMessages;

import java.util.function.BiFunction;

/** 弾と生き物の種類を作る。1.15 だけが違う。build の名前は、データ変換にある名前かの確認にだけ使われる。自分の名前を渡すと、無いという警告がログに出る。 */
final class EntityTypes {
    private EntityTypes() {
    }

    /**
     * 追跡は 64 ブロック。まっすぐ飛ぶだけなので、位置は 1 秒に 1 回で足りる。
     *
     * @param client クライアントでの作り方。1.14.3 までは必ず要る
     */
    static <T extends Entity> EntityType<T> projectile(EntityType.IFactory<T> factory, BiFunction<FMLPlayMessages.SpawnEntity, World, T> client) {
        return EntityType.Builder.create(factory, EntityClassification.MISC).size(0.25f, 0.25f).immuneToFire()
                .setTrackingRange(4).setUpdateInterval(20).setShouldReceiveVelocityUpdates(true).setCustomClientFactory(client).build("snowball");
    }

    static <T extends Entity> EntityType<T> mob(EntityType.IFactory<T> factory, float width, float height) {
        return EntityType.Builder.create(factory, EntityClassification.CREATURE).size(width, height).setTrackingRange(10).build("chicken");
    }
}
