package net.reiga7953.crossforge2.api;

/** 実行中のターゲットの Capability Matrix への問い合わせ。 */
public interface Capabilities {
    /** 表に無い名前は {@link CapabilityStatus#UNSUPPORTED} を返す。 */
    CapabilityStatus status(String capability);

    default boolean isUsable(String capability) {
        return status(capability).isUsable();
    }

    /** 使える場合だけ処理を実行する。使えないときの代替は呼び出し側が明示的に書く。 */
    default boolean ifUsable(String capability, Runnable action) {
        if (!isUsable(capability)) {
            return false;
        }
        action.run();
        return true;
    }
}
