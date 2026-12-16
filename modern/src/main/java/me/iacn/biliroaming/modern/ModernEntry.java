package me.iacn.biliroaming.modern;

import android.util.Log;
import io.github.libxposed.api.XposedModule;

public final class ModernEntry extends XposedModule {
    private String process;

    @Override public void onModuleLoaded(ModuleLoadedParam param) {
        process = param.getProcessName();
    }

    @Override public void onPackageReady(PackageReadyParam param) {
        String pkg = param.getPackageName();
        if (!Targets.accepts(pkg, process)) return;
        String message = "ready api=" + getApiVersion() + " process=" + process;
        log(Log.INFO, "BiliRoaming102", message);
        Log.i("BiliRoaming102", message);
    }
}
