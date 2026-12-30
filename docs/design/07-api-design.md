# 7. API設計

> **実装の状況**
>
> - 機能モジュールの入口は `ctx.registrar()` / `ctx.events()` ではなく `ctx.module(Registrar.class)` に変えた（理由は [README.md](../README.md)）。下のコード例は変更後の形に直してある。
> - `EventBus` は未定義。右クリックの挙動は `ItemDef.onUse` と `BlockDef.onUse` で受ける。
> - 「ブロック」の節は、設計書に無かった内容を実装に合わせて書き足したもの。
> - `ModContext.service` は、実装する仕組みができるまで外した（理由は [README.md](../README.md)）。下のコード例からも除いてある。
> - 公開している型とメンバーの一覧は `api/api-1.0.txt`。下の「設計規則」の型の制限と合わせて、`ApiSurfaceTest` が検査する。
> - 耐久値を持つアイテムに 2 以上のスタック数を指定すると、定義の時点で例外になる。

共通APIは「両ターゲットで意味が一致する操作」だけを載せ、型はすべて CrossForge 自身の interface にする。

## 設計規則

- 公開型は interface、final な値クラス、enum のみ。Minecraft、Forge、NeoForge、DFU、Netty、Guava の型を公開シグネチャに出さない。
- 文字列IDは `Id`(namespace と path)で統一する。`Id` は Minecraft が許す文字をすべて受け付け、登録できる名前だけを小文字スネークケースに制限する。
- 登録は遅延ハンドル `Handle<T>` を返す。実体の生成時期は backend が決める。
- 例外ではなく Capability で機能差を表す。任意機能は `Optional` か Capability 問い合わせを経由する。
- API に default メソッドの追加は許すが、既存メソッドの意味変更はメジャー更新でのみ行う。

## NeoForge から採る語彙と採らないもの

| NeoForge の概念 | CrossForge での扱い |
| --- | --- |
| `DeferredRegister` / `DeferredHolder` | `Registrar` / `Handle<T>` として採用。登録時期を隠す構造が 1.12.2 の `RegistryEvent` とも合う |
| MOD バスとゲームバスの区別 | 採用しない。`EventBus` 1本にし、ライフサイクルは `ModInitializer` のフェーズで表す |
| `Dist` と `FMLEnvironment` | `Side`(物理側)と `ctx.isClientWorld()`(論理側)として採用 |
| Data Components(型付きキー) | `DataKey<T>` として採用。1.12.2 では NBT に写す |
| payload 登録型の networking | `crossforge-networking` の型付きメッセージの手本にする |
| Data Attachments、Capabilities、Codec、データパックレジストリ | API 1 では採用しない。必要なものは `crossforge-modern` に置く |
| Minecraft 型を引数に取る全イベント | 採用しない。イベントは CrossForge の型で再定義する |

## コア型

```java
package net.reiga7953.crossforge.api;

public interface ModInitializer {
    /** レジストリ確定前に1回だけ呼ばれる。登録と購読はここで行う。 */
    void onInitialize(ModContext ctx);
}

public interface ModContext {
    String modId();
    Target target();                 // 例: forge-1.12.2
    Side physicalSide();             // CLIENT / DEDICATED_SERVER
    <M> M module(Class<M> moduleApi);         // 機能モジュールの入口。例: ctx.module(Registrar.class)
    Capabilities capabilities();
}

public final class Id {
    public static Id of(String namespace, String path) { /* 検証つき */ }
    public String namespace();
    public String path();
}
```

## 登録

```java
public interface Registrar {
    Handle<CrossItem> item(String path, ItemDef def);
    Handle<CrossBlock> block(String path, BlockDef def);   // 置くためのアイテムも同じ ID で登録される
    Handle<CrossSound> sound(String path);
    <T> DataKey<T> dataKey(String path, DataType<T> type, T defaultValue);
}

public final class ItemDef {
    public static ItemDef create();
    public ItemDef maxStackSize(int n);
    public ItemDef durability(int maxDamage);     // 指定時は stack size 1
    public ItemDef creativeTab(CreativeTab tab);  // 中立の列挙。backend が実タブへ写す
    public ItemDef onUse(ItemUseHandler handler);
    public ItemDef copy();                        // 登録した時点の内容が使われる
}

@FunctionalInterface
public interface ItemUseHandler {
    UseResult use(ItemUseContext ctx);
}
```

## ブロック

API 1.0 のブロックは、状態を持たない立方体だけを扱う。壊すと自分自身を 1 個落とす。

```java
public final class BlockDef {
    public static BlockDef create(BlockMaterial material);   // STONE, METAL, WOOD, DIRT
    public BlockDef strength(float hardness, float resistance);
    public BlockDef creativeTab(CreativeTab tab);
    public BlockDef onUse(BlockUseHandler handler);
}

public interface BlockUseContext extends ItemUseContext {
    BlockPosition position();
}
```

- **材質でまとめて指定する。** 音、合う道具、道具が無いとドロップしないかどうかは `BlockMaterial` が決める。1.12.2 の `Material` と、26.2 の `requiresCorrectToolForDrops` や採掘タグは仕組みが違い、個別の設定にすると片方で表せない組み合わせができるため。
- **道具の等級は指定できない。** 「鉄以上のつるはしが必要」のような指定は未対応。
- **強さは現代版の数値で書く。** 1.12.2 の `setResistance` は単位が違い、ランタイムが換算する。
- **`onUse` の戻り値。** `SUCCESS` と `CONSUME` は「処理した」で、手に持ったアイテムの使用や設置は行われない。`PASS` と `FAIL` は「処理しなかった」で、アイテムの使用に進む。この区別は両ターゲットで同じになる。

