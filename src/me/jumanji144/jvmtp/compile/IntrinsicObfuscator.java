package me.jumanji144.jvmtp.compile;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import me.jumanji144.jvmtp.process.codegen.Obfuscation;

public final class IntrinsicObfuscator {
    private static final Obfuscation.Module[] FUNCTION_MODULES = {
        Obfuscation.Module.CALLS,
        Obfuscation.Module.CALLS_INLINE,
        Obfuscation.Module.CALLS_NATIVE,
        Obfuscation.Module.CALLS_MERGE,
        Obfuscation.Module.PREDICATES,
        Obfuscation.Module.STRINGS,
        Obfuscation.Module.FLATTEN
    };
    private static final String BRACE_MARK = "__jvmtp_flat_";
    private static final Set<String> LITERAL_CALLS = new LinkedHashSet<>();
    private static final Set<String> VARIADIC_JNI = new LinkedHashSet<>();
    private static final Set<String> NON_FUNCTION_KEYWORDS = new LinkedHashSet<>();
    private static final Set<String> QUALIFIERS = new LinkedHashSet<>();
    private static final Set<String> NON_WRAPPABLE_CALLEES = new LinkedHashSet<>();
    private static final Set<String> OVERLOADED_STD_CALLEES = new LinkedHashSet<>();
    private static final Set<String> ATTRIBUTE_INTRODUCERS = new LinkedHashSet<>();
    private static final Set<String> TYPE_NAMES = new LinkedHashSet<>();
    private static final Set<String> RETURN_LIKE_KEYWORDS = new LinkedHashSet<>();

    static {
        initNative();
    }

    private IntrinsicObfuscator() {
    }

    private static void initNative() {
        LITERAL_CALLS.addAll(Arrays.asList(
            "printf", "fprintf", "sprintf", "snprintf", "puts", "putchar",
            "memcpy", "memmove", "memset", "strlen", "strcmp", "strcpy",
            "malloc", "calloc", "realloc", "free", "abort", "exit"));
        VARIADIC_JNI.addAll(Arrays.asList(
            "printf", "fprintf", "sprintf", "snprintf", "vprintf",
            "vfprintf", "vsnprintf", "__android_log_print"));
        NON_FUNCTION_KEYWORDS.addAll(Arrays.asList(
            "if", "for", "while", "switch", "return", "sizeof", "typedef",
            "struct", "union", "enum", "class", "template", "namespace"));
        QUALIFIERS.addAll(Arrays.asList(
            "const", "volatile", "static", "inline", "extern", "register",
            "constexpr", "mutable", "friend", "virtual", "explicit"));
        NON_WRAPPABLE_CALLEES.addAll(Arrays.asList(
            "malloc", "free", "memcpy", "memmove", "memset", "exit", "abort",
            "longjmp", "setjmp", "alloca", "va_start", "va_end", "va_arg"));
        OVERLOADED_STD_CALLEES.addAll(Arrays.asList(
            "abs", "max", "min", "pow", "sqrt", "atan2", "fmod"));
        ATTRIBUTE_INTRODUCERS.addAll(Arrays.asList(
            "__attribute__", "__declspec", "alignas", "nodiscard", "deprecated"));
        TYPE_NAMES.addAll(Arrays.asList(
            "void", "bool", "_Bool", "char", "short", "int", "long", "float",
            "double", "signed", "unsigned", "size_t", "ssize_t", "int8_t",
            "uint8_t", "int16_t", "uint16_t", "int32_t", "uint32_t",
            "int64_t", "uint64_t", "jint", "jlong", "jboolean", "jbyte",
            "jchar", "jshort", "jfloat", "jdouble", "jobject", "jstring",
            "jclass", "jarray", "JNIEnv", "JavaVM"));

        RETURN_LIKE_KEYWORDS.addAll(Arrays.asList("return", "co_return", "throw"));
    }

    private static boolean anyFunctionFilter() {
        return FUNCTION_MODULES.length > 0;
    }

    private static Set<String> buildVariadicJni() {
        return new LinkedHashSet<>(VARIADIC_JNI);
    }

