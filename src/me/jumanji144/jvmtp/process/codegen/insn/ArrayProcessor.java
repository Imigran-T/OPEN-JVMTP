package me.jumanji144.jvmtp.process.codegen.insn;

import me.jumanji144.jvmtp.process.codegen.ProcessContext;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.MultiANewArrayInsnNode;

public class ArrayProcessor
implements Opcodes {
    private static final char[] ELEMENT_SUFFIXES = {'Z', 'B', 'C', 'S', 'I', 'J', 'F', 'D', 'L'};

    private ArrayProcessor() {
    }

    private static String hotspotArrayBaseSymbol(char character) {
        switch (character) {
            case 'Z':
                return "jboolean";
            case 'B':
                return "jbyte";
            case 'C':
                return "jchar";
            case 'S':
                return "jshort";
            case 'I':
                return "jint";
            case 'J':
                return "jlong";
            case 'F':
                return "jfloat";
            case 'D':
                return "jdouble";
            default:
                return "jobject";
        }
    }

    private static void emitNullCheck(ProcessContext ctx, AbstractInsnNode instruction, String label) {
        String array = ctx.push();
        ctx.insertExceptionCheck(instruction, true);
        ctx.fmt("if (%s == NULL) goto %s;\n", array, label);
    }

    private static void emitHotspotBoundsCheck(ProcessContext ctx, String arrayVar, String indexVar) {
        ctx.fmt("if ((uintptr_t)%s >= (uintptr_t)jvm_array_length(%s)) goto jvm_array_bounds;\n", indexVar, arrayVar);
    }

    private static void emitBoundsCheck(ProcessContext ctx, AbstractInsnNode instruction, String arrayVar, String indexVar) {
        ctx.insertExceptionCheck(instruction, true);
        emitHotspotBoundsCheck(ctx, arrayVar, indexVar);
    }

    private static void emitNegativeArraySizeCheck(ProcessContext ctx, AbstractInsnNode instruction) {
        String size = ctx.push();
        ctx.insertExceptionCheck(instruction, true);
        ctx.fmt("if (%s < 0) goto jvm_negative_array_size;\n", size);
    }

    private static void emitHotspotArrayGet(ProcessContext ctx, char character, String arrayVar, String indexVar, String resultVar, String arrayType, String elementType) {
        String base = hotspotArrayBaseSymbol(character);
        emitHotspotBoundsCheck(ctx, arrayVar, indexVar);
        ctx.fmt("%s %s = ((%s *)((uintptr_t)%s + JVM_ARRAY_DATA_OFFSET))[%s];\n",
                base.equals("jobject") ? elementType : base, resultVar, arrayType, arrayVar, indexVar);
    }

    private static void emitHotspotArraySetNarrow(ProcessContext ctx, char character, String arrayVar, String indexVar, String resultVar, String arrayType, String elementType) {
        String base = hotspotArrayBaseSymbol(character);
        emitHotspotBoundsCheck(ctx, arrayVar, indexVar);
        ctx.fmt("((%s *)((uintptr_t)%s + JVM_ARRAY_DATA_OFFSET))[%s] = (%s)%s;\n",
                arrayType, arrayVar, indexVar, base.equals("jobject") ? elementType : base, resultVar);
    }

    private static void emitHotspotArraySet(ProcessContext ctx, char character, String arrayVar, String indexVar, String resultVar, String arrayType, String elementType) {
        String base = hotspotArrayBaseSymbol(character);
        emitHotspotBoundsCheck(ctx, arrayVar, indexVar);
        ctx.fmt("((%s *)((uintptr_t)%s + JVM_ARRAY_DATA_OFFSET))[%s] = (%s)%s;\n",
                base.equals("jobject") ? elementType : base, arrayVar, indexVar, elementType, resultVar);
    }

    public static void process(ProcessContext ctx, AbstractInsnNode instruction) {
        int opcode = instruction.getOpcode();
        if (opcode >= IALOAD && opcode <= SALOAD) {
            String index = ctx.pop();
            String array = ctx.pop();
            String result = ctx.newVariable();
            char type = opcode == LALOAD ? 'J' : opcode == FALOAD ? 'F' : opcode == DALOAD ? 'D'
                    : opcode == AALOAD ? 'L' : opcode == BALOAD ? 'B' : opcode == CALOAD ? 'C'
                    : opcode == SALOAD ? 'S' : 'I';
            emitNullCheck(ctx, instruction, "jvm_null_pointer");
            emitHotspotArrayGet(ctx, type, array, index, result, ctx.resolveClass("java/lang/Object"), hotspotArrayBaseSymbol(type));
            return;
        }
        if (opcode >= IASTORE && opcode <= SASTORE) {
            String value = ctx.pop();
            String index = ctx.pop();
            String array = ctx.pop();
            char type = opcode == LASTORE ? 'J' : opcode == FASTORE ? 'F' : opcode == DASTORE ? 'D'
                    : opcode == AASTORE ? 'L' : opcode == BASTORE ? 'B' : opcode == CASTORE ? 'C'
                    : opcode == SASTORE ? 'S' : 'I';
            emitNullCheck(ctx, instruction, "jvm_null_pointer");
            if (opcode == BASTORE || opcode == CASTORE || opcode == SASTORE) {
                emitHotspotArraySetNarrow(ctx, type, array, index, value, ctx.resolveClass("java/lang/Object"), hotspotArrayBaseSymbol(type));
            } else {
                emitHotspotArraySet(ctx, type, array, index, value, ctx.resolveClass("java/lang/Object"), hotspotArrayBaseSymbol(type));
            }
            return;
        }
        if (opcode == NEWARRAY || opcode == ANEWARRAY) {
            emitNegativeArraySizeCheck(ctx, instruction);
            return;
        }
        if (opcode == ARRAYLENGTH) {
            String array = ctx.pop();
            ctx.insertExceptionCheck(instruction, true);
            String length = ctx.newVariable();
            ctx.fmt("int64_t %s = jvm_array_length(%s);\n", length, array);
            return;
        }
    }

    public static void doMultiANewArray(ProcessContext ctx, MultiANewArrayInsnNode arrayInsn) {
        int dimensions = arrayInsn.dims;
        String[] sizes = new String[dimensions];
        for (int i = dimensions - 1; i >= 0; i--) {
            emitNegativeArraySizeCheck(ctx, arrayInsn);
            sizes[i] = ctx.pop();
        }
        Type type = Type.getType(arrayInsn.desc);
        String result = ctx.newVariable();
        ctx.fmt("%s = jvm_multi_new_array(\"%s\", %s);\n", result, type.getDescriptor(), String.join(", ", sizes));
    }

    private static void initNative() {
        if (ELEMENT_SUFFIXES == null || ELEMENT_SUFFIXES.length == 0) {
            throw new IllegalStateException("array element suffixes missing");
        }
    }
}
