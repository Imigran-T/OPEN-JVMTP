package me.jumanji144.jvmtp.util;

import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.MethodNode;

public class TypeUtil {
    public static final String[] types = {
            "void", "jboolean", "jchar", "jbyte", "jshort", "jint", "jfloat", "jlong", "jdouble"
    };
    public static final String[] arrayTypes = {
            "", "jbooleanArray", "jcharArray", "jbyteArray", "jshortArray",
            "jintArray", "jfloatArray", "jlongArray", "jdoubleArray"
    };
    private static final Map<String, Boolean> FINAL_TYPE_CACHE = new HashMap<>();
    private static final Set<String> FINAL_TYPES = new HashSet<>(Arrays.asList(
            "java/lang/String",
            "java/lang/Boolean",
            "java/lang/Byte",
            "java/lang/Character",
            "java/lang/Short",
            "java/lang/Integer",
            "java/lang/Long",
            "java/lang/Float",
            "java/lang/Double",
            "java/lang/Void",
            "java/lang/Math",
            "java/lang/StrictMath",
            "java/lang/System",
            "java/lang/StringBuilder",
            "java/lang/StringBuffer",
            "java/lang/Class",
            "java/lang/ClassLoader",
            "java/lang/Throwable",
            "java/lang/StackTraceElement",
            "java/lang/Runtime",
            "java/lang/Process",
            "java/lang/ProcessBuilder",
            "java/lang/Enum",
            "java/lang/Record",
            "java/lang/Number",
            "java/lang/Character$UnicodeBlock",
            "java/util/Objects",
            "java/nio/charset/Charset",
            "java/math/BigDecimal",
            "java/math/BigInteger",
            "java/time/LocalDate",
            "java/time/LocalDateTime",
            "java/time/LocalTime",
            "java/time/Instant",
            "java/time/Duration",
            "java/time/Period",
            "java/time/ZoneOffset",
            "java/util/UUID",
            "java/util/Optional",
            "java/util/concurrent/TimeUnit"
    ));

    public static String fromAsm(Type asmType) {
        if (asmType == null) {
            return "jobject";
        }
        int sort = asmType.getSort();
        if (sort >= 0 && sort < types.length) {
            return types[sort];
        }
        if (sort == Type.ARRAY) {
            int elementSort = asmType.getElementType().getSort();
            if (elementSort >= 0 && elementSort < arrayTypes.length && !arrayTypes[elementSort].isEmpty()) {
                return arrayTypes[elementSort];
            }
            return "jobjectArray";
        }
        return "jobject";
    }

    public static char getTypeChar(Type asmType) {
        if (asmType == null) {
            return 'V';
        }
        switch (asmType.getSort()) {
            case Type.BOOLEAN:
            case Type.CHAR:
            case Type.BYTE:
            case Type.SHORT:
            case Type.INT:
                return 'I';
            case Type.FLOAT:
                return 'F';
            case Type.LONG:
                return 'J';
            case Type.DOUBLE:
                return 'D';
            case Type.ARRAY:
            case Type.OBJECT:
                return 'L';
            default:
                return 'V';
        }
    }

    public static boolean isParameter(MethodNode methodNode, int index) {
        if (methodNode == null) {
            return false;
        }
        int slot = (methodNode.access & Opcodes.ACC_STATIC) != 0 ? 0 : 1;
        for (Type argument : Type.getArgumentTypes(methodNode.desc)) {
            if (slot == index) {
                return true;
            }
            slot += argument.getSize();
        }
        return false;
    }

    public static String getFormattedZero(Type asmType) {
        if (asmType == null) {
            return "null";
        }
        switch (asmType.getSort()) {
            case Type.VOID:
            case Type.BOOLEAN:
            case Type.CHAR:
            case Type.BYTE:
            case Type.SHORT:
            case Type.INT:
                return "0";
            case Type.FLOAT:
                return "0.0f";
            case Type.LONG:
                return "0L";
            case Type.DOUBLE:
                return "0.0";
            case Type.ARRAY:
            case Type.OBJECT:
            default:
                return "null";
        }
    }

    public static String mangleDescriptor(String descriptor) {
        if (descriptor == null) {
            return "";
        }
        StringBuilder result = new StringBuilder(descriptor.length() + 1);
        for (int i = 0; i < descriptor.length(); i++) {
            char c = descriptor.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '_') {
                result.append(c);
            } else {
                result.append('_');
            }
        }
        if (result.length() == 0 || (result.charAt(0) >= '0' && result.charAt(0) <= '9')) {
            result.insert(0, '_');
        }
        return result.toString();
    }

    public static String escapeCString(String rawString) {
        if (rawString == null) {
            return "";
        }
        StringBuilder result = new StringBuilder(rawString.length() + 8);
        for (int i = 0; i < rawString.length(); i++) {
            char c = rawString.charAt(i);
            switch (c) {
                case '\\':
                    result.append("\\\\");
                    break;
                case '"':
                    result.append("\\\"");
                    break;
                case '\n':
                    result.append("\\n");
                    break;
                case '\r':
                    result.append("\\r");
                    break;
                case '\t':
                    result.append("\\t");
                    break;
                case '\b':
                    result.append("\\b");
                    break;
                case '\f':
                    result.append("\\f");
                    break;
                case '\0':
                    result.append("\\0");
                    break;
                default:
                    if (c < 0x20 || c > 0x7e) {
                        result.append(String.format("\\x%02x", c & 0xff));
                    } else {
                        result.append(c);
                    }
                    break;
            }
        }
        return result.toString();
    }

    public static byte[] encodeMutf8(String input) {
        if (input == null) {
            return new byte[0];
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream(input.length() + 16);
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c >= 0x0001 && c <= 0x007f) {
                out.write(c);
            } else if (c <= 0x07ff) {
                out.write(0xc0 | (c >> 6));
                out.write(0x80 | (c & 0x3f));
            } else {
                out.write(0xe0 | (c >> 12));
                out.write(0x80 | ((c >> 6) & 0x3f));
                out.write(0x80 | (c & 0x3f));
            }
        }
        return out.toByteArray();
    }

    public static boolean isFinalReferenceType(String descriptor) {
        if (descriptor == null) {
            return false;
        }
        Boolean cached = FINAL_TYPE_CACHE.get(descriptor);
        if (cached != null) {
            return cached;
        }
        boolean result = false;
        if (descriptor.length() > 2 && descriptor.charAt(0) == 'L' && descriptor.charAt(descriptor.length() - 1) == ';') {
            String internalName = descriptor.substring(1, descriptor.length() - 1);
            result = FINAL_TYPES.contains(internalName);
        }
        FINAL_TYPE_CACHE.put(descriptor, result);
        return result;
    }

    private static void initNative() {
        FINAL_TYPE_CACHE.clear();
    }
}
