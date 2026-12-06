package me.jumanji144.jvmtp.process.codegen.insn;

import me.jumanji144.jvmtp.process.codegen.ProcessContext;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;

public class ConstantProcessor
implements Opcodes {
    private static final int OBFUSCATION_KEY = 0x5F3A1C7D;
    private static final long OBFUSCATION_KEY_WIDE = 0x9E3779B97F4A7C15L;

    private ConstantProcessor() {
    }

    public static void process(ProcessContext ctx, AbstractInsnNode instruction) {
        int opcode = instruction.getOpcode();
        switch (opcode) {
            case ACONST_NULL:
                ctx.raw("NULL");
                break;
            case ICONST_M1:
            case ICONST_0:
            case ICONST_1:
            case ICONST_2:
            case ICONST_3:
            case ICONST_4:
            case ICONST_5:
                emitIntConst(ctx, opcode - ICONST_0);
                break;
            case BIPUSH:
            case SIPUSH:
                emitIntConst(ctx, ((IntInsnNode) instruction).operand);
                break;
            case LCONST_0:
            case LCONST_1:
                emitLongConst(ctx, (long) (opcode - LCONST_0));
                break;
            case FCONST_0:
            case FCONST_1:
            case FCONST_2:
                ctx.raw(formatFloat((float) (opcode - FCONST_0)));
                break;
            case DCONST_0:
            case DCONST_1:
                ctx.raw(formatDouble((double) (opcode - DCONST_0)));
                break;
            case LDC: {
                Object constant = ((LdcInsnNode) instruction).cst;
                if (constant instanceof Integer) {
                    emitIntConst(ctx, (Integer) constant);
                } else if (constant instanceof Long) {
                    emitLongConst(ctx, (Long) constant);
                } else if (constant instanceof Float) {
                    ctx.raw(formatFloat((Float) constant));
                } else if (constant instanceof Double) {
                    ctx.raw(formatDouble((Double) constant));
                } else if (constant instanceof String) {
                    emitObfuscatedString(ctx, (String) constant);
                } else if (constant instanceof Type) {
                    Type type = (Type) constant;
                    ctx.emitCached(instruction, new java.util.function.Consumer<String>() {
                        @Override
                        public void accept(String value) {
                            lambda$process$0(ctx, type, value);
                        }
                    });
                } else if (constant instanceof Handle) {
                    Handle handle = (Handle) constant;
                    ctx.emitCached(instruction, new java.util.function.Consumer<String>() {
                        @Override
                        public void accept(String value) {
                            lambda$process$1(ctx, handle, value);
                        }
                    });
                }
                break;
            }
            default:
                break;
        }
    }

    private static String emitFindMethodType(ProcessContext ctx, Type asmType) {
        switch (asmType.getSort()) {
            case Type.BOOLEAN:
                return "jboolean";
            case Type.BYTE:
                return "jbyte";
            case Type.CHAR:
                return "jchar";
            case Type.SHORT:
                return "jshort";
            case Type.INT:
                return "jint";
            case Type.FLOAT:
                return "jfloat";
            case Type.LONG:
                return "jlong";
            case Type.DOUBLE:
                return "jdouble";
            case Type.VOID:
                return "void";
            case Type.OBJECT:
                if ("java/lang/String".equals(asmType.getInternalName())) {
                    return "jstring";
                }
                return ctx.resolveClass(asmType.getInternalName());
            case Type.ARRAY:
                return ctx.resolveClass(asmType.getInternalName());
            default:
                return "jobject";
        }
    }

    static void emitIntConst(ProcessContext ctx, int index) {
        String slot = ctx.push();
        ctx.fmt("%s = %d;\n", slot, index);
    }

    static void emitObfuscatedIntConst(ProcessContext ctx, int index) {
        String slot = ctx.push();
        ctx.fmt("%s = (%d ^ %d);\n", slot, index ^ OBFUSCATION_KEY, OBFUSCATION_KEY);
    }

    static void emitLongConst(ProcessContext ctx, long index) {
        String slot = ctx.pushWide();
        ctx.fmt("%s = %dLL;\n", slot, index);
    }

    static void emitObfuscatedLongConst(ProcessContext ctx, long index) {
        String slot = ctx.pushWide();
        ctx.fmt("%s = (%dLL ^ %dLL);\n", slot, index ^ OBFUSCATION_KEY_WIDE, OBFUSCATION_KEY_WIDE);
    }

    static void emitObfuscatedString(ProcessContext ctx, String literal) {
        String slot = ctx.push();
        ctx.fmt("%s = %s;\n", slot, ctx.stringPool(cwStrLiteral(literal)));
    }

    private static String cwStrLiteral(String literal) {
        StringBuilder result = new StringBuilder("\"");
        for (int i = 0; i < literal.length(); i++) {
            char ch = literal.charAt(i);
            switch (ch) {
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
                default:
                    if (ch < 0x20 || ch > 0x7e) {
                        result.append(String.format("\\u%04x", (int) ch));
                    } else {
                        result.append(ch);
                    }
                    break;
            }
        }
        return result.append('"').toString();
    }

    static String formatFloat(float number) {
        if (Float.isNaN(number)) {
            return "((jfloat)NAN)";
        }
        if (number == Float.POSITIVE_INFINITY) {
            return "((jfloat)INFINITY)";
        }
        if (number == Float.NEGATIVE_INFINITY) {
            return "((jfloat)-INFINITY)";
        }
        return "((jfloat)" + Float.toString(number) + "f)";
    }

    static String formatDouble(double number) {
        if (Double.isNaN(number)) {
            return "((jdouble)NAN)";
        }
        if (number == Double.POSITIVE_INFINITY) {
            return "((jdouble)INFINITY)";
        }
        if (number == Double.NEGATIVE_INFINITY) {
            return "((jdouble)-INFINITY)";
        }
        return "((jdouble)" + Double.toString(number) + ")";
    }

    private static String resolveTypeClass(ProcessContext ctx, Type asmType) {
        int sort = asmType.getSort();
        if (sort == Type.OBJECT || sort == Type.ARRAY) {
            return ctx.resolveClass(asmType.getInternalName());
        }
        return emitFindMethodType(ctx, asmType);
    }

    private static void lambda$process$1(ProcessContext ctx, Handle handle, String ownerName) {
        String owner = ctx.resolveClass(handle.getOwner());
        String methodId = ctx.resolveMethodId(owner, handle.getName(), handle.getDesc(), null,
                handle.getTag() == H_INVOKESTATIC, null);
        ctx.fmt("%s = %s;\n", ownerName, methodId);
    }

    private static void lambda$process$0(ProcessContext ctx, Type asmType, String typeName) {
        String typeClass = resolveTypeClass(ctx, asmType);
        ctx.fmt("%s = %s;\n", typeName, typeClass);
    }
}
