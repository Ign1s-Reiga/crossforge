package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;

/** 実体があとから決まるハンドル。backend が登録時に {@link #bind} を 1 回だけ呼ぶ。 */
public final class DeferredHandle<T> implements Handle<T> {
    private final Id id;
    private volatile T value;

    public DeferredHandle(Id id) {
        this.id = id;
    }

    public void bind(T boundValue) {
        if (value != null) {
            throw new IllegalStateException("ハンドルはすでに確定しています: " + id);
        }
        value = boundValue;
    }

    @Override
    public Id id() {
        return id;
    }

    @Override
    public boolean isBound() {
        return value != null;
    }

    @Override
    public T get() {
        T current = value;
        if (current == null) {
            throw new IllegalStateException("まだ登録が終わっていません: " + id);
        }
        return current;
    }
}
