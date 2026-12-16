package me.iacn.biliroaming.modern;

import org.junit.Test;
import static org.junit.Assert.*;

public class CompatTest {
    static class Parent<T> {
        private int value;
        public T get() { return null; }
        public int choose(int i) { return i; }
    }
    static class Child extends Parent<String> {
        public Child() {}
        @Override public String get() { return "child"; }
        public int choose(Integer i) { return -1; }
        public void broken() { throw new IllegalStateException("fixture"); }
    }
    @Test public void exactTypesAndInheritance() throws Throwable {
        Child child = Reflect.constructor(Child.class).newInstance();
        assertEquals(4, Reflect.invoke(Reflect.method(Child.class, "choose", int.class), child, 4));
        assertEquals(-1, Reflect.invoke(Reflect.method(Child.class, "choose", Integer.class), child, 4));
        assertEquals(Parent.class, Reflect.field(Child.class, "value").getDeclaringClass());
        assertThrows(NoSuchMethodException.class, () -> Reflect.method(Child.class, "choose", long.class));
    }
    @Test public void noBridgeDuplicates() {
        assertEquals(1, Reflect.overloads(Child.class, "get").size());
        assertNull(Reflect.find("missing.Sample", getClass().getClassLoader()));
    }
    @Test public void preservesCause() {
        assertThrows(IllegalStateException.class, () -> Reflect.invoke(Reflect.method(Child.class, "broken"), new Child()));
    }
    @Test public void retryAndCloseOnce() {
        int[] count = {0};
        Registration registration = new Registration(() -> {
            if (++count[0] == 1) throw new IllegalStateException();
        });
        assertThrows(IllegalStateException.class, registration::close);
        registration.close();
        registration.close();
        assertEquals(2, count[0]);
    }
}
