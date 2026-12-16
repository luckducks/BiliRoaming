package me.iacn.biliroaming.modern;

import org.junit.Test;
import static org.junit.Assert.*;

public class InvocationTest {
    @Test public void argumentAndResultChange() throws Throwable {
        Object result = Invocation.run(null, new Object[]{1}, c -> c.args[0] = 4,
                args -> (int) args[0] + 1, c -> c.complete((int) c.result() * 2));
        assertEquals(10, result);
    }
    @Test public void explicitNullSkipsNext() throws Throwable {
        assertNull(Invocation.run(null, new Object[0], c -> c.complete(null),
                args -> { throw new AssertionError(); }, null));
    }
    @Test public void preserveFailure() {
        Exception failure = new Exception();
        int[] calls = {0};
        assertSame(failure, assertThrows(Exception.class, () -> Invocation.run(null, new Object[0],
                null, args -> { calls[0]++; throw failure; }, c -> assertSame(failure, c.error()))));
        assertEquals(1, calls[0]);
    }
    @Test public void explicitRecovery() throws Throwable {
        assertEquals(3, Invocation.run(null, new Object[0], null,
                args -> { throw new IllegalStateException(); }, c -> c.complete(3)));
    }
}
