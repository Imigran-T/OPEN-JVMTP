package me.jumanji144.jvmtp.process.codegen.insn;

import java.util.Objects;
import me.jumanji144.jvmtp.process.codegen.ProcessContext;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

public class InvocationProcessor
implements Opcodes {
    private InvocationProcessor() {
    }

    public static void process(ProcessContext ctx, AbstractInsnNode instruction) {
        int opcode = instruction.getOpcode();
        if (opcode >= INVOKEVIRTUAL && opcode <= INVOKEINTERFACE) {
            emitMethodCall(ctx, (MethodInsnNode) instruction, opcode);
        } else if (opcode == INVOKEDYNAMIC) {
            emitInvokeDynamic(ctx, (InvokeDynamicInsnNode) instruction);
        }
    }

    private static void emitMethodCall(ProcessContext ctx, MethodInsnNode methodInsn, int index) {
        Intrinsics.Intrinsic intrinsic = Intrinsics.lookup(methodInsn.owner, methodInsn.name, methodInsn.desc);
        if (intrinsic != null) {
            emitIntrinsicCall(ctx, methodInsn, intrinsic);
            return;
        }
        if (emitRedirectCall(ctx, methodInsn, index)) {
            return;
        }
        if (isSignaturePolymorphic(methodInsn)) {
            emitSignaturePolymorphicCall(ctx, methodInsn);
            return;
        }
        Type returnType = Type.getReturnType(methodInsn.desc);
        Type[] argumentTypes = Type.getArgumentTypes(methodInsn.desc);
        emitObfuscatedMethodCall(ctx, methodInsn, returnType, argumentTypes, null,
                methodInsn.owner, methodInsn.name, methodInsn.desc,
                methodInsn.getOpcode() == INVOKESTATIC, methodInsn.itf, null);
    }

    private static void emitObfuscatedMethodCall(ProcessContext ctx, MethodInsnNode methodInsn, Type asmType, Type[] values, String[] values2, String ownerName, String methodName, String descriptor, boolean flag, boolean flag2, String cacheKey) {
        String methodId = ctx.resolveMethodId(ownerName, methodName, descriptor, cacheKey, flag, methodInsn);
        Type[] arguments = values == null ? new Type[0] : values;
        StringBuilder signature = new StringBuilder("(");
        for (Type argument : arguments) {
            signature.append(argument.getDescriptor());
        }
        signature.append(')');
        signature.append(asmType == null ? "V" : asmType.getDescriptor());
        int count = arguments.length;
        String[] slots = new String[count];
        for (int i = 0; i < count; i++) {
            slots[i] = ctx.pop();
        }
        for (int i = 0; i < count; i++) {
            emitBoxArg(ctx, arguments[i].getDescriptor(), i, arguments[i], slots[count - 1 - i]);
        }
        ctx.emitNullCheck(methodInsn, ctx.newVariable());
        ctx.fmt("%s(%s);\n", methodId, joinArguments(slots));
        if (values2 != null) {
            for (String entry : values2) {
                ctx.fmt("%s\n", entry);
            }
        }
        if (flag2) {
            ctx.insertExceptionCheck(methodInsn, true);
        }
    }

    private static String emitCall(ProcessContext context, String owner, String name, String descriptor, JniArg ... args) {
        StringBuilder signature = new StringBuilder("(");
        for (JniArg arg : args) {
            signature.append(arg.jniSuffix());
        }
        signature.append(')');
        signature.append(Type.getReturnType(descriptor).getDescriptor());
        String methodId = context.resolveMethodId(owner, name, descriptor, null, true, null);
        return context.jni(methodId, signature.toString());
    }

    private static boolean isSignaturePolymorphic(MethodInsnNode methodInsn) {
        String owner = methodInsn.owner;
        if (!owner.equals("java/lang/invoke/MethodHandle") && !owner.equals("java/lang/invoke/VarHandle")) {
            return false;
        }
        String name = methodInsn.name;
        return name.equals("invokeExact") || name.equals("invoke") || name.equals("invokeWithArguments")
                || name.equals("get") || name.equals("set") || name.equals("compareAndSet")
                || name.equals("getAndSet") || name.equals("getAndAdd") || name.equals("compareAndExchange")
                || name.equals("getAndAddAcquire") || name.equals("getAndSetRelease");
    }

    private static void emitIntrinsicCall(ProcessContext ctx, MethodInsnNode methodInsn, Intrinsics.Intrinsic intrinsics) {
        Intrinsics.markUsed(intrinsics);
        for (String include : intrinsics.includes()) {
            ctx.fmt("#include %s\n", include);
        }
        int argumentCount = Type.getArgumentTypes(methodInsn.desc).length;
        String[] slots = new String[argumentCount + (intrinsics.needsEnv() ? 1 : 0)];
        int offset = 0;
        if (intrinsics.needsEnv()) {
            slots[0] = "env";
            offset = 1;
        }
        for (int i = argumentCount - 1; i >= 0; i--) {
            slots[offset + i] = ctx.pop();
        }
        if (intrinsics.skipReceiver() && slots.length > offset) {
            slots[offset] = "this";
        }
        String call = intrinsics.cppFunction() + "(" + joinArguments(slots) + ")";
        if (intrinsics.passReceiver()) {
            call = "receiver." + call;
        }
        if (!intrinsics.castReturn().isEmpty()) {
            call = "((" + intrinsics.castReturn() + ") " + call + ")";
        }
        if (intrinsics.remove()) {
            Intrinsics.markUsed(intrinsics);
        }
        String target = ctx.push();
        ctx.fmt("%s = %s;\n", target, call);
    }

    private static boolean emitRedirectCall(ProcessContext ctx, MethodInsnNode methodInsn, int index) {
        Intrinsics.NatifiedRef redirect = Intrinsics.getNatified(methodInsn.owner, methodInsn.name, methodInsn.desc);
        if (redirect == null) {
            return false;
        }
        Type[] argumentTypes = Type.getArgumentTypes(methodInsn.desc);
        String[] slots = new String[argumentTypes.length];
        for (int i = argumentTypes.length - 1; i >= 0; i--) {
            slots[i] = ctx.pop();
        }
        String receiver = redirect.isStatic() ? "" : ctx.pop() + ".";
        ctx.fmt("%s%s(%s);\n", receiver, redirect.name(), joinArguments(slots));
        return true;
    }

    private static void emitSignaturePolymorphicCall(ProcessContext ctx, MethodInsnNode methodInsn) {
        Type[] argumentTypes = Type.getArgumentTypes(methodInsn.desc);
        String[] slots = new String[argumentTypes.length];
        for (int i = argumentTypes.length - 1; i >= 0; i--) {
            slots[i] = ctx.pop();
        }
        String methodId = ctx.resolveMethodId(methodInsn.owner, methodInsn.name, methodInsn.desc, null, true, methodInsn);
        Type returnType = Type.getReturnType(methodInsn.desc);
        String call = methodId + "(" + joinArguments(slots) + ")";
        if (returnType.getSort() != Type.VOID) {
            String target = ctx.push();
            ctx.fmt("%s = %s;\n", target, call);
        } else {
            ctx.fmt("%s;\n", call);
        }
    }

    private static void emitInvokeDynamic(ProcessContext ctx, InvokeDynamicInsnNode invokeDynamicInsn) {
        Object[] bootstrapArguments = invokeDynamicInsn.bsmArgs;
        lambda$emitInvokeDynamic$0(bootstrapArguments, ctx, invokeDynamicInsn.name,
                invokeDynamicInsn.bsm, invokeDynamicInsn, invokeDynamicInsn.desc);
    }

    private static void emitBoxArg(ProcessContext ctx, String typeDescriptor, int index, Type asmType, String argIndex) {
        Type type = asmType == null ? Type.getType(typeDescriptor) : asmType;
        String boxed = boxedName(type);
        if (boxed == null) {
            ctx.fmt("%s\n", argIndex);
            return;
        }
        ctx.fmt("%s(%s)", boxed, argIndex);
    }

    private static void emitUnbox(ProcessContext ctx, String typeDescriptor, Type asmType) {
        Type type = asmType == null ? Type.getType(typeDescriptor) : asmType;
        String value = ctx.pop();
        String unboxed = unboxExpression(type, value);
        String target = ctx.push();
        ctx.fmt("%s = %s;\n", target, unboxed);
    }

    private static void emitBoxedConstant(ProcessContext ctx, String boxedClass, int index, Object constant, String typeDescriptor) {
        String literal = constant == null ? "NULL" : constant.toString();
        ctx.fmt("%s %s_%d = %s;\n", boxedClass, ctx.newVariable(), index, literal);
    }

    private static void lambda$emitInvokeDynamic$0(Object[] values, ProcessContext ctx, String methodName, Handle handle, InvokeDynamicInsnNode invokeDynamicInsn, String descriptor) {
        String methodId = ctx.resolveMethodId(handle.getOwner(), handle.getName(), handle.getDesc(), null, true, invokeDynamicInsn);
        Type[] argumentTypes = Type.getArgumentTypes(descriptor);
        StringBuilder signature = new StringBuilder("(");
        for (Type argument : argumentTypes) {
            signature.append(argument.getDescriptor());
        }
        signature.append(')');
        signature.append(Type.getReturnType(descriptor).getDescriptor());
        ctx.fmt("%s(%s, \"%s\", %s);\n", methodId, methodName, signature, values.length);
    }

    private static String joinArguments(String[] slots) {
        StringBuilder joined = new StringBuilder();
        for (int i = 0; i < slots.length; i++) {
            if (i > 0) {
                joined.append(", ");
            }
            joined.append(slots[i]);
        }
        return joined.toString();
    }

    private static String boxedName(Type type) {
        switch (type.getSort()) {
            case Type.BOOLEAN: return "bool_box";
            case Type.BYTE: return "byte_box";
            case Type.CHAR: return "char_box";
            case Type.SHORT: return "short_box";
            case Type.INT: return "int_box";
            case Type.FLOAT: return "float_box";
            case Type.LONG: return "long_box";
            case Type.DOUBLE: return "double_box";
            default: return null;
        }
    }

    private static String unboxExpression(Type type, String value) {
        switch (type.getSort()) {
            case Type.BOOLEAN: return value + " ? JNI_TRUE : JNI_FALSE";
            case Type.BYTE: return "(jbyte) " + value;
            case Type.CHAR: return "(jchar) " + value;
            case Type.SHORT: return "(jshort) " + value;
            case Type.INT: return "(jint) " + value;
            case Type.FLOAT: return "(jfloat) " + value;
            case Type.LONG: return "(jlong) " + value;
            case Type.DOUBLE: return "(jdouble) " + value;
            default: return value;
        }
    }

    private static final class JniArg {
        private final char suffix;
        private final String jniSuffix;

        private JniArg(char suffixChar, String descriptor) {
            this.suffix = suffixChar;
            this.jniSuffix = descriptor;
        }

        @Override
        public final String toString() {
            return "JniArg[suffix=" + suffix + ", jniSuffix=" + jniSuffix + "]";
        }

        @Override
        public final int hashCode() {
            int result = suffix;
            result = 31 * result + (jniSuffix == null ? 0 : jniSuffix.hashCode());
            return result;
        }

        @Override
        public final boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof JniArg argument)) {
                return false;
            }
            return suffix == argument.suffix && Objects.equals(jniSuffix, argument.jniSuffix);
        }

        public char suffix() {
            return suffix;
        }

        public String jniSuffix() {
            return jniSuffix;
        }

        public String value() {
            return jniSuffix;
        }
    }
}
