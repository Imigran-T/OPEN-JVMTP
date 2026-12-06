package me.jumanji144.jvmtp.process.codegen.insn;

import me.jumanji144.jvmtp.process.codegen.ProcessContext;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;

public class StackProcessor
implements Opcodes {
    private StackProcessor() {
    }

    public static void process(ProcessContext ctx, AbstractInsnNode instruction) {
        if (ctx == null || instruction == null) {
            return;
        }
        int opcode = instruction.getOpcode();
        switch (opcode) {
            case POP:
                ctx.pop();
                break;
            case POP2:
                ctx.popWide();
                break;
            case DUP: {
                String a = ctx.pop();
                String first = ctx.push();
                String second = ctx.push();
                ctx.fmt("%s = %s;\n", first, a);
                ctx.fmt("%s = %s;\n", second, a);
                break;
            }
            case DUP_X1: {
                String a = ctx.pop();
                String b = ctx.pop();
                String first = ctx.push();
                String second = ctx.push();
                String third = ctx.push();
                ctx.fmt("%s = %s;\n", first, a);
                ctx.fmt("%s = %s;\n", second, b);
                ctx.fmt("%s = %s;\n", third, a);
                break;
            }
            case DUP_X2: {
                String a = ctx.pop();
                String b = ctx.pop();
                String c = ctx.pop();
                String first = ctx.push();
                String second = ctx.push();
                String third = ctx.push();
                String fourth = ctx.push();
                ctx.fmt("%s = %s;\n", first, a);
                ctx.fmt("%s = %s;\n", second, c);
                ctx.fmt("%s = %s;\n", third, b);
                ctx.fmt("%s = %s;\n", fourth, a);
                break;
            }
            case DUP2: {
                String a = ctx.popWide();
                String first = ctx.pushWide();
                String second = ctx.pushWide();
                ctx.fmt("%s = %s;\n", first, a);
                ctx.fmt("%s = %s;\n", second, a);
                break;
            }
            case DUP2_X1: {
                String a = ctx.popWide();
                String b = ctx.pop();
                String first = ctx.pushWide();
                String second = ctx.push();
                String third = ctx.pushWide();
                ctx.fmt("%s = %s;\n", first, a);
                ctx.fmt("%s = %s;\n", second, b);
                ctx.fmt("%s = %s;\n", third, a);
                break;
            }
            case DUP2_X2: {
                String a = ctx.popWide();
                String b = ctx.popWide();
                String first = ctx.pushWide();
                String second = ctx.pushWide();
                String third = ctx.pushWide();
                ctx.fmt("%s = %s;\n", first, a);
                ctx.fmt("%s = %s;\n", second, b);
                ctx.fmt("%s = %s;\n", third, a);
                break;
            }
            case SWAP: {
                String a = ctx.pop();
                String b = ctx.pop();
                String first = ctx.push();
                String second = ctx.push();
                ctx.fmt("%s = %s;\n", first, b);
                ctx.fmt("%s = %s;\n", second, a);
                break;
            }
            default:
                break;
        }
    }
}
