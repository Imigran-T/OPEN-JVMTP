package me.jumanji144.jvmtp.process.codegen;

import java.util.LinkedHashSet;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

public class MethodProcessor {
    static String buildMethodSignature(ClassNode classNode, MethodNode methodNode) {
        if (methodNode == null) {
            return "";
        }
        StringBuilder signature = new StringBuilder();
        if (classNode != null && classNode.name != null) {
            signature.append(classNode.name).append('.');
        }
        signature.append(methodNode.name).append('(');
        for (Type argument : Type.getArgumentTypes(methodNode.desc)) {
            signature.append(argument.getDescriptor());
        }
        signature.append(')').append(Type.getReturnType(methodNode.desc).getDescriptor());
        return signature.toString();
    }

    public static String process(ClassNode classNode, MethodNode methodNode, Cache cache) {
        return process(classNode, methodNode, cache, false, false);
    }

    public static String process(ClassNode classNode, MethodNode methodNode, Cache cache, boolean flag) {
        return process(classNode, methodNode, cache, flag, false);
    }

    private static void emitFlattenOperation(StringBuilder output, ProcessContext ctx, Type asmType) {
        if (asmType == null || output == null) {
            return;
        }
        String variable = ctx.newVariable();
        switch (asmType.getSort()) {
            case Type.VOID:
                break;
            case Type.BOOLEAN:
            case Type.BYTE:
            case Type.CHAR:
            case Type.SHORT:
            case Type.INT:
                output.append("int ").append(variable).append(" = 0;\n");
                break;
            case Type.LONG:
                output.append("int64_t ").append(variable).append(" = 0;\n");
                break;
            case Type.FLOAT:
                output.append("float ").append(variable).append(" = 0.0f;\n");
                break;
            case Type.DOUBLE:
                output.append("double ").append(variable).append(" = 0.0;\n");
                break;
            default:
                output.append("jobject ").append(variable).append(" = NULL;\n");
                break;
        }
    }

    public static String process(ClassNode classNode, MethodNode methodNode, Cache cache, boolean flag, boolean flag2) {
        return generate(classNode, methodNode, cache, flag, flag2);
    }

    private static String generate(ClassNode classNode, MethodNode methodNode, Cache cache, boolean flag, boolean flag2) {
        if (methodNode == null) {
            return "";
        }
        StringBuilder output = new StringBuilder();
        boolean isStatic = (methodNode.access & Opcodes.ACC_STATIC) != 0;
        Set<Integer> parameters = collectParamLocals(Type.getArgumentTypes(methodNode.desc), isStatic);
        String signature = buildMethodSignature(classNode, methodNode);

        output.append("int64_t ").append(symbol(signature)).append("(int64_t jniEnvContext) {\n");
        appendPreDeclarations(output, methodNode.maxLocals, parameters);
        output.append("int64_t result = 0;\n");

        ProcessContext ctx = new ProcessContext(methodNode, "    ", null, cache);
        if (methodNode.instructions != null) {
            for (AbstractInsnNode instruction = methodNode.instructions.getFirst();
                 instruction != null;
                 instruction = instruction.getNext()) {
                emitInstruction(output, ctx, instruction, flag);
            }
        }
        output.append("return result;\n}\n");
        return output.toString();
    }

    private static Set<Integer> collectParamLocals(Type[] values, boolean flag) {
        Set<Integer> locals = new LinkedHashSet<Integer>();
        if (values == null) {
            return locals;
        }
        int slot = flag ? 0 : 1;
        for (Type value : values) {
            locals.add(Integer.valueOf(slot));
            slot += value.getSize();
        }
        return locals;
    }

    private static Set<Integer> collectNonParamLocals(MethodNode methodNode, Set<Integer> localIndices) {
        Set<Integer> locals = new LinkedHashSet<Integer>();
        if (methodNode == null) {
            return locals;
        }
        int count = methodNode.maxLocals;
        for (int index = 0; index < count; index++) {
            if (localIndices == null || !localIndices.contains(Integer.valueOf(index))) {
                locals.add(Integer.valueOf(index));
            }
        }
        return locals;
    }

    private static void appendPreDeclarations(StringBuilder output, int index, Set<Integer> localIndices) {
        if (output == null) {
            return;
        }
        for (int slot = 0; slot < index; slot++) {
            if (localIndices != null && localIndices.contains(Integer.valueOf(slot))) {
                continue;
            }
            output.append("int64_t local").append(slot).append(" = 0;\n");
        }
    }

