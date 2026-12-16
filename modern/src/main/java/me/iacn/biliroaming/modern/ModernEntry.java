package me.iacn.biliroaming.modern;

import android.app.Activity;
import android.app.Application;
import android.app.Instrumentation;
import android.content.res.Resources;
import android.os.Bundle;
import android.util.Log;
import java.util.concurrent.atomic.AtomicBoolean;
import io.github.libxposed.api.XposedModule;

public final class ModernEntry extends XposedModule {
    private String process;
    private final AtomicBoolean registered = new AtomicBoolean();
    private final AtomicBoolean initialized = new AtomicBoolean();

    @Override public void onModuleLoaded(ModuleLoadedParam param) {
        process = param.getProcessName();
    }

    @Override public void onPackageReady(PackageReadyParam param) {
        String pkg = param.getPackageName();
        if (!Targets.accepts(pkg, process) || !registered.compareAndSet(false, true)) return;
        String message = "ready api=" + getApiVersion() + " process=" + process;
        log(Log.INFO, "BiliRoaming102", message);
        Log.i("BiliRoaming102", message);
        try {
            var start = Instrumentation.class.getMethod("callApplicationOnCreate", Application.class);
            hook(start).intercept(chain -> Invocation.run(chain.getThisObject(),
                    chain.getArgs().toArray(), call -> {
                Application app = (Application) call.args[0];
                if (pkg.equals(app.getPackageName()) && initialized.compareAndSet(false, true)) {
                    try {
                        observe(app);
                    } catch (Exception e) {
                        Log.e("BiliRoaming102", "application setup failed", e);
                    }
                }
            }, args -> chain.proceed(args), call -> {
                if (call.error() == null && pkg.equals(((Application) call.args[0]).getPackageName())) {
                    Log.i("BiliRoaming102", "application-complete process=" + process);
                }
            }));
        } catch (NoSuchMethodException e) {
            Log.e("BiliRoaming102", "missing application lifecycle", e);
        }
    }

    private void observe(Application app) {
        Log.i("BiliRoaming102", "application process=" + process);
        if (process.equals(app.getPackageName())) {
            app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
                @Override public void onActivityResumed(Activity activity) {
                    app.unregisterActivityLifecycleCallbacks(this);
                    Log.i("BiliRoaming102", "first-resume process=" + process);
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
            Resources res = app.getPackageManager().getResourcesForApplication(info);
            String marker = res.getString(info.descriptionRes);
            Log.i("BiliRoaming102", "resources=" + res.getResourcePackageName(info.descriptionRes)
                    + " nonempty=" + !marker.isEmpty() + " process=" + process);
        } catch (android.content.pm.PackageManager.NameNotFoundException | Resources.NotFoundException e) {
            Log.w("BiliRoaming102", "module resources unavailable", e);
        }
    }
}
