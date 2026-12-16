package me.iacn.biliroaming.modern;

import io.github.libxposed.api.XposedInterface;
import java.lang.reflect.Executable;
import java.util.Objects;

final class HookCompat {
    private final XposedInterface framework;
    HookCompat(XposedInterface framework) { this.framework = framework; }

    Registration around(Executable member, Invocation.Step before, Invocation.Step after) {
        if (before == null && after == null) throw new IllegalArgumentException("Missing callback");
        var handle = framework.hook(member).intercept(chain -> Invocation.run(chain.getThisObject(),
                chain.getArgs().toArray(), before, args -> chain.proceed(args), after));
        return new Registration(handle::unhook);
    }

    Registration before(Executable member, Invocation.Step step) { return around(member, step, null); }
    Registration after(Executable member, Invocation.Step step) { return around(member, null, step); }

    interface Replacement { Object apply(Invocation call) throws Throwable; }
    Registration replace(java.lang.reflect.Method method, Replacement replacement) {
        Objects.requireNonNull(replacement);
        return before(method, call -> call.complete(replacement.apply(call)));
    }
}
