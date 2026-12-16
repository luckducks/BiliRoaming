package me.iacn.biliroaming.modern;

/** Per-call state. Neither the continuation nor the framework chain escapes run(). */
final class Invocation {
    interface Step { void apply(Invocation call) throws Throwable; }
    interface Next { Object invoke(Object[] args) throws Throwable; }

    final Object receiver;
    final Object[] args;
    private boolean finished;
    private Object result;
    private Throwable error;

    private Invocation(Object receiver, Object[] args) {
        this.receiver = receiver;
        this.args = args;
    }
    Object result() { return result; }
    Throwable error() { return error; }
    void complete(Object value) {
        finished = true;
        result = value;
        error = null;
    }
    void fail(Throwable cause) {
        error = java.util.Objects.requireNonNull(cause);
        result = null;
        finished = true;
    }
    static Object run(Object receiver, Object[] args, Step before, Next next, Step after) throws Throwable {
        Invocation call = new Invocation(receiver, args);
        if (before != null) before.apply(call);
        if (!call.finished) {
            try {
                call.complete(next.invoke(args));
            } catch (Throwable t) {
                call.fail(t);
            }
        }
        if (after != null) after.apply(call);
        if (call.error != null) throw call.error;
        return call.result;
    }
}
