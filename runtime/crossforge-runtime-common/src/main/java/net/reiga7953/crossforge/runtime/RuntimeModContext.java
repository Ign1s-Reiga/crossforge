package net.reiga7953.crossforge.runtime;

import net.reiga7953.crossforge.api.Capabilities;
import net.reiga7953.crossforge.api.ModContext;
import net.reiga7953.crossforge.api.Side;
import net.reiga7953.crossforge.api.Target;
import net.reiga7953.crossforge.api.network.Networking;
import net.reiga7953.crossforge.api.registry.Registrar;

import java.util.HashMap;
import java.util.Map;

/** MOD ごとに作る文脈。機能モジュールを足すときは、入口を modules に加える。 */
final class RuntimeModContext implements ModContext {
    private final CrossForgeRuntime runtime;
    private final String modId;
    private final Map<Class<?>, Object> modules;

    RuntimeModContext(CrossForgeRuntime runtime, String modId, Registrar registrar, Networking networking) {
        this.runtime = runtime;
        this.modId = modId;
        this.modules = new HashMap<>();
        modules.put(Registrar.class, registrar);
        modules.put(Networking.class, networking);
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
}
