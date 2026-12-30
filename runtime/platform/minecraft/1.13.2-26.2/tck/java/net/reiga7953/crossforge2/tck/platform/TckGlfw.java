package net.reiga7953.crossforge2.tck.platform;

import java.lang.reflect.Method;

/**
 * クライアント専用。本物のウィンドウとカーソルは動かさず、ゲームが登録した関数に値だけを渡す。
 * 1.18.2 までの Forge では、LWJGL がコンパイルの依存に入っていない。
 */
final class TckGlfw {
    private TckGlfw() {
    }

    static void cursor(long window, double x, double y) {
        call(window, "CursorPos", double.class, x, y);
    }

    /** ウィンドウの大きさ。最小化すると、ゲームは 0 と覚えて、カーソルの位置を計算できなくなる。 */
    static void size(long window, int width, int height) {
        call(window, "WindowSize", int.class, width, height);
    }

    private static void call(long window, String name, Class<?> type, Object first, Object second) {
        try {
            Class<?> callback = Class.forName("org.lwjgl.glfw.GLFW" + name + "CallbackI");
            Method set = Class.forName("org.lwjgl.glfw.GLFW").getMethod("glfwSet" + name + "Callback", long.class, callback);
            Object registered = set.invoke(null, window, null);
            set.invoke(null, window, registered);
            callback.getMethod("invoke", long.class, type, type).invoke(registered, window, first, second);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
