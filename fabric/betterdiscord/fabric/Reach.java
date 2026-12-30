package betterdiscord.fabric;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/** Fields and methods of the game by name, whoever may see them. */
final class Reach {
    static final Map<String, Object> members = new HashMap<>();
    private static final Object NONE = new Object();

    static Object find(Class<?> owner, boolean method, int arguments, String name) {
        String key = owner.getName() + method + arguments + name;
        Object found = members.get(key);
        if (found == null) {
            found = NONE;
            search:
            for (Class<?> c = owner; c != null; c = c.getSuperclass()) {
                if (method) { for (Method m : c.getDeclaredMethods()) if (m.getParameterCount() == arguments && m.getName().equals(name) && !m.isBridge()) { m.setAccessible(true); found = m; break search; } }
                else for (Field f : c.getDeclaredFields()) if (f.getName().equals(name)) { f.setAccessible(true); found = f; break search; }
            }
            members.put(key, found);
        }
        return found == NONE ? null : found;
    }
    static boolean has(Object on, String method, int arguments) { return find(on.getClass(), true, arguments, method) != null; }
    static Object get(Object from, String name) throws Exception {
        Field f = (Field) find(from.getClass(), false, 0, name);
        if (f == null) throw new NoSuchFieldException(from.getClass().getName() + "." + name);
        return f.get(from);
    }
    static Object call(Object on, String name, Object... arguments) throws Exception {
        Method m = (Method) find(on.getClass(), true, arguments.length, name);
        if (m == null) throw new NoSuchMethodException(on.getClass().getName() + "." + name);
        try { return m.invoke(on, arguments); }
        catch (InvocationTargetException e) { if (e.getCause() instanceof Exception) throw (Exception) e.getCause(); throw e; }
    }
}
