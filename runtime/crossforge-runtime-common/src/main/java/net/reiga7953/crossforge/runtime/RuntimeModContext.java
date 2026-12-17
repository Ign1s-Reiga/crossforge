package net.reiga7953.crossforge.runtime;

import net.reiga7953.crossforge.api.Capabilities;
import net.reiga7953.crossforge.api.ModContext;
import net.reiga7953.crossforge.api.Side;
import net.reiga7953.crossforge.api.Target;
import net.reiga7953.crossforge.api.registry.Registrar;

import java.util.Collections;
import java.util.Map;
import java.util.Optional;

/** MOD ごとに作る文脈。機能モジュールを足すときは、入口を modules に加える。 */
final class RuntimeModContext implements ModContext {
    private final CrossForgeRuntime runtime;
    private final String modId;
    private final Map<Class<?>, Object> modules;

    RuntimeModContext(CrossForgeRuntime runtime, String modId, Registrar registrar) {
        this.runtime = runtime;
        this.modId = modId;
        this.modules = Collections.singletonMap(Registrar.class, registrar);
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
            throw new IllegalStateException(target() + " のランタイムは " + moduleApi.getName() + " を提供していません");
        }
        return moduleApi.cast(module);
    }

    @Override
    public <S> Optional<S> service(Class<S> type) {
        return runtime.backend().service(modId, type);
    }
}
