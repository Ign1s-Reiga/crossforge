package net.reiga7953.crossforge.runtime;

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
    private final RuntimeWarnings warnings;
    private volatile boolean closed;

    /** @param warnings 検査しない場合は null */
    EventScope(RuntimeWarnings warnings) {
        this.warnings = warnings;
    }

    <T> T bind(Class<T> type, T wrapper) {
        return warnings == null ? wrapper
                : type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, new Bound(type, wrapper)));
    }

    @Override
    public void close() {
        closed = true;
    }

    /** backend が受け取れるのは自分で作った窓口だけなので、引数に渡すときはプロキシを外す。 */
    private static Object unwrap(Object argument) {
        if (argument != null && Proxy.isProxyClass(argument.getClass())) {
            InvocationHandler handler = Proxy.getInvocationHandler(argument);
            return handler instanceof Bound ? ((Bound) handler).wrapper : argument;
        }
        return argument;
    }

    private final class Bound implements InvocationHandler {
        private final Class<?> type;
        private final Object wrapper;

        Bound(Class<?> type, Object wrapper) {
            this.type = type;
            this.wrapper = wrapper;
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
