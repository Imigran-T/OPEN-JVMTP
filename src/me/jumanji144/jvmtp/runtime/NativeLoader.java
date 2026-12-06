package me.jumanji144.jvmtp.runtime;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class NativeLoader {
    private static final Map<Class<?>, Integer> REGISTRY = new ConcurrentHashMap<Class<?>, Integer>();
    private static String BUILD_ID;
    private static String RES_BLOB;
    private static volatile boolean loaded;

    public static void init(Class<?> type, int index) {
        if (type != null) {
            REGISTRY.put(type, Integer.valueOf(index));
        }
    }

    public static synchronized void load() {
        loaded = true;
    }
}
