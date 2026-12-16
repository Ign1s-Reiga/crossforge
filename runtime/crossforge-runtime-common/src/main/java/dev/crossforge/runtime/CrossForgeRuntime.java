package dev.crossforge.runtime;

import dev.crossforge.api.Handle;
import dev.crossforge.api.Id;
import dev.crossforge.api.ModInitializer;
import dev.crossforge.api.item.DataKey;
import dev.crossforge.api.item.DataType;
import dev.crossforge.api.registry.BlockDef;
import dev.crossforge.api.registry.CrossBlock;
import dev.crossforge.api.registry.CrossItem;
import dev.crossforge.api.registry.ItemDef;
import dev.crossforge.api.registry.Registrar;
import dev.crossforge.api.world.CrossSound;
import dev.crossforge.spi.CrossForgeBackend;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.ServiceLoader;
import java.util.Set;

/**
 * ターゲットに依存しないランタイムの中心。生成された @Mod クラスが {@link #initialize} を呼び、
 * ターゲット別のランタイムがレジストリの確定時に {@link #freeze} を呼ぶ。
 */
public final class CrossForgeRuntime {
    private static CrossForgeRuntime instance;

    private final CrossForgeBackend backend;
    private final CapabilityTable capabilities;
    private final Set<String> registered = new HashSet<>();
    private final Map<Id, DataKey<?>> dataKeys = new HashMap<>();
    private boolean frozen;

    CrossForgeRuntime(CrossForgeBackend backend) {
        if (backend.spiLevel() != CrossForgeBackend.SPI_LEVEL) {
            throw new CrossForgeException("CF2001", "SPI の版が一致しません（ランタイム共通部 "
                    + CrossForgeBackend.SPI_LEVEL + "、" + backend.target() + " " + backend.spiLevel() + "）");
        }
        this.backend = backend;
        this.capabilities = new CapabilityTable(backend.target());
    }

    public static synchronized CrossForgeRuntime get() {
        if (instance == null) {
            List<CrossForgeBackend> found = new ArrayList<>();
            ServiceLoader.load(CrossForgeBackend.class, CrossForgeRuntime.class.getClassLoader()).forEach(found::add);
            if (found.size() != 1) {
                throw new CrossForgeException("CF2003", "backend は 1 つだけ必要ですが、" + found.size() + " 個見つかりました: " + found);
            }
            instance = new CrossForgeRuntime(found.get(0));
        }
        return instance;
    }

    public CrossForgeBackend backend() {
        return backend;
    }

    /** 実行中のターゲットの Capability Matrix。 */
    CapabilityTable capabilities() {
        return capabilities;
    }

    /**
     * MOD の共通コードを初期化する。NeoForge は MOD を並列に構築するため、ここで直列化する。
     *
     * @param apiVersion MOD がビルドされた API のバージョン（crossforge.toml の api）
     */
    public synchronized void initialize(String modId, String apiVersion, ModInitializer mod) {
        if (!isCompatible(apiVersion, capabilities.apiVersion())) {
            throw new CrossForgeException("CF2002", "MOD '" + modId + "' は API " + apiVersion
                    + " 向けですが、このランタイムが実装するのは API " + capabilities.apiVersion() + " です");
        }
        mod.onInitialize(new RuntimeModContext(this, modId, new ModRegistrar(modId)));
    }

    /** 世代が同じで、ランタイム側のマイナー版が同じか新しければ動く（設計書 12 章）。 */
    static boolean isCompatible(String required, String provided) {
        String[] r = required.split("\\.");
        String[] p = provided.split("\\.");
        return r.length == 2 && r[0].equals(p[0]) && Integer.parseInt(r[1]) <= Integer.parseInt(p[1]);
    }

    /** これ以降の登録を拒否する。プラットフォームが登録を始める直前に呼ぶ。何度呼んでもよい。 */
    public synchronized void freeze() {
        frozen = true;
    }

    /** 登録済みのデータキー。無ければ null。適合性テストと診断のために公開する。 */
    public synchronized DataKey<?> dataKey(Id id) {
        return dataKeys.get(id);
    }

    /** 1 つの MOD から見た登録の入口。名前空間は MOD ID に固定する。 */
    private final class ModRegistrar implements Registrar {
        private final String modId;

        ModRegistrar(String modId) {
            this.modId = modId;
        }

        @Override
        public Handle<CrossItem> item(String path, ItemDef def) {
            Objects.requireNonNull(def, "def");
            synchronized (CrossForgeRuntime.this) {
                return backend.registry().registerItem(claim("item", path), def);
            }
        }

        @Override
        public Handle<CrossBlock> block(String path, BlockDef def) {
            Objects.requireNonNull(def, "def");
            synchronized (CrossForgeRuntime.this) {
                // 置くためのアイテムも同じ ID で登録されるので、アイテム側の重複もここで調べる
                claim("item", path);
                return backend.registry().registerBlock(claim("block", path), def);
            }
        }

        @Override
        public Handle<CrossSound> sound(String path) {
            synchronized (CrossForgeRuntime.this) {
                return backend.registry().registerSound(claim("sound", path));
            }
        }

        @Override
        public <T> DataKey<T> dataKey(String path, DataType<T> type, T defaultValue) {
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(defaultValue, "defaultValue");
            synchronized (CrossForgeRuntime.this) {
                Id id = claim("data", path);
                DataKey<T> key = backend.registry().registerDataKey(id, type, defaultValue);
                dataKeys.put(id, key);
                return key;
            }
        }

        private Id claim(String kind, String path) {
            Id id = Id.of(modId, path);
            if (frozen) {
                throw new CrossForgeException("CF2101", "登録は onInitialize の中で行います。すでに締め切られています: " + id);
            }
            if (!registered.add(kind + " " + id)) {
                throw new CrossForgeException("CF2102", "同じ ID が 2 回登録されました: " + id);
            }
            return id;
        }
    }
}
