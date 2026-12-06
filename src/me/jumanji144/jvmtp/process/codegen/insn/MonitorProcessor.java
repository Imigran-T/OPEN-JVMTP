package me.jumanji144.jvmtp.process.codegen.insn;

import me.jumanji144.jvmtp.process.codegen.ProcessContext;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;

public class MonitorProcessor
implements Opcodes {
    private MonitorProcessor() {
    }

    public static void process(ProcessContext ctx, AbstractInsnNode instruction) {
        if (ctx == null || instruction == null) {
            return;
        }
        int opcode = instruction.getOpcode();
        if (opcode != MONITORENTER && opcode != MONITOREXIT) {
            return;
        }
        String object = ctx.pop();
        if (object == null) {
            return;
        }
        String name = opcode == MONITORENTER ? "monitorEnter" : "monitorExit";
        String methodId = ctx.resolveMethodId(
                "jvmtp/runtime/Monitor", name, "(Ljava/lang/Object;)V", null, true, instruction);
        ctx.fmt("%s(%s);\n", methodId, object);
        ctx.insertExceptionCheck(instruction, true);
    }
}
