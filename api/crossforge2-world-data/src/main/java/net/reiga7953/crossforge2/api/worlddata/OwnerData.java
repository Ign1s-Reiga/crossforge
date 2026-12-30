package net.reiga7953.crossforge2.api.worlddata;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.CrossWorld;

import java.util.UUID;

/**
 * 持ち主ごとの値。持ち主のプレイヤーが居なくても読み書きでき、ワールドと一緒に保存される。
 *
 * <p>サーバーのメインスレッドで、サーバー側のワールドを渡して使う。ほかのスレッドやクライアント側のワールドで使うと、CF2205 の例外になる。
 * 同時に読み書きすると、片方の変更が消えたり、量が増えたりするため。
 */
public interface OwnerData<T> {
    Id id();

    /** 未設定なら既定値を返す。 */
    T get(CrossWorld world, UUID owner);

    void set(CrossWorld world, UUID owner, T value);
}
