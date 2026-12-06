package me.jumanji144.jvmtp.util;

import org.objectweb.asm.Type;

public class JniUtil {
    private JniUtil() {
    }

    public static String jniTypeName(char character) {
        switch (character) {
            case 'V':
            case 'v':
                return "void";
            case 'Z':
            case 'z':
                return "boolean";
            case 'C':
            case 'c':
                return "char";
            case 'B':
            case 'b':
                return "byte";
            case 'S':
            case 's':
                return "short";
            case 'I':
            case 'i':
                return "int";
            case 'F':
            case 'f':
                return "float";
            case 'J':
            case 'j':
            case 'L':
            case 'l':
                return "long";
            case 'D':
            case 'd':
                return "double";
            default:
                return "jobject";
        }
    }

    public static String jniValueTypeName(char character) {
        switch (character) {
            case 'Z':
            case 'z':
                return "jboolean";
            case 'B':
            case 'b':
                return "jbyte";
            case 'C':
            case 'c':
                return "jchar";
            case 'S':
            case 's':
                return "jshort";
            case 'I':
            case 'i':
                return "jint";
            case 'J':
            case 'j':
                return "jlong";
            case 'F':
            case 'f':
                return "jfloat";
            case 'D':
            case 'd':
                return "jdouble";
            case 'V':
            case 'v':
                return "void";
            default:
                return "jobject";
        }
    }

    public static String jniTypeName(Type asmType) {
        if (asmType == null) {
            return "jobject";
        }
        switch (asmType.getSort()) {
            case Type.VOID:
                return "void";
            case Type.BOOLEAN:
                return "boolean";
            case Type.CHAR:
                return "char";
            case Type.BYTE:
                return "byte";
            case Type.SHORT:
                return "short";
            case Type.INT:
                return "int";
            case Type.FLOAT:
                return "float";
            case Type.LONG:
                return "long";
            case Type.DOUBLE:
                return "double";
            case Type.ARRAY:
                return jniTypeName(asmType.getElementType());
            default:
                return "jobject";
        }
    }

    public static char suffixForDescriptor(String descriptor) {
        if (descriptor == null || descriptor.isEmpty()) {
            return '\0';
        }
        char first = descriptor.charAt(0);
        switch (first) {
            case 'B':
                return 'b';
            case 'C':
                return 'c';
            case 'D':
                return 'd';
            case 'F':
                return 'f';
            case 'I':
                return 'i';
            case 'J':
                return 'j';
            case 'L':
            case '[':
                return 'l';
            case 'S':
                return 's';
            case 'Z':
                return 'z';
            default:
                return '\0';
        }
    }

    public static char suffixForArrayType(int index) {
        switch (index) {
            case 4:
                return 'z';
            case 5:
                return 'c';
            case 6:
                return 'f';
            case 7:
                return 'd';
            case 8:
                return 'b';
            case 9:
                return 's';
            case 10:
                return 'i';
            case 11:
                return 'j';
            default:
                return '\0';
        }
    }
}
