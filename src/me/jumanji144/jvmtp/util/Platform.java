package me.jumanji144.jvmtp.util;

import java.util.Locale;

public enum Platform {
    WINDOWS_X64("windows-x64"),
    LINUX_X64("linux-x64"),
    LINUX_AARCH64("linux-aarch64"),
    MACOS_AARCH64("macos-aarch64"),
    MACOS_X64("macos-x64"),
    WINDOWS_AARCH64("windows-aarch64"),
    ANDROID_AARCH64("android-aarch64"),
    ANDROID_ARM("android-arm"),
    ANDROID_X86("android-x86"),
    ANDROID_X64("android-x64");

    private final String name;

    Platform(String value) {
        this.name = value;
    }

    public String getName() {
        return this.name;
    }

    @Override
    public String toString() {
        return this.name;
    }

    public String libraryExtension() {
        switch (this) {
            case WINDOWS_X64:
            case WINDOWS_AARCH64:
                return ".dll";
            case MACOS_X64:
            case MACOS_AARCH64:
                return ".dylib";
            default:
                return ".so";
        }
    }

    public static Platform fromString(String name) {
        for (Platform platform : values()) {
            if (lambda$fromString$0(name, platform)) {
                return platform;
            }
        }
        throw lambda$fromString$1(name);
    }

    public static Platform current() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String arch = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
        String runtime = System.getProperty("java.runtime.name", "").toLowerCase(Locale.ROOT);
        boolean arm64 = arch.contains("aarch64") || arch.contains("arm64");
        if (os.contains("android") || runtime.contains("android")) {
            if (arm64) {
                return ANDROID_AARCH64;
            }
            if (arch.contains("arm")) {
                return ANDROID_ARM;
            }
            if (arch.contains("86") || arch.contains("x86")) {
                return ANDROID_X86;
            }
            return ANDROID_X64;
        }
        if (os.contains("win")) {
            return arm64 ? WINDOWS_AARCH64 : WINDOWS_X64;
        }
        if (os.contains("mac") || os.contains("darwin")) {
            return arm64 ? MACOS_AARCH64 : MACOS_X64;
        }
        return arm64 ? LINUX_AARCH64 : LINUX_X64;
    }

    private static IllegalArgumentException lambda$fromString$1(String name) {
        return new IllegalArgumentException("Unknown platform: " + name);
    }

    private static boolean lambda$fromString$0(String name, Platform platform) {
        return platform.name.equalsIgnoreCase(name);
    }

    private static void initNative() {
    }

    static {
        initNative();
    }
}
