package me.jumanji144.jvmtp.process.codegen.insn;

import me.jumanji144.jvmtp.process.codegen.ProcessContext;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;

public class ReturnProcessor
implements Opcodes {
    private static final char[] RETURN_SUFFIXES = {'i', 'j', 'f', 'd', 'l'};

    private ReturnProcessor() {
    }

    private static String returnType(char suffix) {
        switch (suffix) {
            case 'i':
                return "jint";
            case 'j':
                return "jlong";
            case 'f':
                return "jfloat";
            case 'd':
                return "jdouble";
            case 'l':
                return "jobject";
            default:
                return "jobject";
        }
    }

    private static void emitValueReturn(ProcessContext ctx, int opcode) {
        char suffix = RETURN_SUFFIXES[opcode - IRETURN];
        String value = ctx.pop();
        ctx.dedent();
        if (suffix == 'l') {
            ctx.fmt("return %s;\n", value);
        } else {
            ctx.fmt("return (%s)%s;\n", returnType(suffix), value);
        }
    }

    private static void emitVoidReturn(ProcessContext ctx) {
        ctx.dedent();
        ctx.fmt("return;\n");
    }

    private static void emitThrow(ProcessContext ctx) {
        String value = ctx.pop();
        ctx.fmt("throw %s;\n", value);
    }

    public static void process(ProcessContext ctx, AbstractInsnNode instruction) {
        int opcode = instruction.getOpcode();
        if (opcode >= IRETURN && opcode <= ARETURN) {
            emitValueReturn(ctx, opcode);
        } else if (opcode == RETURN) {
            emitVoidReturn(ctx);
        } else if (opcode == ATHROW) {
            emitThrow(ctx);
        }
    }

    private static void initNative() {
    }
}
