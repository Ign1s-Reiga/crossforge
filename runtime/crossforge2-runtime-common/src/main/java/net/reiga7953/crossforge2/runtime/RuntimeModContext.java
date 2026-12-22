package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Capabilities;
import net.reiga7953.crossforge2.api.ModContext;
import net.reiga7953.crossforge2.api.Side;
import net.reiga7953.crossforge2.api.Target;

import java.util.Map;

/** MOD ごとに作る文脈。 */
final class RuntimeModContext implements ModContext {
    private final CrossForgeRuntime runtime;
    private final String modId;
    private final Map<Class<?>, Object> modules;

    RuntimeModContext(CrossForgeRuntime runtime, String modId, Map<Class<?>, Object> modules) {
        this.runtime = runtime;
        this.modId = modId;
        this.modules = modules;
    }

    @Override
    public String modId() {
        return modId;
    }

    @Override
    public Target target() {
        return runtime.backend().target();
    }

    @Override
    public Side physicalSide() {
        return runtime.backend().physicalSide();
    }

    @Override
    public Capabilities capabilities() {
        return runtime.capabilities();
    }

    @Override
    public <M> M module(Class<M> moduleApi) {
        Object module = modules.get(moduleApi);
        if (module == null) {
            throw new CrossForgeException("CF2004", target() + " のランタイムは " + moduleApi.getSimpleName() + " を提供していません",
                    "ctx.capabilities().isUsable(...) で使えることを確かめてから取得します");
        }
        return moduleApi.cast(module);
    }
}
