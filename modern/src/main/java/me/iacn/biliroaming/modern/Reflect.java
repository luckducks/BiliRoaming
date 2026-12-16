package me.iacn.biliroaming.modern;

import java.lang.reflect.*;
import java.util.*;

/** Explicit loader and signatures keep host and module types separate. */
final class Reflect {
    private Reflect() {}

    static Class<?> find(String name, ClassLoader loader) {
        try { return Class.forName(name, false, loader); }
        catch (ClassNotFoundException missing) { return null; }
    }

    static Method method(Class<?> owner, String name, Class<?>... signature) throws NoSuchMethodException {
        for (Class<?> c = owner; c != null; c = c.getSuperclass()) {
            try { return c.getDeclaredMethod(name, signature); }
            catch (NoSuchMethodException ignored) { /* try parent */ }
        }
        return owner.getMethod(name, signature); // inherited interface methods
    }

    static Field field(Class<?> owner, String name) throws NoSuchFieldException {
        for (Class<?> c = owner; c != null; c = c.getSuperclass()) {
            try { return c.getDeclaredField(name); }
            catch (NoSuchFieldException ignored) { /* try parent */ }
        }
        throw new NoSuchFieldException(owner.getName() + "." + name);
    }

    static List<Method> overloads(Class<?> owner, String name) {
        List<Method> result = new ArrayList<>();
        for (Method m : owner.getDeclaredMethods()) {
            if (m.getName().equals(name) && !m.isBridge() && !Modifier.isAbstract(m.getModifiers())) {
                result.add(m);
            }
        }
        return result;
    }

    static <T> Constructor<T> constructor(Class<T> type, Class<?>... signature) throws NoSuchMethodException {
        return type.getDeclaredConstructor(signature);
    }

    static Object invoke(Method method, Object receiver, Object... args) throws Throwable {
        try { return method.invoke(receiver, args); }
        catch (InvocationTargetException e) { throw e.getCause(); }
    }
}
