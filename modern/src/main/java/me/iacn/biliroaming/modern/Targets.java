package me.iacn.biliroaming.modern;

import java.util.Arrays;
import java.util.List;

final class Targets {
    static final List<String> PACKAGES = Arrays.asList("tv.danmaku.bili", "com.bilibili.app.blue",
            "com.bilibili.app.in", "tv.danmaku.bilibilihd");

    static boolean accepts(String pkg, String process) {
        return PACKAGES.contains(pkg) && (pkg.equals(process) || (pkg + ":web").equals(process)
                || (pkg + ":download").equals(process));
    }
}
