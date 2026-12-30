package net.reiga7953.crossforge2.spi;

import net.reiga7953.crossforge2.api.Side;
import net.reiga7953.crossforge2.api.Target;

import java.util.Optional;

/**
 * ターゲットごとのランタイムが実装する契約。ServiceLoader で 1 つだけ見つかる前提とする。
 * ターゲットに依存しない処理（Capability の問い合わせ、凍結、重複の検査）は crossforge2-runtime-common が持つ。
 * MOD は SPI に依存しないので、SPI の変更はランタイムの再リリースで吸収できる。
 */
public interface CrossForgeBackend {
    /** この SPI の版。ランタイムが返す {@link #spiLevel()} と一致しなければ起動を止める（CF2001）。 */
    int SPI_LEVEL = 6;

    Target target();

    int spiLevel();

    Side physicalSide();

    /** 開発環境で動いているか。true なら、誤用を見つけるための検査が増える。 */
    boolean isDevelopment();

    /** 警告をログに出す。重複を省くのは crossforge2-runtime-common の役目。 */
    void warn(String message);

    /** 起動を止めるエラーを、ローダーのエラー画面に内容が出る例外に替える。そのままで表示されるローダーなら何もしなくてよい。 */
    default RuntimeException startupFailure(RuntimeException problem) {
        return problem;
    }

    RegistryBackend registry();

    StackBackend stacks();

    NetworkBackend network();

    /** 現代版だけの機能。提供しないターゲットは空のままにし、Capability Matrix に unsupported と書く。 */
    default Optional<AttachmentBackend> attachments() {
        return Optional.empty();
    }

    /** 空なら、MOD は Fluids モジュールを取得できない（CF2004）。 */
    default Optional<FluidBackend> fluids() {
        return Optional.empty();
    }

    /** 空なら、MOD は BlockEntities モジュールを取得できない（CF2004）。 */
    default Optional<BlockEntityBackend> blockEntities() {
        return Optional.empty();
    }

    /** 空なら、MOD は Screens モジュールを取得できない（CF2004）。提供するなら {@link #blockEntities()} も提供する。 */
    default Optional<ScreenBackend> screens() {
        return Optional.empty();
    }

    /** 空なら、MOD は Recipes モジュールを取得できない（CF2004）。提供するなら {@link #blockEntities()} も提供する。 */
    default Optional<RecipeBackend> recipes() {
        return Optional.empty();
    }

    /** 空なら、MOD は Entities モジュールを取得できない（CF2004）。提供するなら {@link #blockEntities()} も提供する。 */
    default Optional<EntityBackend> entities() {
        return Optional.empty();
    }

    /** 空なら、MOD は Mobs モジュールを取得できない（CF2004）。提供するなら {@link #entities()} も提供する。 */
    default Optional<MobBackend> mobs() {
        return Optional.empty();
    }

    /** 空なら、MOD は Gear モジュールを取得できない（CF2004）。提供するなら {@link #entities()} も提供する。 */
    default Optional<GearBackend> gear() {
        return Optional.empty();
    }

    /** 空なら、MOD は Projectiles モジュールを取得できない（CF2004）。 */
    default Optional<ProjectileBackend> projectiles() {
        return Optional.empty();
    }

    /** 空なら、MOD は Equipment モジュールを取得できない（CF2004）。提供するなら {@link #entities()} も提供する。 */
    default Optional<EquipmentBackend> equipment() {
        return Optional.empty();
    }

    /** 空なら、MOD は Loot モジュールを取得できない（CF2004）。 */
    default Optional<LootBackend> loot() {
        return Optional.empty();
    }

    /** 空なら、MOD は Enchantments モジュールを取得できない（CF2004）。 */
    default Optional<EnchantmentBackend> enchantments() {
        return Optional.empty();
    }

    /** 空なら、MOD は WorldData モジュールを取得できない（CF2004）。 */
    default Optional<WorldDataBackend> worldData() {
        return Optional.empty();
    }
}
