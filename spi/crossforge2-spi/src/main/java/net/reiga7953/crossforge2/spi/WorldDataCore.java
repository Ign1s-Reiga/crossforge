package net.reiga7953.crossforge2.spi;

/** {@link WorldDataBackend} が保存する中身。形は設計書 26 章。 */
public interface WorldDataCore {
    /** 壊れた内容でも例外を投げない。 */
    void load(SaveReader in);

    void save(SaveWriter out);
}
