package me.iacn.biliroaming.utils;

import java.lang.reflect.Executable;

public final class MethodHookParam {
    public final Executable method;
    public final Object thisObject;
    public final Object[] args;
    public boolean finished;
    private Object result;
    private Throwable throwable;
    public MethodHookParam(Executable method, Object receiver, Object[] args) {
        this.method = method;
        this.thisObject = receiver;
        this.args = args;
    }
    public Object getResult() { return result; }
    public Throwable getThrowable() { return throwable; }
    public boolean hasThrowable() { return throwable != null; }
    public void setResult(Object value) { result = value; throwable = null; finished = true; }
    public void setThrowable(Throwable t) { result = null; throwable = t; finished = true; }
}
