package me.iacn.biliroaming.modern;

import org.junit.Test;
import static org.junit.Assert.*;

public class TargetsTest {
    @Test public void processBoundary() {
        for (String pkg : Targets.PACKAGES) {
            assertTrue(Targets.accepts(pkg, pkg));
            assertTrue(Targets.accepts(pkg, pkg + ":web"));
            assertTrue(Targets.accepts(pkg, pkg + ":download"));
            assertFalse(Targets.accepts(pkg, pkg + ":webview"));
            assertFalse(Targets.accepts(pkg, null));
        }
        assertFalse(Targets.accepts("tv.danmaku.bili", "com.bilibili.app.blue"));
        assertFalse(Targets.accepts("unrelated", "unrelated"));
    }
}