    private static void emitInstruction(StringBuilder output, ProcessContext ctx, AbstractInsnNode instruction, boolean flag) {
        int opcode = instruction.getOpcode();
        if (opcode < 0) {
            return;
        }
        switch (opcode) {
            case Opcodes.RETURN:
                output.append("return;\n");
                break;
            case Opcodes.IRETURN:
            case Opcodes.LRETURN:
            case Opcodes.FRETURN:
            case Opcodes.DRETURN:
            case Opcodes.ARETURN:
                output.append("return result;\n");
                break;
            case Opcodes.ATHROW:
                output.append("jvmtpThrow(result);\n");
                break;
            case Opcodes.ICONST_M1:
            case Opcodes.ICONST_0:
            case Opcodes.ICONST_1:
            case Opcodes.ICONST_2:
            case Opcodes.ICONST_3:
            case Opcodes.ICONST_4:
            case Opcodes.ICONST_5:
            case Opcodes.LCONST_0:
            case Opcodes.LCONST_1:
            case Opcodes.FCONST_0:
            case Opcodes.FCONST_1:
            case Opcodes.FCONST_2:
            case Opcodes.DCONST_0:
            case Opcodes.DCONST_1:
            case Opcodes.ACONST_NULL:
                output.append("result = ").append(constantFor(opcode)).append(";\n");
                break;
            case Opcodes.ILOAD:
            case Opcodes.LLOAD:
            case Opcodes.FLOAD:
            case Opcodes.DLOAD:
            case Opcodes.ALOAD:
            case Opcodes.ISTORE:
            case Opcodes.LSTORE:
            case Opcodes.FSTORE:
            case Opcodes.DSTORE:
            case Opcodes.ASTORE:
                emitLocalAccess(output, instruction, opcode);
                break;
            case Opcodes.IADD:
            case Opcodes.LADD:
            case Opcodes.FADD:
            case Opcodes.DADD:
                emitBinary(output, ctx, "+");
                break;
            case Opcodes.ISUB:
            case Opcodes.LSUB:
            case Opcodes.FSUB:
            case Opcodes.DSUB:
                emitBinary(output, ctx, "-");
                break;
            case Opcodes.IMUL:
            case Opcodes.LMUL:
            case Opcodes.FMUL:
            case Opcodes.DMUL:
                emitBinary(output, ctx, "*");
                break;
            case Opcodes.IDIV:
            case Opcodes.LDIV:
            case Opcodes.FDIV:
            case Opcodes.DDIV:
                emitBinary(output, ctx, "/");
                break;
            case Opcodes.IREM:
            case Opcodes.LREM:
            case Opcodes.FREM:
            case Opcodes.DREM:
                emitBinary(output, ctx, "%");
                break;
            case Opcodes.INEG:
            case Opcodes.LNEG:
            case Opcodes.FNEG:
            case Opcodes.DNEG:
                output.append("result = -result;\n");
                break;
            case Opcodes.IAND:
            case Opcodes.LAND:
                emitBinary(output, ctx, "&");
                break;
            case Opcodes.IOR:
            case Opcodes.LOR:
                emitBinary(output, ctx, "|");
                break;
            case Opcodes.IXOR:
            case Opcodes.LXOR:
                emitBinary(output, ctx, "^");
                break;
            case Opcodes.ISHL:
            case Opcodes.LSHL:
                emitBinary(output, ctx, "<<");
                break;
            case Opcodes.ISHR:
            case Opcodes.LSHR:
                emitBinary(output, ctx, ">>");
                break;
            case Opcodes.IUSHR:
            case Opcodes.LUSHR:
                emitBinary(output, ctx, ">>>");
                break;
            case Opcodes.POP:
            case Opcodes.POP2:
            case Opcodes.DUP:
            case Opcodes.DUP_X1:
            case Opcodes.DUP_X2:
            case Opcodes.DUP2:
            case Opcodes.DUP2_X1:
            case Opcodes.DUP2_X2:
            case Opcodes.SWAP:
                me.jumanji144.jvmtp.process.codegen.insn.StackProcessor.process(ctx, instruction);
                break;
            case Opcodes.MONITORENTER:
            case Opcodes.MONITOREXIT:
                me.jumanji144.jvmtp.process.codegen.insn.MonitorProcessor.process(ctx, instruction);
                break;
            case Opcodes.NOP:
            default:
                if (flag) {
                    output.append("jvmtpStep(").append(instruction.getOpcode()).append(");\n");
                }
                break;
        }
    }

    private static void emitBinary(StringBuilder output, ProcessContext ctx, String operator) {
        String right = ctx.pop();
        String left = ctx.pop();
        output.append("result = ").append(left == null ? "0" : left)
                .append(' ').append(operator).append(' ')
                .append(right == null ? "0" : right).append(";\n");
        ctx.push();
    }

    private static void emitLocalAccess(StringBuilder output, AbstractInsnNode instruction, int opcode) {
        int var = ((org.objectweb.asm.tree.VarInsnNode) instruction).var;
        if (opcode >= Opcodes.ISTORE && opcode <= Opcodes.ASTORE) {
            output.append("local").append(var).append(" = result;\n");
        } else {
            output.append("result = local").append(var).append(";\n");
        }
    }

    private static String constantFor(int opcode) {
        switch (opcode) {
            case Opcodes.ICONST_M1:
                return "-1";
            case Opcodes.ICONST_0:
            case Opcodes.LCONST_0:
            case Opcodes.FCONST_0:
            case Opcodes.DCONST_0:
                return "0";
            case Opcodes.ICONST_1:
            case Opcodes.LCONST_1:
            case Opcodes.FCONST_1:
            case Opcodes.DCONST_1:
                return "1";
            case Opcodes.ICONST_2:
            case Opcodes.FCONST_2:
                return "2";
            case Opcodes.ICONST_3:
                return "3";
            case Opcodes.ICONST_4:
                return "4";
            case Opcodes.ICONST_5:
                return "5";
            case Opcodes.ACONST_NULL:
                return "NULL";
            default:
                return "0";
        }
    }

    private static String symbol(String signature) {
        StringBuilder name = new StringBuilder();
        for (int index = 0; index < signature.length(); index++) {
            char character = signature.charAt(index);
            if (Character.isLetterOrDigit(character) || character == '_' || character == '$') {
                name.append(character);
            } else {
                name.append('_');
            }
        }
        return name.toString();
    }
}
