package me.jumanji144.jvmtp.config;

public enum OptimizationLevel {
    O0,
    O1,
    O2,
    O3,
    SIZE;

    private final String flag;

    private OptimizationLevel() {
        this.flag = switch (name()) {
            case "O0" -> "-O0";
            case "O1" -> "-O1";
            case "O2" -> "-O2";
            case "O3" -> "-O3";
            case "SIZE" -> "-Os";
            default -> "";
        };
    }

    public String flag() {
        return flag;
    }

    public static OptimizationLevel parse(String input) {
        if (input == null || input.isEmpty()) {
            return null;
        }
        String trimmed = input.trim();
        for (OptimizationLevel level : values()) {
            if (level.name().equalsIgnoreCase(trimmed)) {
                return level;
            }
            if (level.flag.equalsIgnoreCase(trimmed)) {
                return level;
            }
        }
        return null;
    }

    private static void initNative() {
    }
}
