package me.jumanji144.jvmtp.process.codegen.insn;

import me.jumanji144.jvmtp.process.codegen.ProcessContext;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;

public class JumpProcessor
implements Opcodes {

    private JumpProcessor() {
    }

    public static void process(ProcessContext ctx, AbstractInsnNode instruction) {
        int opcode = instruction.getOpcode();
        JumpInsnNode jumpInsn = (JumpInsnNode) instruction;
        switch (opcode) {
            case IFEQ:
                emitUnaryBranch(ctx, jumpInsn, labelId(jumpInsn.label), '=');
                break;
            case IFNE:
                emitUnaryBranch(ctx, jumpInsn, labelId(jumpInsn.label), '!');
                break;
            case IFLT:
                emitUnaryBranch(ctx, jumpInsn, labelId(jumpInsn.label), '<');
                break;
            case IFGE:
                emitUnaryBranch(ctx, jumpInsn, labelId(jumpInsn.label), '>');
                break;
            case IFGT:
                emitUnaryBranch(ctx, jumpInsn, labelId(jumpInsn.label), '>');
                break;
            case IFLE:
                emitUnaryBranch(ctx, jumpInsn, labelId(jumpInsn.label), '<');
                break;
            case IF_ICMPEQ:
                emitBinaryBranch(ctx, jumpInsn, labelId(jumpInsn.label), '=');
                break;
            case IF_ICMPNE:
                emitBinaryBranch(ctx, jumpInsn, labelId(jumpInsn.label), '!');
                break;
            case IF_ICMPLT:
                emitBinaryBranch(ctx, jumpInsn, labelId(jumpInsn.label), '<');
                break;
            case IF_ICMPGE:
                emitBinaryBranch(ctx, jumpInsn, labelId(jumpInsn.label), '>');
                break;
            case IF_ICMPGT:
                emitBinaryBranch(ctx, jumpInsn, labelId(jumpInsn.label), '>');
                break;
            case IF_ICMPLE:
                emitBinaryBranch(ctx, jumpInsn, labelId(jumpInsn.label), '<');
                break;
            case IF_ACMPEQ:
                emitRefBranch(ctx, jumpInsn, true);
                break;
            case IF_ACMPNE:
                emitRefBranch(ctx, jumpInsn, false);
                break;
            case IFNULL:
            case IFNONNULL:
                emitNullBranch(ctx, jumpInsn, labelId(jumpInsn.label));
                break;
            case GOTO:
                emitComputedGoto(ctx, labelId(jumpInsn.label));
                break;
            case TABLESWITCH:
            case LOOKUPSWITCH:
                emitComputedBranch(ctx, jumpInsn, labelId(jumpInsn.label));
                break;
            default:
                break;
        }
    }

    private static String guard() {
        return "jvmtp_guard";
    }

    private static void emitUnaryBranch(ProcessContext ctx, JumpInsnNode jumpInsn, String label, char character) {
        String operand = ctx.pop();
        ctx.fmt("if (%s %c 0) goto %s;\n", operand, character, label);
    }

    private static void emitBinaryBranch(ProcessContext ctx, JumpInsnNode jumpInsn, String label, char character) {
        String right = ctx.pop();
        String left = ctx.pop();
        ctx.fmt("if (%s %c %s) goto %s;\n", left, character, right, label);
    }

    private static void emitNullBranch(ProcessContext ctx, JumpInsnNode jumpInsn, String label) {
        String operand = ctx.pop();
        String comparison = jumpInsn.getOpcode() == IFNULL ? "==" : "!=";
        ctx.fmt("if (%s %s NULL) goto %s;\n", operand, comparison, label);
    }

    private static void emitRefBranch(ProcessContext ctx, JumpInsnNode jumpInsn, boolean flag) {
        String right = ctx.pop();
        String left = ctx.pop();
        String comparison = flag ? "==" : "!=";
        ctx.fmt("if (%s %s %s) goto %s;\n", left, comparison, right, labelId(jumpInsn.label));
    }

    private static String cmpFn(String comparison) {
        switch (comparison) {
            case "eq":
                return "==";
            case "ne":
                return "!=";
            case "lt":
                return "<";
            case "ge":
                return ">=";
            case "gt":
                return ">";
            case "le":
                return "<=";
            default:
                return comparison;
        }
    }

    private static void emitComputedBranch(ProcessContext ctx, JumpInsnNode jumpInsn, String label) {
        String index = ctx.pop();
        ctx.fmt("switch (%s) { default: goto %s; }\n", index, label);
    }

    private static void emitComputedGoto(ProcessContext ctx, String label) {
        ctx.fmt("goto %s;\n", label);
    }

    private static String fallLabel(JumpInsnNode jumpInsn) {
        AbstractInsnNode next = jumpInsn.getNext();
        if (next instanceof LabelNode) {
            return labelId((LabelNode) next);
        }
        return labelId(jumpInsn.label);
    }

    public static String labelId(LabelNode label) {
        return "L" + Integer.toHexString(System.identityHashCode(label.getLabel()));
    }
}
