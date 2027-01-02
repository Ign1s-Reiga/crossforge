package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityClassification;
import net.minecraft.entity.EntitySize;
import net.minecraft.entity.EntityType;
import net.minecraft.world.World;
import net.minecraftforge.client.event.ColorHandlerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.network.FMLPlayMessages;
import net.reiga7953.crossforge2.api.Side;

import java.util.function.BiFunction;

/** 弾と生き物の種類を作る。1.15 だけが違う。 */
final class EntityTypes {
    private EntityTypes() {
    }

    /** 追跡は 64 ブロック。まっすぐ飛ぶだけなので、位置は 1 秒に 1 回で足りる。 */
    static <T extends Entity> EntityType<T> projectile(EntityType.IFactory<T> factory, BiFunction<FMLPlayMessages.SpawnEntity, World, T> client) {
        return listen(new DrawnAsSnowball<>(factory, EntityClassification.MISC, true, EntitySize.flexible(0.25f, 0.25f), 4, 20, client));
    }

    /** 知らせの間隔の 3 は、Builder の既定と同じ。 */
    static <T extends Entity> EntityType<T> mob(EntityType.IFactory<T> factory, float width, float height) {
        return listen(new DrawnAsSnowball<>(factory, EntityClassification.CREATURE, false, EntitySize.flexible(width, height), 10, 3, null));
    }

    private static <T extends Entity> EntityType<T> listen(DrawnAsSnowball<T> type) {
        if (PlatformEnvironment.side() == Side.CLIENT) {
            Client.listen(type);
        }
        return type;
    }

    /**
     * 1.15 の Forge は、MOD の描き手を受け取る前に、すべての種類に描き手があるかを調べ、無ければ起動を止める（1.15.1 で直っている）。
     * 調べるのは {@code HashMap.containsKey} なので、その間だけ雪玉と等しいと答えて通る。登録の表も等しさを見るので、ほかのときは答えない。
     */
    private static final class DrawnAsSnowball<T extends Entity> extends EntityType<T> {
        /** 描画のスレッドだけが使う。 */
        private boolean checking;

        DrawnAsSnowball(EntityType.IFactory<T> factory, EntityClassification kind, boolean immuneToFire, EntitySize size, int range, int interval,
                BiFunction<FMLPlayMessages.SpawnEntity, World, T> client) {
            super(factory, kind, true, true, immuneToFire, true, size, type -> true, type -> range, type -> interval, client);
        }

        @Override
        public int hashCode() {
            return EntityType.SNOWBALL.hashCode();
        }

        @Override
        public boolean equals(Object other) {
            return this == other || checking && other == EntityType.SNOWBALL;
        }
    }

    /** 専用サーバーでは読み込まれない。 */
    private static final class Client {
        /**
         * 色のイベントは、登録がすべて終わったあと、調べる直前に来る。終わりは、描き手を登録する処理より先に受け取る。
         * 等しいと答えたまま登録すると、ほかの MOD が登録した雪玉の描き手を上書きする。
         */
        static void listen(DrawnAsSnowball<?> type) {
            FMLJavaModLoadingContext.get().getModEventBus().addListener((ColorHandlerEvent.Item event) -> type.checking = true);
            FMLJavaModLoadingContext.get().getModEventBus().addListener(EventPriority.HIGHEST, (FMLClientSetupEvent event) -> type.checking = false);
        }
    }
}
