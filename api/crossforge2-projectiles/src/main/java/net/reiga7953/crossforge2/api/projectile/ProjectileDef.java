package net.reiga7953.crossforge2.api.projectile;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.registry.CrossItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** 弾の定義。値を積んでから {@link Projectiles#projectile} に渡す。登録したあとで変えても、登録済みのものには影響しない。 */
public final class ProjectileDef {
    private final Handle<CrossItem> item;
    private final List<DataField<?>> dataFields = new ArrayList<>();
    private int lifetime = 100;
    private ProjectileHitHandler hitHandler;

    private ProjectileDef(Handle<CrossItem> item) {
        this.item = Objects.requireNonNull(item, "item");
    }

    /** @param item 飛んでいる間の姿に使うアイテム。{@code Registrar.vanillaItem} の結果も使える */
    public static ProjectileDef create(Handle<CrossItem> item) {
        return new ProjectileDef(item);
    }

    /** 同じ内容の、別の定義。共通の設定から複数の弾を作るときに使う。 */
    public ProjectileDef copy() {
        ProjectileDef copy = new ProjectileDef(item);
        copy.dataFields.addAll(dataFields);
        copy.lifetime = lifetime;
        copy.hitHandler = hitHandler;
        return copy;
    }

    /** 保存する値を足す。クライアントには送らない。{@code synced()} と {@code keptOnItem()} は使えない。 */
    public ProjectileDef data(DataField<?>... fields) {
        dataFields.addAll(List.of(fields));
        return this;
    }

    /** 何にも当たらないまま消えるまでの tick。1 から 1,200。初めの値は 100。動いていないチャンクの手前で待つ間は、減らない。 */
    public ProjectileDef lifetime(int ticks) {
        this.lifetime = ticks;
        return this;
    }

    /** ブロックに当たったときの処理。弾をワールドから消したあとに、1 回だけ呼ばれる。寿命で消えるときは呼ばれない。 */
    public ProjectileDef onHitBlock(ProjectileHitHandler handler) {
        this.hitHandler = Objects.requireNonNull(handler, "handler");
        return this;
    }

    public Handle<CrossItem> item() {
        return item;
    }

    public List<DataField<?>> dataFields() {
        return List.copyOf(dataFields);
    }

    public int lifetimeTicks() {
        return lifetime;
    }

    /** 未設定なら null。 */
    public ProjectileHitHandler hitHandler() {
        return hitHandler;
    }
}
