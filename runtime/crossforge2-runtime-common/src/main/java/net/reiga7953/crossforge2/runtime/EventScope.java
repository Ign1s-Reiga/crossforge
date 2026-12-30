package net.reiga7953.crossforge2.runtime;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Arrays;

/**
 * イベント 1 回の範囲。API の窓口（CrossItemStack など）はこの範囲でだけ有効なので、終わったあとに使われたら CF2203 で知らせる。
 * 窓口を動的プロキシで包むため、backend 側の実装は要らない。呼び出しが遅くなるので、開発中だけ使う。
 */
final class EventScope implements AutoCloseable {
    /** このスレッドで処理中の、検査する範囲。 */
    private static final ThreadLocal<EventScope> CURRENT = new ThreadLocal<>();

    private final RuntimeWarnings warnings;
    /** イベントの中で起きたイベントなら、外側の範囲。 */
    private final EventScope outer = CURRENT.get();
    private volatile boolean closed;

    /** @param warnings 検査しない場合は null。検査するなら、必ず同じスレッドで閉じる */
    EventScope(RuntimeWarnings warnings) {
        this.warnings = warnings;
        if (warnings != null) {
            CURRENT.set(this);
        }
    }

    /** 処理中のイベントの範囲でだけ有効にする。検査していないか、イベントの外なら、そのまま返す。 */
    static <T> T bindToCurrent(Class<T> type, T wrapper) {
        EventScope current = CURRENT.get();
        return current == null ? wrapper : current.bind(type, wrapper);
    }

    <T> T bind(Class<T> type, T wrapper) {
        return warnings == null ? wrapper
                : type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, new Bound(type, wrapper)));
    }

    @Override
    public void close() {
        closed = true;
        if (warnings != null) {
            CURRENT.set(outer);
        }
    }

    /** backend が受け取れるのは自分で作った窓口だけなので、引数に渡すときはプロキシを外す。 */
    static Object unwrap(Object argument) {
        if (argument != null && Proxy.isProxyClass(argument.getClass())) {
            InvocationHandler handler = Proxy.getInvocationHandler(argument);
            return handler instanceof Bound ? ((Bound) handler).wrapper : argument;
        }
        return argument;
    }

    /** 窓口を渡した範囲。検査していない窓口なら null。 */
    static EventScope of(Object wrapper) {
        InvocationHandler handler = Proxy.isProxyClass(wrapper.getClass()) ? Proxy.getInvocationHandler(wrapper) : null;
        return handler instanceof Bound ? ((Bound) handler).scope() : null;
    }

    private final class Bound implements InvocationHandler {
        private final Class<?> type;
        private final Object wrapper;

        Bound(Class<?> type, Object wrapper) {
            this.type = type;
            this.wrapper = wrapper;
        }

        EventScope scope() {
            return EventScope.this;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] arguments) throws Throwable {
            if (closed && method.getDeclaringClass() != Object.class) {
                // 0 はこのメソッド、1 はプロキシ、2 が窓口を使った場所
                warnings.warn("CF2203", type.getSimpleName() + " をイベントが終わったあとに使っています: " + new Throwable().getStackTrace()[2],
                        "フィールドなどに保持せず、必要な値だけをイベントの中で取り出します");
            }
            try {
                return method.invoke(wrapper, arguments == null ? null : Arrays.stream(arguments).map(EventScope::unwrap).toArray());
            } catch (InvocationTargetException e) {
                throw e.getCause();
            }
        }
    }
}
