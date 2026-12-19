package de.robv.android.xposed;

import android.util.Log;

import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Member;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

import io.github.libxposed.api.XposedInterface;

/** Lớp đệm tối thiểu của XposedBridge (API 82) trên libxposed API 102. */
public final class XposedBridge {
    private static volatile XposedInterface module;
    private static final ThreadLocal<Set<Member>> BYPASS =
            ThreadLocal.withInitial(HashSet::new);

    private XposedBridge() {}

    public static void init(XposedInterface m) { module = m; }

    public static void log(String text) { Log.i("AppPatcher", String.valueOf(text)); }
    public static void log(Throwable t) { Log.i("AppPatcher", "error", t); }

    public static XC_MethodHook.Unhook hookMethod(Member member, XC_MethodHook callback) {
        XposedInterface m = module;
        if (m == null) throw new IllegalStateException("XposedBridge shim not initialized");
        XposedInterface.HookHandle handle = m.hook((Executable) member).intercept(chain -> {
            if (BYPASS.get().contains(member)) return chain.proceed();
            XC_MethodHook.MethodHookParam param = new XC_MethodHook.MethodHookParam();
            param.method = member;
            param.thisObject = chain.getThisObject();
            param.args = chain.getArgs().toArray(new Object[0]);
            callback.beforeHookedMethod(param);
            if (!param.isReturnEarly()) {
                try {
                    param.setResultInternal(chain.proceed(param.args));
                } catch (Throwable t) {
                    param.setThrowableInternal(t);
                }
            }
            callback.afterHookedMethod(param);
            if (param.hasThrowable()) throw param.getThrowable();
            return param.getResult();
        });
        return new XC_MethodHook.Unhook(handle);
    }

    public static Set<XC_MethodHook.Unhook> hookAllMethods(Class<?> clazz, String name,
                                                          XC_MethodHook callback) {
        Set<XC_MethodHook.Unhook> out = new HashSet<>();
        for (Method method : clazz.getDeclaredMethods()) {
            if (method.getName().equals(name)) out.add(hookMethod(method, callback));
        }
        return out;
    }

    public static Set<XC_MethodHook.Unhook> hookAllConstructors(Class<?> clazz,
                                                               XC_MethodHook callback) {
        Set<XC_MethodHook.Unhook> out = new HashSet<>();
        for (Constructor<?> ctor : clazz.getDeclaredConstructors()) {
            out.add(hookMethod(ctor, callback));
        }
        return out;
    }

    public static Object invokeOriginalMethod(Member member, Object thisObject, Object[] args)
            throws IllegalAccessException, IllegalArgumentException, InvocationTargetException,
            InstantiationException {
        Set<Member> bypass = BYPASS.get();
        bypass.add(member);
        try {
            if (member instanceof Method) {
                Method method = (Method) member;
                method.setAccessible(true);
                return method.invoke(thisObject, args);
            }
            Constructor<?> ctor = (Constructor<?>) member;
            ctor.setAccessible(true);
            return ctor.newInstance(args);
        } finally {
            bypass.remove(member);
        }
    }
}
