# 14. バージョン固有実装方式

> **実装の状況**
>
> - 固有実装の仕組みは未実装。`ModContext.service`、`@TargetService`、`@Implements`、`Native` は無い。`service` は、仕組みができるまで API から外してある。
> - 検査のうち動くのは、共通コードの Minecraft 参照（CF1101）と Java 8 でのコンパイルだけ。

固有実装は、共通コードが宣言した interface をターゲット別ソースセットが実装する形に限る。

```java
// src/common/java — 共通コードが「欲しいもの」を宣言する
@TargetService
public interface HammerEffects {
    void spawnImpact(CrossWorld world, Position pos);
}

// 共通コードからの利用。無ければ何もしない、という fallback を明示する
ctx.service(HammerEffects.class)
   .ifPresent(fx -> fx.spawnImpact(world, pos));
```

```java
// src/neoforge262/java — 公式名と Java 25 で書ける
@Implements(HammerEffects.class)
public final class HammerEffectsNeoForge implements HammerEffects {
    @Override
    public void spawnImpact(CrossWorld world, Position pos) {
        ServerLevel level = Native.unwrap(world, ServerLevel.class);
        // NeoForge 26.2 の API を直接使う
    }
}
```

- **解決。** 生成器が `@Implements` を集めてターゲット別のサービス表を生成する。リフレクションによるクラスパス走査はしない。
- **必須と任意。** `@TargetService(required = true)` なら、実装の無いターゲットはビルドエラー(CF1401)。既定の任意扱いでは `Optional` が空になる。
- **境界の越え方。** `Native.unwrap` は固有ソースセットからしか見えないクラスで、共通コードのクラスパスには存在しない。

## 検出と検証

| 検査 | 方法 | 失敗時 |
| --- | --- | --- |
| 共通コードの Minecraft 参照 | クラスパスに無いのでコンパイル不能。加えて成果物の定数プールを走査し、文字列によるリフレクション参照を検出 | CF1101 |
| 共通コードの Java 8 超過 | `--release 8` でコンパイル | javac のエラー |
| 固有コードの存在範囲 | ソースセット名と `crossforge.toml` のターゲットを照合 | CF1402 |
| サービス実装の過不足 | `@TargetService` と `@Implements` の突き合わせ | CF1401、CF1403 |
| 固有コードの比率 | ターゲットごとの固有クラス数と行数を `report.json` に記録 | 警告なし。推移を見るための指標 |
| クライアント専用クラスのサーバー参照 | 固有コードのバイトコードを走査し、物理クライアント限定の型への到達経路を検出 | CF1404 |
