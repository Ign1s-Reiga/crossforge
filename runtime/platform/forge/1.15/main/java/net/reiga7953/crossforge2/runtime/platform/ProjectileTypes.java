package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityClassification;
import net.minecraft.entity.EntitySize;
import net.minecraft.entity.EntityType;
import net.minecraft.world.World;
import net.minecraftforge.client.event.ColorHandlerEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.network.FMLPlayMessages;
import net.reiga7953.crossforge2.api.Side;

import java.util.function.BiFunction;

/** 弾の種類を作る。1.15 だけが違う。 */
final class ProjectileTypes {
    private ProjectileTypes() {
    }

    /** 追跡は 64 ブロック。まっすぐ飛ぶだけなので、位置は 1 秒に 1 回で足りる。 */
    static <T extends Entity> EntityType<T> create(EntityType.IFactory<T> factory, BiFunction<FMLPlayMessages.SpawnEntity, World, T> client) {
        DrawnAsSnowball<T> type = new DrawnAsSnowball<>(factory, client);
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

        DrawnAsSnowball(EntityType.IFactory<T> factory, BiFunction<FMLPlayMessages.SpawnEntity, World, T> client) {
            super(factory, EntityClassification.MISC, true, true, true, false, EntitySize.flexible(0.25f, 0.25f), type -> true, type -> 4, type -> 20, client);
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
        /** 色のイベントは、登録がすべて終わったあと、調べる直前に来る。 */
        static void listen(DrawnAsSnowball<?> type) {
            FMLJavaModLoadingContext.get().getModEventBus().addListener((ColorHandlerEvent.Item event) -> type.checking = true);
            FMLJavaModLoadingContext.get().getModEventBus().addListener((FMLClientSetupEvent event) -> type.checking = false);
        }
    }
}
