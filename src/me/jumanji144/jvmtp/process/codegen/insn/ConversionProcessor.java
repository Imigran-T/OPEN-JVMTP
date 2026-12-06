package me.jumanji144.jvmtp.process.codegen.insn;

import me.jumanji144.jvmtp.process.codegen.ProcessContext;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.LookupSwitchInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MultiANewArrayInsnNode;
import org.objectweb.asm.tree.TableSwitchInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

public class ConversionProcessor
implements Opcodes {

    private ConversionProcessor() {
    }

    public static void process(ProcessContext ctx, AbstractInsnNode instruction) {
        if (ctx == null || instruction == null) {
            return;
        }
        int opcode = instruction.getOpcode();
        switch (opcode) {
            case NOP:
                return;
            case ACONST_NULL:
                pushValue(ctx,"NULL");
                return;
            case ICONST_M1:
            case ICONST_0:
            case ICONST_1:
            case ICONST_2:
            case ICONST_3:
            case ICONST_4:
            case ICONST_5:
                pushValue(ctx,String.valueOf(opcode - ICONST_0));
                return;
            case LCONST_0:
            case LCONST_1:
                pushValue(ctx,String.valueOf(opcode - LCONST_0) + "LL");
                return;
            case FCONST_0:
            case FCONST_1:
            case FCONST_2:
                pushValue(ctx,String.valueOf(opcode - FCONST_0) + ".0f");
                return;
            case DCONST_0:
            case DCONST_1:
                pushValue(ctx,String.valueOf(opcode - DCONST_0) + ".0");
                return;
            case BIPUSH:
            case SIPUSH:
                pushValue(ctx,String.valueOf(((IntInsnNode) instruction).operand));
                return;
            case LDC:
                emitConstant(ctx, (LdcInsnNode) instruction);
                return;
            case ILOAD:
            case LLOAD:
            case FLOAD:
            case DLOAD:
            case ALOAD:
                emitLoad(ctx, opcode, ((VarInsnNode) instruction).var);
                return;
            case ISTORE:
            case LSTORE:
            case FSTORE:
            case DSTORE:
            case ASTORE:
                emitStore(ctx, opcode, ((VarInsnNode) instruction).var);
                return;
            case IINC:
                emitIncrement(ctx, (IincInsnNode) instruction);
                return;
            case IALOAD:
            case LALOAD:
            case FALOAD:
            case DALOAD:
            case AALOAD:
            case BALOAD:
            case CALOAD:
            case SALOAD:
                emitArrayLoad(ctx, opcode);
                return;
            case IASTORE:
            case LASTORE:
            case FASTORE:
            case DASTORE:
            case AASTORE:
            case BASTORE:
            case CASTORE:
            case SASTORE:
                emitArrayStore(ctx, opcode);
                return;
            case POP:
            case POP2:
            case DUP:
            case DUP_X1:
            case DUP_X2:
            case DUP2:
            case DUP2_X1:
            case DUP2_X2:
            case SWAP:
                emitStackOp(ctx, opcode);
                return;
            case IADD:
            case LADD:
            case FADD:
            case DADD:
            case ISUB:
            case LSUB:
            case FSUB:
            case DSUB:
            case IMUL:
            case LMUL:
            case FMUL:
            case DMUL:
            case IDIV:
            case LDIV:
            case FDIV:
            case DDIV:
            case IREM:
            case LREM:
            case FREM:
            case DREM:
                emitBinary(ctx, opcode);
                return;
            case INEG:
            case LNEG:
            case FNEG:
            case DNEG:
                emitUnary(ctx, opcode);
                return;
            case ISHL:
            case LSHL:
            case ISHR:
            case LSHR:
            case IUSHR:
            case LUSHR:
            case IAND:
            case LAND:
            case IOR:
            case LOR:
            case IXOR:
            case LXOR:
                emitBinary(ctx, opcode);
                return;
            case LCMP:
            case FCMPL:
            case FCMPG:
            case DCMPL:
            case DCMPG:
                emitCompare(ctx, opcode);
                return;
            case IFEQ:
            case IFNE:
            case IFLT:
            case IFGE:
            case IFGT:
            case IFLE:
            case IF_ICMPEQ:
            case IF_ICMPNE:
            case IF_ICMPLT:
            case IF_ICMPGE:
            case IF_ICMPGT:
            case IF_ICMPLE:
            case IF_ACMPEQ:
            case IF_ACMPNE:
            case GOTO:
            case JSR:
                emitJump(ctx, opcode, (JumpInsnNode) instruction);
                return;
            case IRETURN:
            case LRETURN:
            case FRETURN:
            case DRETURN:
            case ARETURN:
            case RETURN:
                emitReturn(ctx, opcode);
                return;
            case GETSTATIC:
            case PUTSTATIC:
            case GETFIELD:
            case PUTFIELD:
                emitField(ctx, opcode, (FieldInsnNode) instruction);
                return;
            case INVOKEVIRTUAL:
            case INVOKESPECIAL:
            case INVOKESTATIC:
            case INVOKEINTERFACE:
                emitInvoke(ctx, opcode, (MethodInsnNode) instruction);
                return;
            case INVOKEDYNAMIC:
                emitInvokeDynamic(ctx, (InvokeDynamicInsnNode) instruction);
                return;
            case NEW:
            case ANEWARRAY:
            case CHECKCAST:
            case INSTANCEOF:
                emitType(ctx, opcode, (TypeInsnNode) instruction);
                return;
            case ARRAYLENGTH:
                pushValue(ctx,"jniUtil_arrayLength(" + ctx.pop() + ")");
                return;
            case ATHROW:
                ctx.append("jniUtil_throw(" + ctx.pop() + ")");
                return;
            case MONITORENTER:
                ctx.append("jniUtil_monitorEnter(" + ctx.pop() + ")");
                return;
            case MONITOREXIT:
                ctx.append("jniUtil_monitorExit(" + ctx.pop() + ")");
                return;
            case NEWARRAY:
                emitNewArray(ctx, (IntInsnNode) instruction);
                return;
            case MULTIANEWARRAY:
                emitMultiArray(ctx, (MultiANewArrayInsnNode) instruction);
                return;
            case TABLESWITCH:
                emitTableSwitch(ctx, (TableSwitchInsnNode) instruction);
                return;
            case LOOKUPSWITCH:
                emitLookupSwitch(ctx, (LookupSwitchInsnNode) instruction);
                return;
            case RET:
                ctx.append("goto " + ((VarInsnNode) instruction).var);
                return;
            default:
                ctx.append("unsupported_opcode_" + opcode);
        }
    }

    private static void pushValue(ProcessContext ctx, String value) {
        String temp = ctx.push();
        ctx.fmt("%s = %s;", temp, value);
    }

    private static void emitConstant(ProcessContext ctx, LdcInsnNode node) {
        Object value = node.cst;
        if (value instanceof String) {
            pushValue(ctx,"stringPool(" + quote((String) value) + ")");
        } else if (value instanceof Integer) {
            pushValue(ctx,value.toString());
        } else if (value instanceof Long) {
            pushValue(ctx,value + "LL");
        } else if (value instanceof Float) {
            pushValue(ctx,value + "f");
        } else if (value instanceof Double) {
            pushValue(ctx,value.toString());
        } else {
            pushValue(ctx,"NULL");
        }
    }

    private static void emitLoad(ProcessContext ctx, int opcode, int var) {
        String type = typePrefix(opcode - ILOAD);
        ctx.fmt("%s local_%d = local_%d_%s;", type, var, var, type);
        pushValue(ctx,"local_" + var);
    }

    private static void emitStore(ProcessContext ctx, int opcode, int var) {
        String value = ctx.pop();
        ctx.fmt("local_%d_%s = %s;", var, typePrefix(opcode - ISTORE), value);
    }

    private static void emitIncrement(ProcessContext ctx, IincInsnNode node) {
        ctx.fmt("local_%d_i += %d;", node.var, node.incr);
    }

    private static void emitArrayLoad(ProcessContext ctx, int opcode) {
        String index = ctx.pop();
        String array = ctx.pop();
        ctx.fmt("%s arrayElement_%d = (%s)[%s];", typePrefix(opcode - IALOAD), opcode, array, index);
        pushValue(ctx,"arrayElement_" + opcode);
    }

    private static void emitArrayStore(ProcessContext ctx, int opcode) {
        String value = ctx.pop();
        String index = ctx.pop();
        String array = ctx.pop();
        ctx.fmt("(%s)[%s] = %s;", array, index, value);
    }

    private static void emitStackOp(ProcessContext ctx, int opcode) {
        switch (opcode) {
            case POP:
                ctx.pop();
                break;
            case POP2:
                ctx.pop();
                ctx.pop();
                break;
            case DUP:
                ctx.append("stack_dup()");
                break;
            case DUP_X1:
                ctx.append("stack_dup_x1()");
                break;
            case DUP_X2:
                ctx.append("stack_dup_x2()");
                break;
            case DUP2:
                ctx.append("stack_dup2()");
                break;
            case DUP2_X1:
                ctx.append("stack_dup2_x1()");
                break;
            case DUP2_X2:
                ctx.append("stack_dup2_x2()");
                break;
            case SWAP:
                ctx.append("stack_swap()");
                break;
            default:
                break;
        }
    }

    private static void emitBinary(ProcessContext ctx, int opcode) {
        String right = ctx.pop();
        String left = ctx.pop();
        String operator = binaryOperator(opcode);
        pushValue(ctx,left + " " + operator + " " + right);
    }

    private static void emitUnary(ProcessContext ctx, int opcode) {
        String value = ctx.pop();
        pushValue(ctx,"-" + value);
    }

    private static void emitCompare(ProcessContext ctx, int opcode) {
        String right = ctx.pop();
        String left = ctx.pop();
        pushValue(ctx,"jniUtil_compare(" + left + ", " + right + ")");
    }

    private static void emitJump(ProcessContext ctx, int opcode, JumpInsnNode node) {
        String label = node.label.getLabel().toString();
        switch (opcode) {
            case GOTO:
                ctx.append("goto " + label + ";");
                return;
            case JSR:
                ctx.append("jsr " + label + ";");
                return;
            case IFEQ:
            case IFNE:
            case IFLT:
            case IFGE:
            case IFGT:
            case IFLE: {
                String value = ctx.pop();
                ctx.fmt("if (%s %s 0) goto %s;", value, conditionOperator(opcode), label);
                return;
            }
            default: {
                String right = ctx.pop();
                String left = ctx.pop();
                ctx.fmt("if (%s %s %s) goto %s;", left, conditionOperator(opcode), right, label);
            }
        }
    }

    private static void emitReturn(ProcessContext ctx, int opcode) {
        if (opcode == RETURN) {
            ctx.append("return;");
        } else {
            ctx.append("return " + ctx.pop() + ";");
        }
    }

    private static void emitField(ProcessContext ctx, int opcode, FieldInsnNode node) {
        switch (opcode) {
            case GETSTATIC:
                pushValue(ctx,ctx.resolveFieldId(node.owner, node.name, node.desc, node.name, true, node));
                return;
            case PUTSTATIC:
                ctx.append(ctx.resolveFieldId(node.owner, node.name, node.desc, node.name, true, node) + " = " + ctx.pop() + ";");
                return;
            case GETFIELD:
                pushValue(ctx,ctx.pop() + "." + ctx.resolveFieldId(node.owner, node.name, node.desc, node.name, false, node));
                return;
            case PUTFIELD: {
                String value = ctx.pop();
                String receiver = ctx.pop();
                ctx.append(receiver + "." + ctx.resolveFieldId(node.owner, node.name, node.desc, node.name, false, node) + " = " + value + ";");
            }
            default:
                break;
        }
    }

    private static void emitInvoke(ProcessContext ctx, int opcode, MethodInsnNode node) {
        String methodId = ctx.resolveMethodId(node.owner, node.name, node.desc, node.name, (opcode == INVOKESTATIC), node);
        if (node.desc.endsWith("V")) {
            ctx.append(methodId + "();");
        } else {
            pushValue(ctx,methodId + "()");
        }
    }

    private static void emitInvokeDynamic(ProcessContext ctx, InvokeDynamicInsnNode node) {
        String call = ctx.jni("CallDynamic", node.name, node.desc);
        if (node.desc.endsWith("V")) {
            ctx.append(call + ";");
        } else {
            pushValue(ctx,call);
        }
    }

    private static void emitType(ProcessContext ctx, int opcode, TypeInsnNode node) {
        switch (opcode) {
            case NEW:
                pushValue(ctx,"jniUtil_newObject(" + ctx.resolveClass(node.desc) + ")");
                return;
            case ANEWARRAY:
                pushValue(ctx,"jniUtil_newArray(" + ctx.resolveClass(node.desc) + ", " + ctx.pop() + ")");
                return;
            case CHECKCAST:
                pushValue(ctx,"jniUtil_checkCast(" + ctx.pop() + ", " + ctx.resolveClass(node.desc) + ")");
                return;
            case INSTANCEOF:
                pushValue(ctx,"jniUtil_instanceOf(" + ctx.pop() + ", " + ctx.resolveClass(node.desc) + ")");
                return;
            default:
                break;
        }
    }

    private static void emitNewArray(ProcessContext ctx, IntInsnNode node) {
        pushValue(ctx,"jniUtil_newPrimitiveArray(" + arrayTypeCode(node.operand) + ", " + ctx.pop() + ")");
    }

    private static void emitMultiArray(ProcessContext ctx, MultiANewArrayInsnNode node) {
        pushValue(ctx,"jniUtil_newMultiArray(" + ctx.resolveClass(node.desc) + ", " + node.dims + ")");
    }

    private static void emitTableSwitch(ProcessContext ctx, TableSwitchInsnNode node) {
        pushValue(ctx,"jniUtil_tableSwitch(" + ctx.pop() + ", " + node.min + ", " + (node.min + node.labels.size() - 1) + ")");
    }

    private static void emitLookupSwitch(ProcessContext ctx, LookupSwitchInsnNode node) {
        pushValue(ctx,"jniUtil_lookupSwitch(" + ctx.pop() + ", " + node.keys.size() + ")");
    }

    private static String typePrefix(int family) {
        switch (family) {
            case 1:
                return "long";
            case 2:
                return "float";
            case 3:
                return "double";
            default:
                return "int64_t";
        }
    }

    private static String binaryOperator(int opcode) {
        switch (opcode) {
            case IADD:
            case LADD:
            case FADD:
            case DADD:
                return "+";
            case ISUB:
            case LSUB:
            case FSUB:
            case DSUB:
                return "-";
            case IMUL:
            case LMUL:
            case FMUL:
            case DMUL:
                return "*";
            case IDIV:
            case LDIV:
            case FDIV:
            case DDIV:
                return "/";
            case IREM:
            case LREM:
            case FREM:
            case DREM:
                return "%";
            case ISHL:
            case LSHL:
                return "<<";
            case ISHR:
            case LSHR:
                return ">>";
            case IUSHR:
            case LUSHR:
                return ">>>";
            case IAND:
            case LAND:
                return "&";
            case IOR:
            case LOR:
                return "|";
            case IXOR:
            case LXOR:
                return "^";
            default:
                return "?";
        }
    }

    private static String conditionOperator(int opcode) {
        switch (opcode) {
            case IFEQ:
            case IF_ICMPEQ:
            case IF_ACMPEQ:
                return "==";
            case IFNE:
            case IF_ICMPNE:
            case IF_ACMPNE:
                return "!=";
            case IFLT:
            case IF_ICMPLT:
                return "<";
            case IFGE:
            case IF_ICMPGE:
                return ">=";
            case IFGT:
            case IF_ICMPGT:
                return ">";
            case IFLE:
            case IF_ICMPLE:
                return "<=";
            default:
                return "?";
        }
    }

    private static String arrayTypeCode(int operand) {
        switch (operand) {
            case Opcodes.T_BOOLEAN:
                return "BOOL";
            case Opcodes.T_CHAR:
                return "CHAR";
            case Opcodes.T_FLOAT:
                return "FLOAT";
            case Opcodes.T_DOUBLE:
                return "DOUBLE";
            case Opcodes.T_BYTE:
                return "BYTE";
            case Opcodes.T_SHORT:
                return "SHORT";
            case Opcodes.T_INT:
                return "INT";
            case Opcodes.T_LONG:
                return "LONG";
            default:
                return "INT";
        }
    }

    private static String quote(String text) {
        StringBuilder result = new StringBuilder("\"");
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch == '\\') {
                result.append("\\\\");
            } else if (ch == '"') {
                result.append("\\\"");
            } else if (ch == '\n') {
                result.append("\\n");
            } else if (ch == '\r') {
                result.append("\\r");
            } else if (ch == '\t') {
                result.append("\\t");
            } else {
                result.append(ch);
            }
        }
        return result.append('"').toString();
    }
}
