package me.jumanji144.jvmtp.process.codegen.insn;

import me.jumanji144.jvmtp.process.codegen.ProcessContext;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;

public class ArithmeticProcessor
implements Opcodes {
    private static final char[] TYPE_SUFFIXES = {'i', 'j', 'f', 'd', 'b', 'c', 's', 'z'};
    private static final String[] BINARY_OPS = {
        "+", "+", "+", "+",
        "-", "-", "-", "-",
        "*", "*", "*", "*",
        "/", "/", "/", "/",
        "%", "%", "%", "%"
    };

    private ArithmeticProcessor() {
    }

    private static String intType(char character) {
        switch (character) {
            case 'i':
                return "jint";
            case 'j':
                return "jlong";
            case 'f':
                return "jfloat";
            case 'd':
                return "jdouble";
            case 'b':
                return "jbyte";
            case 'c':
                return "jchar";
            case 's':
                return "jshort";
            case 'z':
                return "jboolean";
            default:
                return "jint";
        }
    }

    private static void emitBinaryExpression(ProcessContext ctx, String left, String right, String operator, String resultSymbol) {
        if ("+".equals(operator)) {
            String scrambled = ctx.newVariable();
            String carry = ctx.newVariable();
            ctx.fmt("%s = %s ^ %s;\n", scrambled, left, right);
            ctx.fmt("%s = %s & %s;\n", carry, left, right);
            ctx.fmt("%s = (%s) + 2 * (%s);\n", resultSymbol, scrambled, carry);
        } else {
            ctx.fmt("%s = %s %s %s;\n", resultSymbol, left, operator, right);
        }
    }

    private static void emitObfuscatedArithmetic(ProcessContext ctx, char character, String operator, String resultSymbol) {
        String right = ctx.pop();
        String left = ctx.pop();
        emitBinaryExpression(ctx, left, right, operator, resultSymbol);
    }

    private static void emitBinary(ProcessContext ctx, int opcode) {
        String right = ctx.pop();
        String left = ctx.pop();
        String result = ctx.push();
        emitBinaryExpression(ctx, left, right, BINARY_OPS[opcode - IADD], result);
    }

    private static void emitNegation(ProcessContext ctx, int opcode) {
        String value = ctx.pop();
        String result = ctx.push();
        char suffix = TYPE_SUFFIXES[(opcode - INEG) & 3];
        ctx.fmt("%s = (%s)(-%s);\n", result, intType(suffix), value);
    }

    private static void emitShift(ProcessContext ctx, int opcode) {
        String count = ctx.pop();
        String value = ctx.pop();
        String result = ctx.push();
        char suffix = TYPE_SUFFIXES[(opcode - ISHL) & 3];
        String operator;
        if (opcode == ISHL || opcode == LSHL) {
            operator = "<<";
        } else if (opcode == ISHR || opcode == LSHR) {
            operator = ">>";
        } else {
            operator = ">>>";
        }
        ctx.fmt("%s = (%s)(%s %s %s);\n", result, intType(suffix), value, operator, count);
    }

    private static void emitBitwise(ProcessContext ctx, int opcode) {
        String right = ctx.pop();
        String left = ctx.pop();
        String result = ctx.push();
        char suffix = TYPE_SUFFIXES[(opcode - IAND) & 3];
        String operator;
        if (opcode == IAND || opcode == LAND) {
            operator = "&";
        } else if (opcode == IOR || opcode == LOR) {
            operator = "|";
        } else {
            operator = "^";
        }
        ctx.fmt("%s = (%s)(%s %s %s);\n", result, intType(suffix), left, operator, right);
    }

    private static void emitComparison(ProcessContext ctx, int opcode) {
        String right = ctx.pop();
        String left = ctx.pop();
        String result = ctx.push();
        if (opcode == LCMP) {
            ctx.fmt("%s = (%s > %s) - (%s < %s);\n", result, left, right, left, right);
        } else {
            ctx.fmt("%s = (%s > %s) ? 1 : ((%s < %s) ? -1 : 0);\n", result, left, right, left, right);
        }
    }

    public static void process(ProcessContext ctx, AbstractInsnNode instruction) {
        int opcode = instruction.getOpcode();
        if (opcode >= IADD && opcode <= DREM) {
            emitBinary(ctx, opcode);
        } else if (opcode >= INEG && opcode <= DNEG) {
            emitNegation(ctx, opcode);
        } else if (opcode >= ISHL && opcode <= LUSHR) {
            emitShift(ctx, opcode);
        } else if (opcode >= IAND && opcode <= LXOR) {
            emitBitwise(ctx, opcode);
        } else if (opcode >= LCMP && opcode <= DCMPG) {
            emitComparison(ctx, opcode);
        }
    }

    private static void initNative() {
    }
}