    public static boolean shouldObfuscate() {
        return FUNCTION_MODULES.length > 0;
    }

    public static String apply(String input) {
        return apply(input, true);
    }

    public static String apply(String input, boolean flag) {
        return applyPasses(input, flag, true, true, true, true, true, true);
    }

    private static String applyPasses(String source, boolean flag, boolean flag2, boolean flag3, boolean flag4, boolean flag5, boolean flag6, boolean flag7) {
        String result = source;
        if (flag) {
            result = stripComments(result);
        }
        if (flag2) {
            result = encryptStrings(result);
        }
        if (flag3) {
            result = flattenFunctions(result);
        }
        if (flag4) {
            result = obfuscateCalls(result);
        }
        if (flag5) {
            result = obfuscatePredicates(result);
        }
        if (flag6) {
            result = ensureObfHeader(result);
        }
        if (flag7) {
            StringBuilder out = new StringBuilder();
            applyFiltered(result, true, true, true, true, true, out);
            result = out.toString();
        }
        return result;
    }

    private static void applyFiltered(String source, boolean flag, boolean flag2, boolean flag3, boolean flag4, boolean flag5, StringBuilder output) {
        StringBuilder scratch = new StringBuilder();
        int i = 0;
        int end = source.length();
        while (i < end) {
            char c = source.charAt(i);
            if (c == 'R' && i + 1 < end && source.charAt(i + 1) == '"') {
                int next = endOfRawString(source, i);
                scratch.append(source, i, next);
                i = next;
            } else if (c == '"') {
                int next = endOfStringLiteral(source, i);
                scratch.append(source, i, next);
                i = next;
            } else if (c == '\'') {
                int next = endOfCharLiteral(source, i);
                scratch.append(source, i, next);
                i = next;
            } else if (c == '/' && i + 1 < end && source.charAt(i + 1) == '/') {
                int next = copyLineComment(source, i, scratch);
                i = next;
            } else if (c == '/' && i + 1 < end && source.charAt(i + 1) == '*') {
                int next = copyBlockComment(source, i, scratch);
                i = next;
            } else if (c == '#') {
                int next = copyPreprocessorLine(source, i, scratch);
                i = next;
            } else if (c == '{') {
                i = segScope(source, i, flag, flag2, flag3, flag4, flag5, output, scratch);
            } else {
                scratch.append(c);
                i++;
            }
        }
        flushPlain(output, flag, flag2, flag3, flag4, scratch);
    }

    private static void flushPlain(StringBuilder output, boolean flag, boolean flag2, boolean flag3, boolean flag4, StringBuilder scratch) {
        if (scratch.length() > 0) {
            output.append(scratch);
            scratch.setLength(0);
        }
    }

    private static int segScope(String source, int index, boolean flag, boolean flag2, boolean flag3, boolean flag4, boolean flag5, StringBuilder output, StringBuilder scratch) {
        int end = source.length();
        int i = index;
        int depth = 0;
        while (i < end) {
            char c = source.charAt(i);
            if (c == '"') {
                int next = endOfStringLiteral(source, i);
                scratch.append(source, i, next);
                i = next;
                continue;
            }
            if (c == '\'') {
                int next = endOfCharLiteral(source, i);
                scratch.append(source, i, next);
                i = next;
                continue;
            }
            if (c == '{') {
                depth++;
                scratch.append(c);
                i++;
                continue;
            }
            if (c == '}') {
                depth--;
                scratch.append(c);
                i++;
                if (depth == 0) {
                    break;
                }
                continue;
            }
            scratch.append(c);
            i++;
        }
        flushPlain(output, flag, flag2, flag3, flag4, scratch);
        return i;
    }

