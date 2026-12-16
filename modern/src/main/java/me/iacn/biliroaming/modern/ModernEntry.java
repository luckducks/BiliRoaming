package me.iacn.biliroaming.modern;

import android.app.Activity;
import android.app.Application;
import android.app.Instrumentation;
import android.content.res.Resources;
import android.os.Bundle;

import java.util.concurrent.atomic.AtomicBoolean;
import io.github.libxposed.api.XposedModule;

public final class ModernEntry extends XposedModule {
    private String process;
    private Diagnostics diagnostics;
    private ModuleResources resources;
    private final AtomicBoolean registered = new AtomicBoolean();
    private final AtomicBoolean initialized = new AtomicBoolean();

    @Override public void onModuleLoaded(ModuleLoadedParam param) {
        process = param.getProcessName();
        diagnostics = new Diagnostics(this, process);
    }

    @Override public void onPackageReady(PackageReadyParam param) {
        String pkg = param.getPackageName();
        if (!Targets.accepts(pkg, process) || !registered.compareAndSet(false, true)) return;
        diagnostics.event("ready api=" + getApiVersion());
        try {
            var start = Reflect.method(Instrumentation.class, "callApplicationOnCreate", Application.class);
            new HookCompat(this).around(start, call -> {
                Application app = (Application) call.args[0];
                if (pkg.equals(app.getPackageName()) && initialized.compareAndSet(false, true)) {
                    try {
                        observe(app);
                    } catch (Exception e) {
                        diagnostics.failure("application setup failed", e);
                    }
                }
            }, call -> {
                if (call.error() == null && pkg.equals(((Application) call.args[0]).getPackageName())) {
                    diagnostics.event("application-complete");
                }
            });
        } catch (NoSuchMethodException e) {
            diagnostics.failure("missing application lifecycle", e);
        }
    }

    private void observe(Application app) {
        diagnostics.event("application");
        if (process.equals(app.getPackageName())) {
            app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
                @Override public void onActivityResumed(Activity activity) {
                    app.unregisterActivityLifecycleCallbacks(this);
                    diagnostics.event("first-resume");
                    me.iacn.biliroaming.XposedInit.late();
                }
                @Override public void onActivityCreated(Activity activity, Bundle state) {}
                @Override public void onActivityStarted(Activity activity) {}
                @Override public void onActivityPaused(Activity activity) {}
                @Override public void onActivityStopped(Activity activity) {}
                @Override public void onActivitySaveInstanceState(Activity activity, Bundle state) {}
                @Override public void onActivityDestroyed(Activity activity) {}
            });
        }
        try {
            var info = getModuleApplicationInfo();
            resources = new ModuleResources(app, info);
            diagnostics.event("resources=ok package=" + info.packageName);
            me.iacn.biliroaming.XposedInit.start(app, process, info.sourceDir, resources.resources, this);
        } catch (android.content.pm.PackageManager.NameNotFoundException | Resources.NotFoundException e) {
            diagnostics.failure("resources=unavailable", e);
        }
    }
}
