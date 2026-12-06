package me.jumanji144.jvmtp.process.transformer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LineNumberNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

public class ConstructorTransformer {
    private ConstructorTransformer() {
    }

    public static void transform(ClassNode classNode) {
        transform(classNode, null, false, false);
    }

    public static void transform(ClassNode classNode, Collection<MethodNode> classes) {
        transform(classNode, classes, false, false);
    }

    public static void transform(ClassNode classNode, Collection<MethodNode> classes, boolean flag, boolean flag2) {
        if (classNode == null || classNode.methods == null) {
            return;
        }
        List<MethodNode> original = new ArrayList<>(classNode.methods);
        int extractedCount = 0;
        for (MethodNode method : original) {
            if ("<init>".equals(method.name)) {
                if (!flag && isBareDelegation(method)) {
                    continue;
                }
                AbstractInsnNode delegation = findDelegationCall(method);
                if (delegation == null) {
                    continue;
                }
                String generatedName = "init$body$" + extractedCount;
                MethodNode body = extractInitBody(classNode, method, generatedName);
                if (body == null) {
                    continue;
                }
                if (classes != null) {
                    classes.add(body);
                }
                extractedCount++;
            } else if ("<clinit>".equals(method.name) && flag2) {
                MethodNode body = extractClinitBody(classNode, method);
                if (body != null && classes != null) {
                    classes.add(body);
                }
            }
        }
    }

    private static boolean isBareDelegation(MethodNode methodNode) {
        if (methodNode == null || methodNode.instructions == null) {
            return false;
        }
        AbstractInsnNode delegation = findDelegationCall(methodNode);
        if (delegation == null) {
            return false;
        }
        AbstractInsnNode cursor = methodNode.instructions.getFirst();
        while (cursor != null && cursor != delegation) {
            int opcode = cursor.getOpcode();
            if (opcode == Opcodes.ALOAD || opcode == Opcodes.ILOAD || opcode == Opcodes.LLOAD
                    || opcode == Opcodes.FLOAD || opcode == Opcodes.DLOAD
                    || opcode == Opcodes.CHECKCAST || isTrailingNoop(cursor)) {
                cursor = cursor.getNext();
                continue;
            }
            return false;
        }
        return isOnlyReturn(delegation.getNext());
    }

    private static AbstractInsnNode findDelegationCall(MethodNode methodNode) {
        if (methodNode == null || methodNode.instructions == null) {
            return null;
        }
        for (AbstractInsnNode instruction = methodNode.instructions.getFirst();
             instruction != null;
             instruction = instruction.getNext()) {
            if (instruction instanceof MethodInsnNode) {
                MethodInsnNode call = (MethodInsnNode) instruction;
                if (call.getOpcode() == Opcodes.INVOKESPECIAL && "<init>".equals(call.name)) {
                    return call;
                }
            }
        }
        return null;
    }

    private static boolean isOnlyReturn(AbstractInsnNode instruction) {
        if (instruction == null) {
            return false;
        }
        boolean seenReturn = false;
        for (AbstractInsnNode cursor = instruction; cursor != null; cursor = cursor.getNext()) {
            int opcode = cursor.getOpcode();
            if (opcode >= 0) {
                if (opcode == Opcodes.RETURN || opcode == Opcodes.IRETURN || opcode == Opcodes.LRETURN
                        || opcode == Opcodes.FRETURN || opcode == Opcodes.DRETURN
                        || opcode == Opcodes.ARETURN) {
                    seenReturn = true;
                } else if (opcode != Opcodes.NOP) {
                    return false;
                }
            }
        }
        return seenReturn;
    }

    private static boolean isTrailingNoop(AbstractInsnNode instruction) {
        if (instruction == null) {
            return true;
        }
        for (AbstractInsnNode cursor = instruction; cursor != null; cursor = cursor.getNext()) {
            int opcode = cursor.getOpcode();
            if (opcode < 0) {
                if (cursor instanceof LabelNode || cursor instanceof LineNumberNode) {
                    continue;
                }
                return false;
            }
            if (opcode != Opcodes.NOP) {
                return false;
            }
        }
        return true;
    }

    private static MethodNode extractInitBody(ClassNode classNode, MethodNode methodNode, String outputDir) {
        AbstractInsnNode delegation = findDelegationCall(methodNode);
        if (delegation == null) {
            return null;
        }
        AbstractInsnNode firstBodyInstruction = delegation.getNext();
        if (firstBodyInstruction == null || isOnlyReturn(firstBodyInstruction)) {
            return null;
        }
        Map<LabelNode, LabelNode> labels = labelMap(methodNode);
        MethodNode extracted = new MethodNode(Opcodes.ASM9, Opcodes.ACC_PRIVATE, outputDir, "()V", null, null);
        extracted.maxLocals = methodNode.maxLocals;
        for (AbstractInsnNode cursor = firstBodyInstruction; cursor != null; cursor = cursor.getNext()) {
            extracted.instructions.add(cursor.clone(labels));
        }
        extracted.maxStack = methodNode.maxStack;

        AbstractInsnNode removeCursor = delegation.getNext();
        while (removeCursor != null) {
            AbstractInsnNode next = removeCursor.getNext();
            methodNode.instructions.remove(removeCursor);
            removeCursor = next;
        }
        methodNode.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        methodNode.instructions.add(new MethodInsnNode(
                Opcodes.INVOKEVIRTUAL, classNode.name, outputDir, "()V", false));
        methodNode.instructions.add(new InsnNode(Opcodes.RETURN));

        classNode.methods.add(extracted);
        return extracted;
    }

    private static MethodNode extractClinitBody(ClassNode classNode, MethodNode methodNode) {
        if (methodNode == null || methodNode.instructions == null
                || methodNode.instructions.getFirst() == null) {
            return null;
        }
        Map<LabelNode, LabelNode> labels = labelMap(methodNode);
        MethodNode extracted = new MethodNode(
                Opcodes.ASM9, Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, "clinit$body", "()V", null, null);
        extracted.maxLocals = methodNode.maxLocals;
        extracted.maxStack = methodNode.maxStack;
        for (AbstractInsnNode cursor = methodNode.instructions.getFirst(); cursor != null; cursor = cursor.getNext()) {
            extracted.instructions.add(cursor.clone(labels));
        }
        classNode.methods.add(extracted);

        methodNode.instructions.clear();
        methodNode.instructions.add(new MethodInsnNode(
                Opcodes.INVOKESTATIC, classNode.name, "clinit$body", "()V", false));
        methodNode.instructions.add(new InsnNode(Opcodes.RETURN));
        return extracted;
    }

    private static Map<LabelNode, LabelNode> labelMap(MethodNode methodNode) {
        Map<LabelNode, LabelNode> labels = new HashMap<>();
        for (AbstractInsnNode cursor = methodNode.instructions.getFirst(); cursor != null; cursor = cursor.getNext()) {
            if (cursor instanceof LabelNode) {
                labels.put((LabelNode) cursor, new LabelNode());
            }
        }
        return labels;
    }
}