    private static int segBlock(String source, int index, int index2, int index3, boolean flag, boolean flag2, boolean flag3, boolean flag4, boolean flag5, boolean flag6, StringBuilder output, StringBuilder scratch) {
        int end = Math.min(Math.min(index2, index3), source.length());
        int i = index;
        while (i < end) {
            char c = source.charAt(i);
            if (c == '"') {
                int next = Math.min(endOfStringLiteral(source, i), end);
                scratch.append(source, i, next);
                i = next;
            } else if (c == '\'') {
                int next = Math.min(endOfCharLiteral(source, i), end);
                scratch.append(source, i, next);
                i = next;
            } else {
                scratch.append(c);
                i++;
            }
        }
        flushPlain(output, flag, flag2, flag3, flag4, scratch);
        return i;
    }

    private static boolean isFreeFunction(String source) {
        String text = source.trim();
        if (text.isEmpty()) {
            return false;
        }
        String name = functionName(text);
        if (name.isEmpty() || name.indexOf(':') >= 0 || name.indexOf('.') >= 0) {
            return false;
        }
        if (functionReturnType(text).isEmpty()) {
            return false;
        }
        for (String keyword : NON_FUNCTION_KEYWORDS) {
            if (startsWithWord(text, keyword)) {
                return false;
            }
        }
        return true;
    }

    private static String functionName(String source) {
        int open = source.indexOf('(');
        if (open <= 0) {
            return "";
        }
        int start = open;
        while (start > 0 && isIdentChar(source.charAt(start - 1))) {
            start--;
        }
        String name = source.substring(start, open);
        if (name.isEmpty() || !isIdentChar(name.charAt(0)) || Character.isDigit(name.charAt(0))) {
            return "";
        }
        return name;
    }

    private static String ensureObfHeader(String source) {
        String header = "#include \"jvmtp_obf.h\"\n";
        if (source.contains("#include \"jvmtp_obf.h\"")) {
            return source;
        }
        return header + source;
    }

