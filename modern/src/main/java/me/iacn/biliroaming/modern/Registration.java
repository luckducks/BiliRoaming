package me.iacn.biliroaming.modern;

import java.util.Objects;

/** Release references after successful removal; allow retry if removal failed. */
final class Registration implements AutoCloseable {
    private Runnable remove;
    Registration(Runnable remove) { this.remove = Objects.requireNonNull(remove); }
    @Override public synchronized void close() {
        if (remove == null) return;
        remove.run();
        remove = null;
    }
}
