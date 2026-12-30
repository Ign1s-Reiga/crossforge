package net.reiga7953.crossforge2.api.registry;

/** 置いたときの向きの決め方。水平の 4 方向だけの項目では、上か下になるときに、プレイヤーを向く水平の向きを使う。 */
public enum Placement {
    /** 置いたプレイヤーのほうを向く。かまどやチェストと同じ。 */
    TOWARD_PLAYER,
    /** クリックした面と同じ向き。松明や額縁と同じ。 */
    CLICKED_FACE
}
