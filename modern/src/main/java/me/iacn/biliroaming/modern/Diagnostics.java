package me.iacn.biliroaming.modern;

import android.util.Log;
import io.github.libxposed.api.XposedInterface;

final class Diagnostics {
    private final XposedInterface framework;
    private final String process;
    Diagnostics(XposedInterface framework, String process) {
        this.framework = framework;
        this.process = process;
    }
    void event(String stage) { if (me.iacn.biliroaming.BuildConfig.DEBUG) write(Log.INFO, stage); }
    void failure(String stage, Throwable cause) {
        write(Log.ERROR, stage + " error=" + cause.getClass().getSimpleName());
    }
    private void write(int level, String stage) {
        String message = stage + " process=" + process + " pid=" + android.os.Process.myPid();
        Log.println(level, "BiliRoaming102", message);
        try { framework.log(level, "BiliRoaming102", message); }
        catch (RuntimeException ignored) { /* Logcat remains available. */ }
    }
}