## ItemStack とデータ

```java
public interface CrossItemStack {
    Id itemId();
    int count();
    boolean isEmpty();

    <T> T get(DataKey<T> key);            // 未設定なら既定値
    <T> void set(DataKey<T> key, T value);
    void remove(DataKey<?> key);

    int damage();
    int maxDamage();
    /** 耐久を減らす。0 になれば破壊し true を返す。サーバー側でのみ効果を持つ。 */
    boolean damage(int amount, CrossPlayer cause);
}

public final class DataType<T> {
    public static final DataType<Integer> INT;
    public static final DataType<String> STRING;
    public static final DataType<Boolean> BOOL;
}
```

`DataKey` は必ず `Registrar.dataKey` で事前登録する。現代版では Data Component 型の登録がレジストリ確定前に必要なためで、この制約を API 側の形にしておけば 1.12.2 でも同じコードが動く。保存先は次のとおり。

| ターゲット | 保存先 | 同期 |
| --- | --- | --- |
| forge-1.12.2 | ItemStack の NBT。`crossforge` 複合タグ配下に `<namespace>:<path>` をキーとして格納 | スタックの NBT 同期に乗る |
| neoforge-1.21.1、neoforge-26.2 | `DataKey` ごとに登録した Data Component 型 | 永続化とネットワーク同期の両方を登録時に指定 |

## イベントと文脈

```java
public interface ItemUseContext {
    CrossPlayer player();
    CrossItemStack stack();
    Hand hand();
    CrossWorld world();
    boolean isClientWorld();
}

public interface CrossWorld {
    boolean isClient();
    /** サーバー側で呼ぶと、周囲の全プレイヤーに再生される。 */
    void playSound(Position pos, Handle<CrossSound> sound, SoundCategory category,
                   float volume, float pitch);
}

public enum UseResult { SUCCESS, CONSUME, PASS, FAIL }
```

`UseResult` は現代版の4値に合わせる。1.12.2 の backend は `CONSUME` を `SUCCESS` に写し、腕振りの差は `limited` として Capability Matrix に記録する。

## 通信（API 1.1）

設計書に無かった内容を、実装に合わせて書き足した節。

```java
public interface Networking {                                  // ctx.module(Networking.class)
    <T> MessageToServer<T> toServer(String path, MessageCodec<T> codec, MessageHandler<T> handler);
    <T> MessageToClient<T> toClient(String path, MessageCodec<T> codec, MessageHandler<T> handler);
}
public interface MessageToServer<T> { void send(T message); }
public interface MessageToClient<T> { void send(CrossPlayer player, T message); void sendToAll(T message); }
public interface MessageHandler<T> { void handle(T message, MessageContext ctx); }
```

- **向きを型で分ける。** 送れない側で送るコードの多くを、コンパイルの時点で防ぐ。残りは CF2302 で知らせる。
- **変換は共通部が行う。** 読み書きの形式、30000 バイトの上限、ID による振り分けは `crossforge-runtime-common` にあり、両ターゲットで同じバイト列が流れる。backend はバイト列を 1 本の通信路で運ぶだけ。
- **上限は小さい方に合わせる。** どちらの版も、クライアントから送れるのは 32767 バイトまで。サーバーから送る分はもっと大きくできるが、向きによる違いを無くした。
- **届いた内容は信用しない。** 長さは残りの量と比べてから読み、読めないもの、登録していないもの、向きの違うもの、読み残しのあるものは捨てる（CF2301）。警告はプレイヤーごとに 1 回だけ。
- **処理中の例外はプラットフォームに任せる。** どちらの版もログに残して続行し、サーバーは止まらない。

## 現代版だけの機能（API 1.1）

`crossforge-modern` は、提供しないターゲットではモジュール自体を取得できない（CF2004）。共通コードは Capability を確かめてから取得し、確かめずに使うとビルドが止まる（CF1201）。

最初の機能は、プレイヤーの Data Attachment。NeoForge の `getData` は既定値を書き込むので、読むだけでは保存されない `getExistingData` を使う。クライアントへの同期は行わない。

## MVP の共通コード全体

```java
public final class ExampleMod implements ModInitializer {
    public static final String MOD_ID = "examplemod";

    @Override
    public void onInitialize(ModContext ctx) {
        Registrar r = ctx.module(Registrar.class);
        final DataKey<Integer> uses = r.dataKey("uses", DataType.INT, 0);
        final Handle<CrossSound> clang = r.sound("copper_hammer_use");

        r.item("copper_hammer", ItemDef.create()
            .durability(128)
            .creativeTab(CreativeTab.TOOLS)
            .onUse(use -> {
                if (use.isClientWorld()) return UseResult.SUCCESS;
                CrossItemStack stack = use.stack();
                stack.set(uses, stack.get(uses) + 1);
                stack.damage(1, use.player());
                use.world().playSound(use.player().position(), clang,
                        SoundCategory.PLAYERS, 1.0f, 1.0f);
                return UseResult.SUCCESS;
            }));
    }
}
```

翻訳、モデル、レシピは `src/common/resources/crossforge/` に中立形式で置く([10章](10-build-pipeline.md))。