    static String encryptStrings(String source) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        int end = source.length();
        while (i < end) {
            char c = source.charAt(i);
            if (c == 'R' && i + 1 < end && source.charAt(i + 1) == '"') {
                int next = endOfRawString(source, i);
                out.append("__jvmtp_dec(").append(source, i, next).append(')');
                i = next;
            } else if (c == '"') {
                int next = endOfStringLiteral(source, i);
                out.append("__jvmtp_dec(").append(source, i, next).append(')');
                i = next;
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }

    private static boolean nextSignificantIsQuote(String source, int index) {
        int i = skipWs(source, index, source.length());
        if (i >= source.length()) {
            return false;
        }
        char c = source.charAt(i);
        return c == '"' || c == '\'';
    }

    static String flattenFunctions(String source) {
        StringBuilder out = new StringBuilder();
        int marker = 0;
        for (int i = 0; i < source.length(); i++) {
            char c = source.charAt(i);
            if (c == '"') {
                int next = endOfStringToken(source, i);
                out.append(source, i, next);
                i = next - 1;
                continue;
            }
            if (c == '\'') {
                int next = endOfCharLiteral(source, i);
                out.append(source, i, next);
                i = next - 1;
                continue;
            }
            out.append(c);
            if (c == '{') {
                out.append(BRACE_MARK).append(marker++).append(':');
            }
        }
        return out.toString();
    }

    private static int scanScope(String source, int index, StringBuilder output) {
        int end = source.length();
        int i = index;
        int depth = 0;
        while (i < end) {
            char c = source.charAt(i);
            if (c == '"') {
                int next = endOfStringLiteral(source, i);
                output.append(source, i, next);
                i = next;
                continue;
            }
            if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) {
                    i++;
                    break;
                }
            }
            output.append(c);
            i++;
        }
        return i;
    }

    private static int handleBlock(String source, int index, int index2, boolean flag, StringBuilder output) {
        int end = Math.min(index2, source.length());
        int i = index;
        while (i < end) {
            char c = source.charAt(i);
            if (c == '"') {
                int next = Math.min(endOfStringLiteral(source, i), end);
                output.append(source, i, next);
                i = next;
            } else {
                output.append(c);
                i++;
            }
        }
        return i;
    }

    private static String functionReturnType(String source) {
        String name = functionName(source);
        if (name.isEmpty()) {
            return "";
        }
        int open = source.indexOf('(');
        return source.substring(0, open - name.length()).trim();
    }

    private static boolean isSimpleType(String source) {
        String text = source.trim();
        if (text.isEmpty()) {
            return false;
        }
        String[] parts = text.split("\\s+");
        for (String part : parts) {
            if (!TYPE_NAMES.contains(part) && !part.equals("*") && !part.equals("&")) {
                return false;
            }
        }
        return true;
    }

    private static boolean isLinkageSpec(String source) {
        String text = source.trim();
        return text.startsWith("extern \"C\"") || text.startsWith("extern \"C++\"");
    }

    public static String obfuscateCalls(String source) {
        return obfuscateCalls(source, true);
    }

    public static String obfuscateCalls(String source, boolean flag) {
        return obfuscateCalls(source, flag, true, true, true);
    }

    private static String obfuscateCalls(String source, boolean flag, boolean flag2, boolean flag3, boolean flag4) {
        StringBuilder out = new StringBuilder();
        scanCalls(source, 0, source.length(), out, flag, flag2, flag3, flag4);
        return out.toString();
    }

    private static void scanCalls(String source, int index, int index2, StringBuilder output, boolean flag, boolean flag2, boolean flag3, boolean flag4) {
        int end = Math.min(index2, source.length());
        int i = index;
        while (i < end) {
            char c = source.charAt(i);
            if (c == 'R' && i + 1 < end && source.charAt(i + 1) == '"') {
                int next = Math.min(endOfRawString(source, i), end);
                output.append(source, i, next);
                i = next;
                continue;
            }
            if (c == '"') {
                int next = Math.min(endOfStringLiteral(source, i), end);
                output.append(source, i, next);
                i = next;
                continue;
            }
            if (c == '\'') {
                int next = Math.min(endOfCharLiteral(source, i), end);
                output.append(source, i, next);
                i = next;
                continue;
            }
            if (c == '/' && i + 1 < end && source.charAt(i + 1) == '/') {
                i = copyLineComment(source, i, output);
                continue;
            }
            if (c == '/' && i + 1 < end && source.charAt(i + 1) == '*') {
                i = copyBlockComment(source, i, output);
                continue;
            }
            if (isIdentChar(c) && !Character.isDigit(c)) {
                int next = tryEmitJni(source, i, end, output, flag, flag2, flag3, flag4);
                if (next == i) {
                    next = tryEmitNative(source, i, end, null, -1, output, flag, flag2, flag3, flag4);
                }
                if (next == i) {
                    next = consumeIdent(source, i, end, output, flag, flag2, flag3, flag4);
                }
                i = next;
                continue;
            }
            output.append(c);
            i++;
        }
    }

    private static int consumeIdent(String source, int index, int index2, StringBuilder output, boolean flag, boolean flag2, boolean flag3, boolean flag4) {
        int end = Math.min(index2, source.length());
        int i = index;
        while (i < end && isIdentChar(source.charAt(i))) {
            i++;
        }
        output.append(source, index, i);
        return i;
    }

    private static String jniCallMacro(boolean flag, boolean flag2) {
        if (flag && flag2) {
            return "JNI_CALL_ENV";
        }
        if (flag) {
            return "JNI_CALL";
        }
        if (flag2) {
            return "JNI_CALL_STATIC";
        }
        return "JNI_CALL_VOID";
    }

    private static int tryEmitJni(String source, int index, int index2, StringBuilder output, boolean flag, boolean flag2, boolean flag3, boolean flag4) {
        int end = Math.min(index2, source.length());
        int nameEnd = index;
        while (nameEnd < end && isIdentChar(source.charAt(nameEnd))) {
            nameEnd++;
        }
        String name = source.substring(index, nameEnd);
        if (name.isEmpty() || !isWrappableCallee(source, name) || LITERAL_CALLS.contains(name)) {
            return index;
        }
        int p = nameEnd;
        while (p < end && (source.charAt(p) == ' ' || source.charAt(p) == '\t')) {
            p++;
        }
        if (p >= end || source.charAt(p) != '(') {
            return index;
        }
        int close = matchParen(source, p, end);
        if (close >= end) {
            return index;
        }
        output.append(jniCallMacro(flag, flag2)).append('(').append(name).append(", ");
        output.append(source, p + 1, close - 1);
        output.append(')');
        return close;
    }

    private static int tryEmitNative(String source, int index, int index2, String source2, int index3, StringBuilder output, boolean flag, boolean flag2, boolean flag3, boolean flag4) {
        int end = Math.min(index2, source.length());
        int nameEnd = index;
        while (nameEnd < end && isIdentChar(source.charAt(nameEnd))) {
            nameEnd++;
        }
        String name = source.substring(index, nameEnd);
        if (name.isEmpty() || !isWrappableCallee(source, name)) {
            return index;
        }
        int p = nameEnd;
        while (p < end && (source.charAt(p) == ' ' || source.charAt(p) == '\t')) {
            p++;
        }
        if (p >= end || source.charAt(p) != '(') {
            return index;
        }
        int close = matchParen(source, p, end);
        if (close >= end) {
            return index;
        }
        if (source2 != null && index3 >= 0 && index3 < source2.length()) {
            output.append(source2, 0, index3);
        }
        output.append("__jvmtp_native_").append(name).append('(');
        output.append(source, p + 1, close - 1);
        output.append(')');
        return close;
    }

    private static int readQualifiedName(String source, int index, int index2) {
        int end = Math.min(index2, source.length());
        int i = index;
        while (i < end && isIdentChar(source.charAt(i))) {
            i++;
        }
        while (i + 1 < end && source.charAt(i) == ':' && source.charAt(i + 1) == ':') {
            i += 2;
            while (i < end && isIdentChar(source.charAt(i))) {
                i++;
            }
        }
        return i;
    }

    private static String bareSegment(String source) {
        int pos = source.lastIndexOf("::");
        if (pos < 0) {
            return source;
        }
        return source.substring(pos + 2);
    }

    private static boolean precededByOperandContext(StringBuilder output) {
        for (int i = output.length() - 1; i >= 0; i--) {
            char c = output.charAt(i);
            if (Character.isWhitespace(c)) {
                continue;
            }
            return isIdentChar(c) || c == ')' || c == ']' || c == '"' || c == '\'';
        }
        return false;
    }

    private static boolean isWrappableCallee(String source, String source2) {
        if (source2 == null || source2.isEmpty()) {
            return false;
        }
        if (NON_WRAPPABLE_CALLEES.contains(source2) || OVERLOADED_STD_CALLEES.contains(source2)) {
            return false;
        }
        if (isAllCaps(source2)) {
            return false;
        }
        if (source2.indexOf(':') >= 0 || source2.indexOf('.') >= 0) {
            return false;
        }
        return true;
    }

    private static boolean isAllCaps(String source) {
        boolean letter = false;
        for (int i = 0; i < source.length(); i++) {
            char c = source.charAt(i);
            if (Character.isLetter(c)) {
                letter = true;
                if (!Character.isUpperCase(c)) {
                    return false;
                }
            }
        }
        return letter;
    }

    private static int matchAngle(String source, int index, int index2) {
        int end = Math.min(index2, source.length());
        if (index >= end || source.charAt(index) != '<') {
            return end;
        }
        int depth = 0;
        for (int i = index; i < end; i++) {
            char c = source.charAt(i);
            if (c == '<') {
                depth++;
            } else if (c == '>') {
                depth--;
                if (depth == 0) {
                    return i + 1;
                }
            }
        }
        return end;
    }

    private static int endOfDoubleBracket(String source, int index, int index2) {
        int end = Math.min(index2, source.length());
        for (int i = index; i + 1 < end; i++) {
            if (source.charAt(i) == ']' && source.charAt(i + 1) == ']') {
                return i + 2;
            }
        }
        return end;
    }

    static String obfuscatePredicates(String source) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < source.length()) {
            if (source.startsWith("if", i) && (i + 2 >= source.length() || !isIdentChar(source.charAt(i + 2)))) {
                int p = i + 2;
                while (p < source.length() && (source.charAt(p) == ' ' || source.charAt(p) == '\t')) {
                    p++;
                }
                if (p < source.length() && source.charAt(p) == '(') {
                    int close = matchParen(source, p, source.length());
                    out.append("if ((");
                    out.append(source, p + 1, close - 1);
                    out.append(") && __jvmtp_pred())");
                    i = close;
                    continue;
                }
            }
            out.append(source.charAt(i++));
        }
        return out.toString();
    }

    private static int tryWrapBranch(String source, int index, int index2, StringBuilder output, boolean flag) {
        int end = Math.min(index2, source.length());
        int i = index;
        while (i < end && (source.charAt(i) == ' ' || source.charAt(i) == '\t')) {
            i++;
        }
        String keyword = null;
        if (source.startsWith("if", i)) {
            keyword = "if";
        } else if (source.startsWith("while", i)) {
            keyword = "while";
        }
        if (keyword == null) {
            return index;
        }
        int p = i + keyword.length();
        while (p < end && source.charAt(p) == ' ') {
            p++;
        }
        if (p >= end || source.charAt(p) != '(') {
            return index;
        }
        int close = matchParen(source, p, end);
        if (close >= end) {
            return index;
        }
        output.append(keyword).append(" ((");
        output.append(source, p + 1, close - 1);
        output.append(") && __jvmtp_pred())");
        return close;
    }

    private static int skipWs(String source, int index, int index2) {
        int end = Math.min(index2, source.length());
        int i = index;
        while (i < end && Character.isWhitespace(source.charAt(i))) {
            i++;
        }
        return i;
    }

    private static int matchParen(String source, int index, int index2) {
        int end = Math.min(index2, source.length());
        if (index >= end || source.charAt(index) != '(') {
            return end;
        }
        int depth = 0;
        for (int i = index; i < end; i++) {
            char c = source.charAt(i);
            if (c == '"') {
                i = Math.min(endOfStringLiteral(source, i), end) - 1;
            } else if (c == '\'') {
                i = Math.min(endOfCharLiteral(source, i), end) - 1;
            } else if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth--;
                if (depth == 0) {
                    return i + 1;
                }
            }
        }
        return end;
    }

    private static boolean startsWithWord(String source, String source2) {
        if (source2 == null || !source.startsWith(source2)) {
            return false;
        }
        if (source.length() == source2.length()) {
            return true;
        }
        return !isIdentChar(source.charAt(source2.length()));
    }

    private static boolean containsWord(String source, String source2) {
        if (source2 == null || source2.isEmpty()) {
            return false;
        }
        int from = 0;
        while (true) {
            int pos = source.indexOf(source2, from);
            if (pos < 0) {
                return false;
            }
            int after = pos + source2.length();
            boolean left = pos == 0 || !isIdentChar(source.charAt(pos - 1));
            boolean right = after == source.length() || !isIdentChar(source.charAt(after));
            if (left && right) {
                return true;
            }
            from = pos + 1;
        }
    }

    private static boolean isIdentChar(char character) {
        return Character.isLetterOrDigit(character) || character == '_' || character == '$';
    }

    private static String stripComments(String source) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        int end = source.length();
        while (i < end) {
            char c = source.charAt(i);
            if (c == 'R' && i + 1 < end && source.charAt(i + 1) == '"') {
                int next = endOfRawString(source, i);
                out.append(source, i, next);
                i = next;
            } else if (c == '"') {
                int next = endOfStringLiteral(source, i);
                out.append(source, i, next);
                i = next;
            } else if (c == '\'') {
                int next = endOfCharLiteral(source, i);
                out.append(source, i, next);
                i = next;
            } else if (c == '/' && i + 1 < end && source.charAt(i + 1) == '/') {
                i = skipLineComment(source, i);
            } else if (c == '/' && i + 1 < end && source.charAt(i + 1) == '*') {
                i = skipBlockComment(source, i);
                out.append('\n');
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }

    private static int matchBrace(String source, int index) {
        int end = source.length();
        if (index >= end || source.charAt(index) != '{') {
            return end;
        }
        int depth = 0;
        for (int i = index; i < end; i++) {
            char c = source.charAt(i);
            if (c == '"') {
                i = Math.min(endOfStringLiteral(source, i), end) - 1;
            } else if (c == '\'') {
                i = Math.min(endOfCharLiteral(source, i), end) - 1;
            } else if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return i + 1;
                }
            }
        }
        return end;
    }

    private static int endOfStringToken(String source, int index) {
        if (index < 0 || index >= source.length()) {
            return Math.max(index, 0);
        }
        char c = source.charAt(index);
        if (c == '"') {
            return endOfStringLiteral(source, index);
        }
        if (c == '\'') {
            return endOfCharLiteral(source, index);
        }
        if (c == 'R' && index + 1 < source.length() && source.charAt(index + 1) == '"') {
            return endOfRawString(source, index);
        }
        return index + 1;
    }

    private static int endOfStringLiteral(String source, int index) {
        int end = source.length();
        if (index < 0 || index >= end || source.charAt(index) != '"') {
            return Math.min(index + 1, end);
        }
        int i = index + 1;
        while (i < end) {
            char c = source.charAt(i);
            if (c == '\\') {
                i += 2;
                continue;
            }
            if (c == '"') {
                return i + 1;
            }
            if (c == '\n') {
                return i;
            }
            i++;
        }
        return end;
    }

    private static int endOfRawString(String source, int index) {
        int end = source.length();
        if (index < 0 || index >= end || source.charAt(index) != 'R') {
            return Math.min(index + 1, end);
        }
        int open = source.indexOf('(', index + 2);
        if (open < 0 || open >= end) {
            return end;
        }
        String delim = source.substring(index + 2, open);
        String closing = ")" + delim + "\"";
        int close = source.indexOf(closing, open + 1);
        if (close < 0) {
            return end;
        }
        return close + closing.length();
    }

    private static int endOfCharLiteral(String source, int index) {
        int end = source.length();
        if (index < 0 || index >= end || source.charAt(index) != '\'') {
            return Math.min(index + 1, end);
        }
        int i = index + 1;
        while (i < end) {
            char c = source.charAt(i);
            if (c == '\\') {
                i += 2;
                continue;
            }
            if (c == '\'') {
                return i + 1;
            }
            if (c == '\n') {
                return i;
            }
            i++;
        }
        return end;
    }

    private static int skipLineComment(String source, int index) {
        int end = source.length();
        int i = index;
        while (i < end && source.charAt(i) != '\n') {
            i++;
        }
        return i;
    }

    private static int skipBlockComment(String source, int index) {
        int end = source.length();
        int close = source.indexOf("*/", index + 2);
        if (close < 0) {
            return end;
        }
        return close + 2;
    }

    private static int copyLineComment(String source, int index, StringBuilder output) {
        int next = skipLineComment(source, index);
        output.append(source, index, next);
        return next;
    }

    private static int copyBlockComment(String source, int index, StringBuilder output) {
        int next = skipBlockComment(source, index);
        output.append(source, index, next);
        return next;
    }

    private static int copyCharLiteral(String source, int index, StringBuilder output) {
        int next = endOfCharLiteral(source, index);
        output.append(source, index, next);
        return next;
    }

    private static int copyPreprocessorLine(String source, int index, StringBuilder output) {
        int end = source.length();
        int i = index;
        while (i < end) {
            int newline = source.indexOf('\n', i);
            if (newline < 0) {
                output.append(source, i, end);
                return end;
            }
            int probe = newline - 1;
            while (probe >= i && (source.charAt(probe) == ' ' || source.charAt(probe) == '\t' || source.charAt(probe) == '\r')) {
                probe--;
            }
            output.append(source, i, newline + 1);
            if (probe >= i && source.charAt(probe) == '\\') {
                i = newline + 1;
                continue;
            }
            return newline + 1;
        }
        return end;
    }
}
