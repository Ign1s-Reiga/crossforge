package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityClassification;
import net.minecraft.entity.EntityType;
import net.minecraft.world.World;
import net.minecraftforge.fml.network.FMLPlayMessages;

import java.util.function.BiFunction;

/** 弾の種類を作る。1.15 だけが違う。 */
final class ProjectileTypes {
    private ProjectileTypes() {
    }

    /**
     * 追跡は 64 ブロック。まっすぐ飛ぶだけなので、位置は 1 秒に 1 回で足りる。build の名前は、データ変換の確認にだけ使われる。
     *
     * @param client クライアントでの作り方。1.14.3 までは必ず要る
     */
    static <T extends Entity> EntityType<T> create(EntityType.IFactory<T> factory, BiFunction<FMLPlayMessages.SpawnEntity, World, T> client) {
        return EntityType.Builder.create(factory, EntityClassification.MISC).size(0.25f, 0.25f).immuneToFire()
                .setTrackingRange(4).setUpdateInterval(20).setShouldReceiveVelocityUpdates(true).setCustomClientFactory(client).build("snowball");
    }
}
