package me.jumanji144.jvmtp.process.codegen;

import org.objectweb.asm.ConstantDynamic;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.LineNumberNode;
import org.objectweb.asm.tree.LookupSwitchInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MultiANewArrayInsnNode;
import org.objectweb.asm.tree.TableSwitchInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

public class InstructionProcessor
implements Opcodes {
    private static final String[] OPCODE_NAMES = {
        "NOP", "ACONST_NULL", "ICONST_M1", "ICONST_0", "ICONST_1", "ICONST_2", "ICONST_3", "ICONST_4", "ICONST_5",
        "LCONST_0", "LCONST_1", "FCONST_0", "FCONST_1", "FCONST_2", "DCONST_0", "DCONST_1", "BIPUSH", "SIPUSH",
        "LDC", "LDC_W", "LDC2_W", "ILOAD", "LLOAD", "FLOAD", "DLOAD", "ALOAD", "ILOAD_0", "ILOAD_1", "ILOAD_2",
        "ILOAD_3", "LLOAD_0", "LLOAD_1", "LLOAD_2", "LLOAD_3", "FLOAD_0", "FLOAD_1", "FLOAD_2", "FLOAD_3",
        "DLOAD_0", "DLOAD_1", "DLOAD_2", "DLOAD_3", "ALOAD_0", "ALOAD_1", "ALOAD_2", "ALOAD_3", "IALOAD",
        "LALOAD", "FALOAD", "DALOAD", "AALOAD", "BALOAD", "CALOAD", "SALOAD", "ISTORE", "LSTORE", "FSTORE",
        "DSTORE", "ASTORE", "ISTORE_0", "ISTORE_1", "ISTORE_2", "ISTORE_3", "LSTORE_0", "LSTORE_1", "LSTORE_2",
        "LSTORE_3", "FSTORE_0", "FSTORE_1", "FSTORE_2", "FSTORE_3", "DSTORE_0", "DSTORE_1", "DSTORE_2", "DSTORE_3",
        "ASTORE_0", "ASTORE_1", "ASTORE_2", "ASTORE_3", "IASTORE", "LASTORE", "FASTORE", "DASTORE", "AASTORE",
        "BASTORE", "CASTORE", "SASTORE", "POP", "POP2", "DUP", "DUP_X1", "DUP_X2", "DUP2", "DUP2_X1", "DUP2_X2",
        "SWAP", "IADD", "LADD", "FADD", "DADD", "ISUB", "LSUB", "FSUB", "DSUB", "IMUL", "LMUL", "FMUL", "DMUL",
        "IDIV", "LDIV", "FDIV", "DDIV", "IREM", "LREM", "FREM", "DREM", "INEG", "LNEG", "FNEG", "DNEG", "ISHL",
        "LSHL", "ISHR", "LSHR", "IUSHR", "LUSHR", "IAND", "LAND", "IOR", "LOR", "IXOR", "LXOR", "IINC", "I2L",
        "I2F", "I2D", "L2I", "L2F", "L2D", "F2I", "F2L", "F2D", "D2I", "D2L", "D2F", "I2B", "I2C", "I2S",
        "LCMP", "FCMPL", "FCMPG", "DCMPL", "DCMPG", "IFEQ", "IFNE", "IFLT", "IFGE", "IFGT", "IFLE", "IF_ICMPEQ",
        "IF_ICMPNE", "IF_ICMPLT", "IF_ICMPGE", "IF_ICMPGT", "IF_ICMPLE", "IF_ACMPEQ", "IF_ACMPNE", "GOTO", "JSR",
        "RET", "TABLESWITCH", "LOOKUPSWITCH", "IRETURN", "LRETURN", "FRETURN", "DRETURN", "ARETURN", "RETURN",
        "GETSTATIC", "PUTSTATIC", "GETFIELD", "PUTFIELD", "INVOKEVIRTUAL", "INVOKESPECIAL", "INVOKESTATIC",
        "INVOKEINTERFACE", "INVOKEDYNAMIC", "NEW", "NEWARRAY", "ANEWARRAY", "ARRAYLENGTH", "ATHROW", "CHECKCAST",
        "INSTANCEOF", "MONITORENTER", "MONITOREXIT", "WIDE", "MULTIANEWARRAY", "IFNULL", "IFNONNULL", "GOTO_W",
        "JSR_W"
    };

    private InstructionProcessor() {
    }

    private static String describeInsn(AbstractInsnNode instruction) {
        int opcode = instruction.getOpcode();
        String name = opcode >= 0 && opcode < OPCODE_NAMES.length ? OPCODE_NAMES[opcode] : null;
        if (name == null) {
            if (instruction instanceof LabelNode) {
                name = "LABEL";
            } else if (instruction instanceof LineNumberNode) {
                name = "LINE";
            } else if (instruction instanceof FrameNode) {
                name = "FRAME";
            } else {
                name = "UNKNOWN";
            }
        }
        if (instruction instanceof FieldInsnNode) {
            FieldInsnNode field = (FieldInsnNode)instruction;
            return name + " " + field.owner + "." + field.name + ":" + field.desc;
        }
        if (instruction instanceof MethodInsnNode) {
            MethodInsnNode method = (MethodInsnNode)instruction;
            return name + " " + method.owner + "." + method.name + method.desc;
        }
        if (instruction instanceof InvokeDynamicInsnNode) {
            InvokeDynamicInsnNode dynamic = (InvokeDynamicInsnNode)instruction;
            return name + " " + dynamic.name + dynamic.desc;
        }
        if (instruction instanceof TypeInsnNode) {
            return name + " " + ((TypeInsnNode)instruction).desc;
        }
        if (instruction instanceof LdcInsnNode) {
            return name + " " + sanitiseConstant(((LdcInsnNode)instruction).cst);
        }
        if (instruction instanceof VarInsnNode) {
            return name + " " + ((VarInsnNode)instruction).var;
        }
        if (instruction instanceof IincInsnNode) {
            IincInsnNode increment = (IincInsnNode)instruction;
            return name + " " + increment.var + " " + increment.incr;
        }
        if (instruction instanceof IntInsnNode) {
            return name + " " + ((IntInsnNode)instruction).operand;
        }
        if (instruction instanceof JumpInsnNode) {
            return name;
        }
        if (instruction instanceof MultiANewArrayInsnNode) {
            MultiANewArrayInsnNode array = (MultiANewArrayInsnNode)instruction;
            return name + " " + array.desc + " " + array.dims;
        }
        if (instruction instanceof LineNumberNode) {
            return name + " " + ((LineNumberNode)instruction).line;
        }
        return name;
    }

    private static String sanitiseConstant(Object constant) {
        if (constant == null) {
            return "NULL";
        }
        if (constant instanceof String) {
            return quote((String)constant);
        }
        if (constant instanceof Type) {
            return quote(((Type)constant).getDescriptor());
        }
        if (constant instanceof Handle) {
            Handle handle = (Handle)constant;
            return quote(handle.getOwner() + "." + handle.getName() + handle.getDesc());
        }
        if (constant instanceof ConstantDynamic) {
            ConstantDynamic dynamic = (ConstantDynamic)constant;
            return quote(dynamic.getName() + dynamic.getDescriptor());
        }
        if (constant instanceof Integer) {
            return Integer.toString((Integer)constant);
        }
        if (constant instanceof Long) {
            return Long.toString((Long)constant) + "L";
        }
        if (constant instanceof Float) {
            float value = (Float)constant;
            if (Float.isNaN(value)) {
                return "NAN_F";
            }
            if (value == Float.POSITIVE_INFINITY) {
                return "INF_F";
            }
            if (value == Float.NEGATIVE_INFINITY) {
                return "NINF_F";
            }
            return Float.toString(value) + "F";
        }
        if (constant instanceof Double) {
            double value = (Double)constant;
            if (Double.isNaN(value)) {
                return "NAN_D";
            }
            if (value == Double.POSITIVE_INFINITY) {
                return "INF_D";
            }
            if (value == Double.NEGATIVE_INFINITY) {
                return "NINF_D";
            }
            return Double.toString(value);
        }
        if (constant instanceof Boolean) {
            return ((Boolean)constant) ? "1" : "0";
        }
        if (constant instanceof Character) {
            return Integer.toString((Character)constant);
        }
        return quote(constant.toString());
    }

    private static String quote(String value) {
        StringBuilder builder = new StringBuilder(value.length() + 2);
        builder.append('"');
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            switch (ch) {
                case '"':
                    builder.append("\\\"");
                    break;
                case '\\':
                    builder.append("\\\\");
                    break;
                case '\n':
                    builder.append("\\n");
                    break;
                case '\r':
                    builder.append("\\r");
                    break;
                case '\t':
                    builder.append("\\t");
                    break;
                case '\b':
                    builder.append("\\b");
                    break;
                case '\f':
                    builder.append("\\f");
                    break;
                default:
                    if (ch < 0x20 || ch > 0x7e) {
                        builder.append(String.format("\\u%04x", (int)ch));
                    } else {
                        builder.append(ch);
                    }
                    break;
            }
        }
        builder.append('"');
        return builder.toString();
    }

    public static void process(ProcessContext ctx, AbstractInsnNode instruction) {
        int opcode = instruction.getOpcode();
        if (instruction instanceof LabelNode) {
            ctx.raw("L" + labelIndex(instruction) + ":;");
            return;
        }
        if (instruction instanceof LineNumberNode) {
            ctx.fmt("#line %d\n", ((LineNumberNode)instruction).line);
            return;
        }
        if (instruction instanceof FrameNode) {
            ctx.syncStackFromFrame(instruction);
            return;
        }
        switch (opcode) {
            case ACONST_NULL:
                ctx.emitNullCheck(instruction, ctx.push());
                return;
            case ICONST_M1:
            case ICONST_0:
            case ICONST_1:
            case ICONST_2:
            case ICONST_3:
            case ICONST_4:
            case ICONST_5:
                ctx.fmt("int32_t %s = %d;\n", ctx.push(), opcode - ICONST_0);
                return;
            case LCONST_0:
            case LCONST_1:
                ctx.fmt("int64_t %s = %dLL;\n", ctx.pushWide(), opcode - LCONST_0);
                return;
            case FCONST_0:
            case FCONST_1:
            case FCONST_2:
                ctx.fmt("float %s = %.1ff;\n", ctx.push(), (float)(opcode - FCONST_0));
                return;
            case DCONST_0:
            case DCONST_1:
                ctx.fmt("double %s = %.1f;\n", ctx.pushWide(), (double)(opcode - DCONST_0));
                return;
            case BIPUSH:
            case SIPUSH:
                ctx.fmt("int32_t %s = %d;\n", ctx.push(), ((IntInsnNode)instruction).operand);
                return;
            case LDC:
                emitConstant(ctx, ((LdcInsnNode)instruction).cst);
                return;
            case ILOAD:
            case FLOAD:
            case ALOAD:
                ctx.fmt("%s = %s;\n", ctx.push(), local(((VarInsnNode)instruction).var));
                return;
            case LLOAD:
            case DLOAD:
                ctx.fmt("%s = %s;\n", ctx.pushWide(), local(((VarInsnNode)instruction).var));
                return;
            case IALOAD:
            case BALOAD:
            case CALOAD:
            case SALOAD:
                emitArrayLoad(ctx, "int32_t", ctx.push());
                return;
            case LALOAD:
                emitArrayLoad(ctx, "int64_t", ctx.pushWide());
                return;
            case FALOAD:
                emitArrayLoad(ctx, "float", ctx.push());
                return;
            case DALOAD:
                emitArrayLoad(ctx, "double", ctx.pushWide());
                return;
            case AALOAD:
                emitArrayLoad(ctx, "jobject", ctx.push());
                return;
            case ISTORE:
            case FSTORE:
            case ASTORE:
                ctx.fmt("%s = %s;\n", local(((VarInsnNode)instruction).var), ctx.pop());
                return;
            case LSTORE:
            case DSTORE:
                ctx.fmt("%s = %s;\n", local(((VarInsnNode)instruction).var), ctx.popWide());
                return;
            case IASTORE:
            case BASTORE:
            case CASTORE:
            case SASTORE:
            case FASTORE:
            case AASTORE:
                emitArrayStore(ctx, false);
                return;
            case LASTORE:
            case DASTORE:
                emitArrayStore(ctx, true);
                return;
            case POP:
                ctx.pop();
                return;
            case POP2:
                ctx.popWide();
                return;
            case DUP:
                emitDup(ctx, false);
                return;
            case DUP2:
                emitDup(ctx, true);
                return;
            case SWAP: {
                String first = ctx.pop();
                String second = ctx.pop();
                ctx.push();
                ctx.push();
                ctx.fmt("%s = %s;\n", second, first);
                return;
            }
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
            case IAND:
            case LAND:
            case IOR:
            case LOR:
            case IXOR:
            case LXOR:
                emitBinary(ctx, opcode, arithmeticOperator(opcode), isWide(opcode));
                return;
            case IDIV:
            case LDIV:
            case IREM:
            case LREM:
                emitDivision(ctx, opcode, isWide(opcode));
                return;
            case FDIV:
            case DDIV:
            case FREM:
            case DREM:
                emitBinary(ctx, opcode, arithmeticOperator(opcode), isWide(opcode));
                return;
            case ISHL:
            case ISHR:
            case IUSHR:
                emitShift(ctx, false, arithmeticOperator(opcode));
                return;
            case LSHL:
            case LSHR:
            case LUSHR:
                emitShift(ctx, true, arithmeticOperator(opcode));
                return;
            case INEG:
            case LNEG:
            case FNEG:
            case DNEG:
                emitNegate(ctx, isWide(opcode));
                return;
            case IINC: {
                IincInsnNode increment = (IincInsnNode)instruction;
                ctx.fmt("%s += %d;\n", local(increment.var), increment.incr);
                return;
            }
            case I2L:
            case I2F:
            case I2D:
            case L2I:
            case L2F:
            case L2D:
            case F2I:
            case F2L:
            case F2D:
            case D2I:
            case D2L:
            case D2F:
            case I2B:
            case I2C:
            case I2S:
                emitConversion(ctx, opcode);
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
            case IFNULL:
            case IFNONNULL:
                emitUnaryBranch(ctx, opcode, ((JumpInsnNode)instruction));
                return;
            case IF_ICMPEQ:
            case IF_ICMPNE:
            case IF_ICMPLT:
            case IF_ICMPGE:
            case IF_ICMPGT:
            case IF_ICMPLE:
            case IF_ACMPEQ:
            case IF_ACMPNE:
                emitBinaryBranch(ctx, opcode, ((JumpInsnNode)instruction));
                return;
            case GOTO:
            case JSR:
                ctx.fmt("goto L%d;\n", labelIndex(((JumpInsnNode)instruction).label));
                return;
            case RET:
                ctx.fmt("return %s;\n", local(((VarInsnNode)instruction).var));
                return;
            case TABLESWITCH:
                emitTableSwitch(ctx, (TableSwitchInsnNode)instruction);
                return;
            case LOOKUPSWITCH:
                emitLookupSwitch(ctx, (LookupSwitchInsnNode)instruction);
                return;
            case IRETURN:
            case FRETURN:
            case ARETURN:
                ctx.fmt("return %s;\n", ctx.pop());
                return;
            case LRETURN:
            case DRETURN:
                ctx.fmt("return %s;\n", ctx.popWide());
                return;
            case RETURN:
                ctx.append("return;\n");
                return;
            case GETSTATIC:
            case PUTSTATIC:
            case GETFIELD:
            case PUTFIELD:
                emitField(ctx, (FieldInsnNode)instruction);
                return;
            case INVOKEVIRTUAL:
            case INVOKESPECIAL:
            case INVOKESTATIC:
            case INVOKEINTERFACE:
                emitInvoke(ctx, (MethodInsnNode)instruction);
                return;
            case INVOKEDYNAMIC:
                emitInvokeDynamic(ctx, (InvokeDynamicInsnNode)instruction);
                return;
            case NEW:
                emitNew(ctx, ((TypeInsnNode)instruction).desc);
                return;
            case NEWARRAY: {
                IntInsnNode intInsn = (IntInsnNode)instruction;
                ctx.fmt("jobject %s = NewArray(%s, %d);\n", ctx.push(), ctx.pop(), intInsn.operand);
                return;
            }
            case ANEWARRAY:
                ctx.fmt("jobject %s = NewObjectArray(%s, %s);\n", ctx.push(), ctx.pop(), ctx.resolveClass(((TypeInsnNode)instruction).desc));
                return;
            case ARRAYLENGTH:
                ctx.fmt("int32_t %s = ArrayLength(%s);\n", ctx.push(), ctx.pop());
                return;
            case ATHROW:
                ctx.fmt("Throw(%s);\n", ctx.pop());
                return;
            case CHECKCAST:
                emitCast(ctx, ((TypeInsnNode)instruction).desc);
                return;
            case INSTANCEOF:
                ctx.fmt("int32_t %s = InstanceOf(%s, %s);\n", ctx.push(), ctx.pop(), ctx.resolveClass(((TypeInsnNode)instruction).desc));
                return;
            case MONITORENTER:
                ctx.fmt("MonitorEnter(%s);\n", ctx.pop());
                return;
            case MONITOREXIT:
                ctx.fmt("MonitorExit(%s);\n", ctx.pop());
                return;
            case MULTIANEWARRAY: {
                MultiANewArrayInsnNode array = (MultiANewArrayInsnNode)instruction;
                StringBuilder dimensions = new StringBuilder();
                for (int i = 0; i < array.dims; i++) {
                    if (i > 0) {
                        dimensions.append(", ");
                    }
                    dimensions.append(ctx.pop());
                }
                ctx.fmt("jobject %s = NewMultiArray(%s, %s);\n", ctx.push(), ctx.resolveClass(array.desc), dimensions);
                return;
            }
            default:
                ctx.fmt("UnknownInsn(%s);\n", describeInsn(instruction));
        }
    }

    private static void emitConstant(ProcessContext ctx, Object value) {
        if (value instanceof Long || value instanceof Double) {
            ctx.fmt("int64_t %s = %s;\n", ctx.pushWide(), sanitiseConstant(value));
        } else if (value instanceof Float) {
            ctx.fmt("float %s = %s;\n", ctx.push(), sanitiseConstant(value));
        } else if (value instanceof Integer) {
            ctx.fmt("int32_t %s = %s;\n", ctx.push(), sanitiseConstant(value));
        } else if (value instanceof Type) {
            ctx.fmt("jclass %s = %s;\n", ctx.push(), ctx.resolveClass(((Type)value).getDescriptor()));
        } else if (value instanceof Handle) {
            Handle handle = (Handle)value;
            ctx.fmt("jobject %s = %s;\n", ctx.push(), ctx.jni("Handle", sanitiseConstant(handle)));
        } else if (value instanceof ConstantDynamic) {
            ConstantDynamic dynamic = (ConstantDynamic)value;
            ctx.fmt("jobject %s = %s;\n", ctx.push(), ctx.jni("ConstantDynamic", sanitiseConstant(dynamic)));
        } else {
            ctx.fmt("jstring %s = %s;\n", ctx.push(), ctx.stringPool((String)value));
        }
    }

    private static void emitArrayLoad(ProcessContext ctx, String type, String target) {
        String index = ctx.pop();
        String array = ctx.pop();
        ctx.fmt("%s %s = ArrayLoad(%s, %s);\n", type, target, array, index);
    }

    private static void emitArrayStore(ProcessContext ctx, boolean wide) {
        String value = wide ? ctx.popWide() : ctx.pop();
        String index = ctx.pop();
        String array = ctx.pop();
        ctx.fmt("ArrayStore(%s, %s, %s);\n", array, index, value);
    }

    private static void emitDup(ProcessContext ctx, boolean wide) {
        String value = wide ? ctx.popWide() : ctx.pop();
        String first = wide ? ctx.pushWide() : ctx.push();
        String second = wide ? ctx.pushWide() : ctx.push();
        ctx.fmt("%s = %s;\n%s = %s;\n", first, value, second, value);
    }

    private static void emitBinary(ProcessContext ctx, int opcode, String operator, boolean wide) {
        String right = wide ? ctx.popWide() : ctx.pop();
        String left = wide ? ctx.popWide() : ctx.pop();
        String result = wide ? ctx.pushWide() : ctx.push();
        ctx.fmt("%s = %s %s %s;\n", result, left, operator, right);
    }

    private static void emitDivision(ProcessContext ctx, int opcode, boolean wide) {
        String right = wide ? ctx.popWide() : ctx.pop();
        String left = wide ? ctx.popWide() : ctx.pop();
        String result = wide ? ctx.pushWide() : ctx.push();
        if (opcode == LDIV) {
            ctx.fmt("%s = Long.divideUnsigned(%s, %s);\n", result, left, right);
        } else if (opcode == LREM) {
            ctx.fmt("%s = Long.remainderUnsigned(%s, %s);\n", result, left, right);
        } else if (opcode == IDIV) {
            ctx.fmt("%s = %s / %s;\n", result, left, right);
        } else {
            ctx.fmt("%s = %s %% %s;\n", result, left, right);
        }
    }

    private static void emitShift(ProcessContext ctx, boolean wide, String operator) {
        String distance = ctx.pop();
        String value = wide ? ctx.popWide() : ctx.pop();
        String result = wide ? ctx.pushWide() : ctx.push();
        ctx.fmt("%s = %s %s %s;\n", result, value, operator, distance);
    }

    private static void emitNegate(ProcessContext ctx, boolean wide) {
        String value = wide ? ctx.popWide() : ctx.pop();
        String result = wide ? ctx.pushWide() : ctx.push();
        ctx.fmt("%s = -%s;\n", result, value);
    }

    private static void emitConversion(ProcessContext ctx, int opcode) {
        boolean wide = opcode == I2L || opcode == I2D || opcode == L2D || opcode == F2D || opcode == D2L;
        String value = wide ? ctx.pop() : ctx.pop();
        String result = wide ? ctx.pushWide() : ctx.push();
        String type = conversionType(opcode);
        ctx.fmt("%s %s = (%s)%s;\n", type, result, type, value);
    }

    private static void emitCompare(ProcessContext ctx, int opcode) {
        String right = opcode == LCMP || opcode == DCMPL || opcode == DCMPG ? ctx.popWide() : ctx.pop();
        String left = opcode == LCMP || opcode == DCMPL || opcode == DCMPG ? ctx.popWide() : ctx.pop();
        String result = ctx.push();
        if (opcode == LCMP) {
            ctx.fmt("%s = Long.compare(%s, %s);\n", result, left, right);
        } else {
            int mode = opcode == FCMPG || opcode == DCMPG ? 1 : -1;
            ctx.fmt("%s = Compare(%s, %s, %d);\n", result, left, right, mode);
        }
    }

    private static void emitUnaryBranch(ProcessContext ctx, int opcode, JumpInsnNode jump) {
        String value = ctx.pop();
        String condition = unaryCondition(opcode, value);
        ctx.fmt("if (%s) goto L%d;\n", condition, labelIndex(jump.label));
    }

    private static void emitBinaryBranch(ProcessContext ctx, int opcode, JumpInsnNode jump) {
        String right = ctx.pop();
        String left = ctx.pop();
        String condition = binaryCondition(opcode, left, right);
        ctx.fmt("if (%s) goto L%d;\n", condition, labelIndex(jump.label));
    }

    private static void emitTableSwitch(ProcessContext ctx, TableSwitchInsnNode table) {
        String key = ctx.pop();
        StringBuilder builder = new StringBuilder();
        builder.append("switch (").append(key).append(") {\n");
        for (int i = 0; i < table.labels.size(); i++) {
            builder.append("case ").append(table.min + i).append(": goto L").append(labelIndex(table.labels.get(i))).append(";\n");
        }
        builder.append("default: goto L").append(labelIndex(table.dflt)).append(";\n}\n");
        ctx.append(builder.toString());
    }

    private static void emitLookupSwitch(ProcessContext ctx, LookupSwitchInsnNode lookup) {
        String key = ctx.pop();
        StringBuilder builder = new StringBuilder();
        builder.append("switch (").append(key).append(") {\n");
        for (int i = 0; i < lookup.keys.size(); i++) {
            builder.append("case ").append(lookup.keys.get(i)).append(": goto L").append(labelIndex(lookup.labels.get(i))).append(";\n");
        }
        builder.append("default: goto L").append(labelIndex(lookup.dflt)).append(";\n}\n");
        ctx.append(builder.toString());
    }

    private static void emitField(ProcessContext ctx, FieldInsnNode field) {
        String owner = ctx.resolveClass(field.owner);
        switch (field.getOpcode()) {
            case GETSTATIC:
                ctx.fmt("jobject %s = GetStaticField(%s, %s);\n", ctx.push(), owner, ctx.resolveFieldId(field.owner, field.name, field.desc, null, field.getOpcode() == GETSTATIC, null));
                return;
            case PUTSTATIC:
                ctx.fmt("PutStaticField(%s, %s, %s);\n", owner, ctx.resolveFieldId(field.owner, field.name, field.desc, null, false, null), ctx.pop());
                return;
            case GETFIELD: {
                String target = ctx.pop();
                ctx.fmt("jobject %s = GetField(%s, %s);\n", ctx.push(), target, ctx.resolveFieldId(field.owner, field.name, field.desc, null, false, null));
                return;
            }
            default: {
                String value = ctx.pop();
                String target = ctx.pop();
                ctx.fmt("PutField(%s, %s, %s);\n", target, ctx.resolveFieldId(field.owner, field.name, field.desc, null, false, null), value);
            }
        }
    }

    private static void emitInvoke(ProcessContext ctx, MethodInsnNode method) {
        int opcode = method.getOpcode();
        int count = Type.getArgumentTypes(method.desc).length + (opcode == INVOKEVIRTUAL || opcode == INVOKESPECIAL || opcode == INVOKEINTERFACE ? 1 : 0);
        StringBuilder args = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) {
                args.insert(0, ", ");
            }
            args.insert(0, ctx.pop());
        }
        String id = ctx.resolveMethodId(method.owner, method.name, method.desc, null, opcode == INVOKEINTERFACE, null);
        if (Type.getReturnType(method.desc) == Type.VOID_TYPE) {
            ctx.fmt("CallVoidMethod(%s, %s, %s);\n", ctx.resolveClass(method.owner), id, args);
        } else {
            ctx.fmt("jobject %s = CallMethod(%s, %s, %s);\n", ctx.push(), ctx.resolveClass(method.owner), id, args);
        }
    }

    private static void emitInvokeDynamic(ProcessContext ctx, InvokeDynamicInsnNode dynamic) {
        int count = Type.getArgumentTypes(dynamic.desc).length;
        StringBuilder args = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) {
                args.insert(0, ", ");
            }
            args.insert(0, ctx.pop());
        }
        ctx.fmt("jobject %s = InvokeDynamic(%s, %s);\n", ctx.push(), sanitiseConstant(dynamic.name + dynamic.desc), args);
    }

    private static void emitNew(ProcessContext ctx, String descriptor) {
        ctx.fmt("jobject %s = NewObject(%s);\n", ctx.push(), ctx.resolveClass(descriptor));
    }

    private static void emitCast(ProcessContext ctx, String descriptor) {
        String value = ctx.pop();
        ctx.fmt("jobject %s = CheckCast(%s, %s);\n", ctx.push(), value, ctx.resolveClass(descriptor));
    }

    private static int labelIndex(AbstractInsnNode label) {
        int index = 0;
        AbstractInsnNode current = label;
        while (current.getPrevious() != null) {
            current = current.getPrevious();
            if (current instanceof LabelNode) {
                index++;
            }
        }
        return index;
    }

    private static String local(int slot) {
        return "v" + slot;
    }

    private static boolean isWide(int opcode) {
        return opcode == LADD || opcode == LSUB || opcode == LMUL || opcode == LDIV || opcode == LREM
            || opcode == LAND || opcode == LOR || opcode == LXOR || opcode == DADD || opcode == DSUB
            || opcode == DMUL || opcode == DDIV || opcode == DREM || opcode == LNEG || opcode == DNEG;
    }

    private static String arithmeticOperator(int opcode) {
        switch (opcode) {
            case IADD: case LADD: case FADD: case DADD: return "+";
            case ISUB: case LSUB: case FSUB: case DSUB: return "-";
            case IMUL: case LMUL: case FMUL: case DMUL: return "*";
            case IAND: case LAND: return "&";
            case IOR: case LOR: return "|";
            case IXOR: case LXOR: return "^";
            case ISHL: case LSHL: return "<<";
            case ISHR: case LSHR: return ">>";
            case IUSHR: case LUSHR: return ">>>";
            default: return "?";
        }
    }

    private static String conversionType(int opcode) {
        switch (opcode) {
            case I2L:
            case F2L:
            case D2L:
                return "int64_t";
            case I2F:
            case L2F:
            case D2F:
                return "float";
            case I2D:
            case L2D:
            case F2D:
                return "double";
            case L2I:
            case F2I:
            case D2I:
            case I2B:
            case I2C:
            case I2S:
                return "int32_t";
            default:
                return "int32_t";
        }
    }

    private static String unaryCondition(int opcode, String value) {
        switch (opcode) {
            case IFEQ: case IFNULL: return value + " == 0";
            case IFNE: case IFNONNULL: return value + " != 0";
            case IFLT: return value + " < 0";
            case IFGE: return value + " >= 0";
            case IFGT: return value + " > 0";
            case IFLE: return value + " <= 0";
            default: return "0";
        }
    }

    private static String binaryCondition(int opcode, String left, String right) {
        switch (opcode) {
            case IF_ICMPEQ: case IF_ACMPEQ: return left + " == " + right;
            case IF_ICMPNE: case IF_ACMPNE: return left + " != " + right;
            case IF_ICMPLT: return left + " < " + right;
            case IF_ICMPGE: return left + " >= " + right;
            case IF_ICMPGT: return left + " > " + right;
            case IF_ICMPLE: return left + " <= " + right;
            default: return "0";
        }
    }

    private static void initNative() {
        if (OPCODE_NAMES.length != 202) {
            throw new IllegalStateException();
        }
    }
}
