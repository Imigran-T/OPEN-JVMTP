package me.jumanji144.jvmtp.config;

import java.util.List;

public final class ObfuscationFilter {
    private static final ObfuscationFilter PASS_ALL = new ObfuscationFilter(List.of(), List.of());
    private final List<String> include;
    private final List<String> exclude;
    private final ObfuscationFilter leftFilter;
    private final ObfuscationFilter rightFilter;

    private ObfuscationFilter(List<String> items, List<String> items2) {
        this.include = items == null ? List.of() : List.copyOf(items);
        this.exclude = items2 == null ? List.of() : List.copyOf(items2);
        this.leftFilter = null;
        this.rightFilter = null;
    }

    private ObfuscationFilter(ObfuscationFilter obfuscationFilter, ObfuscationFilter obfuscationFilter2) {
        this.include = List.of();
        this.exclude = List.of();
        this.leftFilter = obfuscationFilter;
        this.rightFilter = obfuscationFilter2;
    }

    public static ObfuscationFilter of(List<String> items, List<String> items2) {
        boolean noInclude = items == null || items.isEmpty();
        boolean noExclude = items2 == null || items2.isEmpty();
        if (noInclude && noExclude) {
            return PASS_ALL;
        }
        return new ObfuscationFilter(items, items2);
    }

    public ObfuscationFilter and(ObfuscationFilter other) {
        if (other == null || other == PASS_ALL || other == this) {
            return this;
        }
        if (this == PASS_ALL) {
            return other;
        }
        return new ObfuscationFilter(this, other);
    }

    public boolean isPassAll() {
        if (this == PASS_ALL) {
            return true;
        }
        return leftFilter == null && include.isEmpty() && exclude.isEmpty();
    }

    public boolean acceptsMethod(String className, String methodName) {
        if (isPassAll()) {
            return true;
        }
        if (leftFilter != null && !leftFilter.acceptsMethod(className, methodName)) {
            return false;
        }
        if (rightFilter != null && !rightFilter.acceptsMethod(className, methodName)) {
            return false;
        }
        if (include.isEmpty() && exclude.isEmpty()) {
            return true;
        }
        boolean included = include.isEmpty();
        for (String pattern : include) {
            if (lambda$acceptsMethod$0(className, methodName, pattern)) {
                included = true;
                break;
            }
        }
        if (!included) {
            return false;
        }
        for (String pattern : exclude) {
            if (lambda$acceptsMethod$1(className, methodName, pattern)) {
                return false;
            }
        }
        return true;
    }

    public boolean acceptsFunction(String functionName) {
        if (isPassAll()) {
            return true;
        }
        if (leftFilter != null && !leftFilter.acceptsFunction(functionName)) {
            return false;
        }
        if (rightFilter != null && !rightFilter.acceptsFunction(functionName)) {
            return false;
        }
        boolean included = include.isEmpty();
        for (String pattern : include) {
            if (lambda$acceptsFunction$2(functionName, pattern)) {
                included = true;
                break;
            }
        }
        if (!included) {
            return false;
        }
        for (String pattern : exclude) {
            if (lambda$acceptsFunction$3(functionName, pattern)) {
                return false;
            }
        }
        return true;
    }

    private static boolean matchesMethod(String ownerName, String methodName, String methodDescriptor) {
        if (ownerName == null || methodName == null || methodDescriptor == null) {
            return false;
        }
        String qualified = ownerName.replace('/', '.') + "." + methodName;
        String pattern = methodDescriptor;
        if (matchesName(qualified, pattern)) {
            return true;
        }
        return matchesName(methodName, pattern);
    }

    static boolean matchesName(String name, String pattern) {
        if (name == null || pattern == null) {
            return false;
        }
        if (pattern.isEmpty() || pattern.equals("*")) {
            return true;
        }
        String[] alternatives = pattern.split("\\|");
        for (String alternative : alternatives) {
            if (globMatch(name, alternative)) {
                return true;
            }
        }
        return false;
    }

    private static boolean globMatch(String name, String pattern) {
        int n = name.length();
        int p = pattern.length();
        int star = -1;
        int mark = 0;
        int i = 0;
        int j = 0;
        while (i < n) {
            if (j < p && (pattern.charAt(j) == '?' || pattern.charAt(j) == name.charAt(i))) {
                i++;
                j++;
            } else if (j < p && pattern.charAt(j) == '*') {
                star = j++;
                mark = i;
            } else if (star >= 0) {
                j = star + 1;
                i = ++mark;
            } else {
                return false;
            }
        }
        while (j < p && pattern.charAt(j) == '*') {
            j++;
        }
        return j == p;
    }

    private static boolean lambda$acceptsFunction$3(String name, String pattern) {
        return matchesName(name, pattern);
    }

    private static boolean lambda$acceptsFunction$2(String name, String pattern) {
        return matchesName(name, pattern);
    }

    private static boolean lambda$acceptsMethod$1(String owner, String name, String descriptor) {
        return matchesMethod(owner, name, descriptor);
    }

    private static boolean lambda$acceptsMethod$0(String owner, String name, String descriptor) {
        return matchesMethod(owner, name, descriptor);
    }

    private static void initNative() {
    }
}
