package net.reiga7953.crossforge2.api.entity;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.Requires;
import net.reiga7953.crossforge2.api.world.Position;

import java.util.Optional;
import java.util.UUID;

/** 生き物への窓口。処理 1 回の範囲でだけ有効で、保持してはいけない。次の tick にも使いたいときは、一覧を取り直す。 */
public interface CrossLiving {
    /** 生き物ごとに決まっていて、保存しても変わらない。プレイヤーは {@code CrossPlayer.uuid()} と同じ。 */
    UUID uuid();

    LivingKind kind();

    /**
     * 種類の ID。バニラの生き物は、どのバージョンでも {@code cf:} と 26.2 の名前（{@code cf:zombified_piglin} など）。
     * MOD の生き物は、登録された名前のまま。
     */
    @Requires("entity.type")
    Id typeId();

    /** 足元の位置。 */
    Position position();

    /** 体力。2 でハート 1 つ。死んでいれば 0。 */
    float health();

    float maxHealth();

    /**
     * 鎧で減らないダメージを与える。死ぬこともある。だれが与えたかは付かないので、生き物は反撃せず、経験値も落とさない。
     * サーバー側で呼ぶ。
     *
     * @param amount 0 より大きく 1,000 以下
     * @return 実際に減った体力。クリエイティブモード、耐性、黄色いハート、直前に受けたダメージなどで減らなかった分は入らない。
     *         不死のトーテムが働いて前より増えたときや、すでに死んでいるときは 0
     */
    @Requires("entity.living")
    float damage(float amount);

    /**
     * 回復する。最大の体力は超えない。死んでいれば何も起きない。サーバー側で呼ぶ。
     *
     * @param amount 0 より大きく 1,000 以下
     */
    @Requires("entity.effect")
    void heal(float amount);

    /**
     * ポーション効果を付ける。同じ効果がすでにあるときに、どちらが残るかはバニラに任せる。死んでいれば何も起きない。サーバー側で呼ぶ。
     *
     * @param effect {@link Entities#vanillaEffect} の結果
     * @param ticks  続く長さ。1 から 72,000
     * @param level  強さ。1 から 10。1 がバニラの I
     */
    @Requires("entity.effect")
    void addEffect(CrossEffect effect, int ticks, int level);

    /** 最後にこの生き物を傷つけた生き物。しばらくすると空になる。相手が死んでいれば空。サーバー側で呼ぶ。 */
    @Requires("entity.attacker")
    Optional<CrossLiving> attacker();

    /**
     * 燃やす。火に強い生き物と、水の中では効かない。ブロックには火をつけない。死んでいれば何も起きない。サーバー側で呼ぶ。
     *
     * @param seconds 1 から 60。もっと長く燃えているときは、短くしない
     */
    @Requires("entity.ignite")
    void ignite(int seconds);
}
