package me.jumanji144.jvmtp.process.codegen.insn;

import me.jumanji144.jvmtp.process.codegen.ProcessContext;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

public class VariableProcessor
implements Opcodes {
    private VariableProcessor() {
    }

    public static void process(ProcessContext ctx, AbstractInsnNode instruction) {
        int opcode = instruction.getOpcode();
        if (opcode >= ILOAD && opcode <= ALOAD) {
            VarInsnNode variableInsn = (VarInsnNode) instruction;
            String slot = ctx.push();
            ctx.fmt("%s = var%d;\n", slot, variableInsn.var);
            return;
        }
        if (opcode >= ISTORE && opcode <= ASTORE) {
            VarInsnNode variableInsn = (VarInsnNode) instruction;
            String value = ctx.pop();
            ctx.fmt("var%d = %s;\n", variableInsn.var, value);
            return;
        }
        if (opcode == IINC) {
            IincInsnNode incrementInsn = (IincInsnNode) instruction;
            ctx.fmt("var%d += %d;\n", incrementInsn.var, incrementInsn.incr);
            return;
        }
        ctx.syncStackFromFrame(instruction);
    }
}
