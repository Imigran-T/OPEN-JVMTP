package me.jumanji144.jvmtp.process.codegen.insn;

import java.util.LinkedHashSet;
import java.util.Set;
import me.jumanji144.jvmtp.process.codegen.ProcessContext;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;

public class ObjectProcessor
implements Opcodes {
    private static final Set<String> HOTSPOT_CAST_TYPES = new LinkedHashSet<String>();

    static {
        HOTSPOT_CAST_TYPES.add("java/lang/Object");
        HOTSPOT_CAST_TYPES.add("java/lang/String");
        HOTSPOT_CAST_TYPES.add("java/lang/Class");
        HOTSPOT_CAST_TYPES.add("java/lang/Number");
        HOTSPOT_CAST_TYPES.add("java/lang/Integer");
        HOTSPOT_CAST_TYPES.add("java/lang/Long");
        HOTSPOT_CAST_TYPES.add("java/lang/Double");
        HOTSPOT_CAST_TYPES.add("java/lang/Float");
        HOTSPOT_CAST_TYPES.add("java/lang/Boolean");
        HOTSPOT_CAST_TYPES.add("java/lang/Character");
        HOTSPOT_CAST_TYPES.add("java/lang/Byte");
        HOTSPOT_CAST_TYPES.add("java/lang/Short");
        HOTSPOT_CAST_TYPES.add("java/lang/Throwable");
        HOTSPOT_CAST_TYPES.add("java/lang/Exception");
        HOTSPOT_CAST_TYPES.add("java/lang/RuntimeException");
        HOTSPOT_CAST_TYPES.add("java/lang/Error");
        HOTSPOT_CAST_TYPES.add("java/lang/Thread");
        HOTSPOT_CAST_TYPES.add("java/lang/ClassLoader");
    }

    private ObjectProcessor() {
    }

    public static void process(ProcessContext ctx, AbstractInsnNode instruction) {
        int opcode = instruction.getOpcode();
        if (opcode == GETFIELD || opcode == GETSTATIC) {
            emitGetField(ctx, (FieldInsnNode) instruction, opcode == GETSTATIC);
            return;
        }
        if (opcode == PUTFIELD || opcode == PUTSTATIC) {
            emitPutField(ctx, (FieldInsnNode) instruction, opcode == PUTSTATIC, false);
            return;
        }
    }

    private static void emitHotspotGetField(ProcessContext ctx, FieldInsnNode fieldInsn, boolean flag, String fieldOffsetVar) {
        String fieldType = ctx.resolveClass(internalNameOf(fieldInsn.desc));
        String result = ctx.push();
        ctx.insertExceptionCheck(fieldInsn, false);
        if (flag) {
            ctx.fmt("%s %s = jvm_get_static_field_offset(%s, %s);\n", fieldType, result, fieldOffsetVar, ctx.jni("GetStaticFieldID"));
        } else {
            String object = ctx.pop();
            ctx.fmt("%s %s = jvm_get_object_field_offset(%s, %s, %s);\n", fieldType, result, object, fieldOffsetVar, ctx.jni("GetFieldID"));
        }
    }

    private static void emitGetField(ProcessContext ctx, FieldInsnNode fieldInsn, boolean flag) {
        String fieldId = ctx.resolveFieldId(fieldInsn.owner, fieldInsn.name, fieldInsn.desc,
                fieldInsn.owner + "." + fieldInsn.name, flag, fieldInsn);
        String fieldType = ctx.resolveClass(internalNameOf(fieldInsn.desc));
        String result = ctx.push();
        ctx.insertExceptionCheck(fieldInsn, false);
        if (flag) {
            ctx.fmt("%s %s = %s(jvm_static_field(%s));\n", fieldType, result, ctx.jni("GetObjectField"), fieldId);
        } else {
            String object = ctx.pop();
            ctx.fmt("%s %s = %s(%s, %s);\n", fieldType, result, ctx.jni("GetObjectField"), object, fieldId);
        }
    }

    private static void emitGetFieldFromRef(ProcessContext ctx, FieldInsnNode fieldInsn, String fieldVar) {
        String fieldId = ctx.resolveFieldId(fieldInsn.owner, fieldInsn.name, fieldInsn.desc,
                fieldInsn.owner + "." + fieldInsn.name, false, fieldInsn);
        String fieldType = ctx.resolveClass(internalNameOf(fieldInsn.desc));
        String result = ctx.push();
        ctx.insertExceptionCheck(fieldInsn, false);
        ctx.fmt("%s %s = %s(%s, %s);\n", fieldType, result, ctx.jni("GetObjectField"), fieldVar, fieldId);
    }

    private static void emitHotspotPutField(ProcessContext ctx, FieldInsnNode fieldInsn, boolean flag, String ownerVar, String fieldVar, String fieldOffsetVar, String valueVar) {
        String fieldType = ctx.resolveClass(internalNameOf(fieldInsn.desc));
        ctx.insertExceptionCheck(fieldInsn, false);
        if (flag) {
            ctx.fmt("jvm_put_static_field_offset(%s, %s, %s, %s, %s);\n", ownerVar, fieldVar, fieldOffsetVar, valueVar, fieldType);
        } else {
            ctx.fmt("jvm_put_object_field_offset(%s, %s, %s, %s, %s);\n", ownerVar, fieldVar, fieldOffsetVar, valueVar, fieldType);
        }
    }

    private static void emitHotspotPutRefField(ProcessContext ctx, boolean flag, String ownerVar, String fieldVar, String fieldOffsetVar, String valueVar) {
        if (flag) {
            ctx.fmt("jvm_put_static_ref_field_offset(%s, %s, %s, %s);\n", ownerVar, fieldVar, fieldOffsetVar, valueVar);
        } else {
            ctx.fmt("jvm_put_object_ref_field_offset(%s, %s, %s, %s);\n", ownerVar, fieldVar, fieldOffsetVar, valueVar);
        }
    }

    private static boolean useHotspotCast(String typeName) {
        if (typeName == null || typeName.isEmpty()) {
            return false;
        }
        if (HOTSPOT_CAST_TYPES.contains(typeName)) {
            return true;
        }
        if (typeName.charAt(0) == '[') {
            return false;
        }
        return typeName.startsWith("java/") || typeName.startsWith("sun/") || typeName.startsWith("jdk/");
    }

    private static String hotspotCastMatchExpr(ProcessContext ctx, String expr) {
        String objectClass = ctx.resolveClass("java/lang/Object");
        return "jvm_hotspot_cast(" + expr + ", " + objectClass + ")";
    }

    private static void emitPutField(ProcessContext ctx, FieldInsnNode fieldInsn, boolean flag, boolean flag2) {
        String value = ctx.pop();
        String fieldId = ctx.resolveFieldId(fieldInsn.owner, fieldInsn.name, fieldInsn.desc,
                fieldInsn.owner + "." + fieldInsn.name, flag, fieldInsn);
        if (flag) {
            ctx.insertExceptionCheck(fieldInsn, false);
            ctx.fmt("%s(jvm_static_field(%s), %s);\n", ctx.jni("SetObjectField"), fieldId, value);
            return;
        }
        String object = ctx.pop();
        ctx.insertExceptionCheck(fieldInsn, false);
        if (flag2 && useHotspotCast(fieldInsn.owner)) {
            String cast = hotspotCastMatchExpr(ctx, object);
            ctx.fmt("%s(%s, %s, %s);\n", ctx.jni("SetObjectField"), cast, fieldId, value);
        } else {
            ctx.fmt("%s(%s, %s, %s);\n", ctx.jni("SetObjectField"), object, fieldId, value);
        }
    }

    private static String internalNameOf(String descriptor) {
        if (descriptor == null || descriptor.isEmpty()) {
            return "java/lang/Object";
        }
        int start = descriptor.indexOf('L');
        if (start >= 0) {
            int end = descriptor.indexOf(';', start);
            if (end > start) {
                return descriptor.substring(start + 1, end);
            }
        }
        return "java/lang/Object";
    }
}
