package me.jumanji144.jvmtp.process.transformer;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import me.jumanji144.jvmtp.config.NamingScheme;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InnerClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.LocalVariableNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.MultiANewArrayInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;

public class RenameTransformer {
    private static final Set<String> RESERVED = Set.of(
        "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char",
        "class", "const", "continue", "default", "do", "double", "else", "enum",
        "extends", "final", "finally", "float", "for", "goto", "if", "implements",
        "import", "instanceof", "int", "interface", "long", "nativ" + "e", "new", "package",
        "private", "protected", "public", "return", "short", "static", "strictfp",
        "super", "switch", "synchronized", "this", "throw", "throws", "transient",
        "try", "void", "volatile", "while", "true", "false", "null",
        "_", "record", "sealed", "permits", "yield", "var"
    );

    private RenameTransformer() {
    }

    public static void transform(ClassNode classNode, NamingScheme.Parsed classScheme, NamingScheme.Parsed methodScheme) {
        if (classNode == null || classScheme == null || methodScheme == null) {
            return;
        }
        Map<String, String> classMap = new LinkedHashMap<>();
        String oldClassName = classNode.name;
        String newClassName = renameType(oldClassName, classScheme);
        classMap.put(oldClassName, newClassName);
        classNode.name = newClassName;
        classNode.superName = remap(classNode.superName, classMap);
        if (classNode.interfaces != null) {
            for (int i = 0; i < classNode.interfaces.size(); i++) {
                classNode.interfaces.set(i, remap(classNode.interfaces.get(i), classMap));
            }
        }
        classNode.signature = remap(classNode.signature, classMap);
        if (classNode.innerClasses != null) {
            for (InnerClassNode inner : classNode.innerClasses) {
                inner.name = remap(inner.name, classMap);
                inner.outerName = remap(inner.outerName, classMap);
                inner.innerName = remap(inner.innerName, classMap);
            }
        }

        Set<String> fieldNames = new LinkedHashSet<>();
        for (FieldNode field : classNode.fields) {
            fieldNames.add(field.name);
        }
        Set<String> methodNames = new LinkedHashSet<>();
        for (MethodNode method : classNode.methods) {
            methodNames.add(method.name);
            methodNames.add(method.name + method.desc);
        }

        int fieldIndex = 0;
        for (FieldNode field : classNode.fields) {
            fieldNames.remove(field.name);
            String candidate = methodScheme.generate(field.name, fieldIndex++);
            if (candidate == null || candidate.isEmpty() || candidate.equals(field.name)) {
                candidate = field.name;
            }
            field.name = resolveCollision(candidate, String.join(",", fieldNames), RESERVED);
            fieldNames.add(field.name);
            field.desc = remap(field.desc, classMap);
            field.signature = remap(field.signature, classMap);
        }

        int methodIndex = 0;
        for (MethodNode method : classNode.methods) {
            if ("<init>".equals(method.name) || "<clinit>".equals(method.name)) {
                continue;
            }
            methodNames.remove(method.name);
            String candidate = methodScheme.generate(method.name, methodIndex++);
            if (candidate == null || candidate.isEmpty() || candidate.equals(method.name)) {
                candidate = method.name;
            }
            candidate = sanitize(candidate);
            method.name = resolveCollision(candidate, String.join(",", methodNames), RESERVED);
            methodNames.add(method.name);
            method.desc = remap(method.desc, classMap);
            method.signature = remap(method.signature, classMap);
        }

        for (FieldNode field : classNode.fields) {
            field.desc = remap(field.desc, classMap);
        }
        for (MethodNode method : classNode.methods) {
            method.desc = remap(method.desc, classMap);
            method.signature = remap(method.signature, classMap);
            if (method.instructions == null) {
                continue;
            }
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof FieldInsnNode) {
                    FieldInsnNode node = (FieldInsnNode) insn;
                    node.owner = remap(node.owner, classMap);
                    node.desc = remap(node.desc, classMap);
                } else if (insn instanceof MethodInsnNode) {
                    MethodInsnNode node = (MethodInsnNode) insn;
                    node.owner = remap(node.owner, classMap);
                    node.desc = remap(node.desc, classMap);
                } else if (insn instanceof TypeInsnNode) {
                    TypeInsnNode node = (TypeInsnNode) insn;
                    node.desc = remap(node.desc, classMap);
                } else if (insn instanceof MultiANewArrayInsnNode) {
                    MultiANewArrayInsnNode node = (MultiANewArrayInsnNode) insn;
                    node.desc = remap(node.desc, classMap);
                } else if (insn instanceof InvokeDynamicInsnNode) {
                    InvokeDynamicInsnNode node = (InvokeDynamicInsnNode) insn;
                    node.desc = remap(node.desc, classMap);
                    node.bsm = remapHandle(node.bsm, classMap);
                    for (int i = 0; i < node.bsmArgs.length; i++) {
                        node.bsmArgs[i] = remapConstant(node.bsmArgs[i], classMap);
                    }
                } else if (insn instanceof LdcInsnNode) {
                    LdcInsnNode node = (LdcInsnNode) insn;
                    node.cst = remapConstant(node.cst, classMap);
                }
            }
            if (method.localVariables != null) {
                for (LocalVariableNode local : method.localVariables) {
                    local.desc = remap(local.desc, classMap);
                    local.signature = remap(local.signature, classMap);
                }
            }
        }
    }

    private static String renameType(String internalName, NamingScheme.Parsed scheme) {
        if (internalName == null) {
            return null;
        }
        int slash = internalName.lastIndexOf('/');
        String simple = slash >= 0 ? internalName.substring(slash + 1) : internalName;
        String generated = scheme.generate(simple);
        if (generated == null || generated.isEmpty()) {
            generated = simple;
        }
        generated = sanitize(generated);
        return slash >= 0 ? internalName.substring(0, slash + 1) + generated : generated;
    }

    private static String sanitize(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        StringBuilder builder = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            boolean valid = i == 0 ? Character.isJavaIdentifierStart(c) : Character.isJavaIdentifierPart(c);
            builder.append(valid ? c : '_');
        }
        return builder.toString();
    }

    private static String remap(String value, Map<String, String> map) {
        if (value == null || map.isEmpty()) {
            return value;
        }
        String result = value;
        for (Map.Entry<String, String> entry : map.entrySet()) {
            result = result.replace(entry.getKey(), entry.getValue());
        }
        return result;
    }

    private static Handle remapHandle(Handle handle, Map<String, String> map) {
        if (handle == null) {
            return null;
        }
        return new Handle(
            handle.getTag(),
            remap(handle.getOwner(), map),
            handle.getName(),
            remap(handle.getDesc(), map),
            handle.isInterface()
        );
    }

    private static Object remapConstant(Object constant, Map<String, String> map) {
        if (constant instanceof Type) {
            Type type = (Type) constant;
            return Type.getType(remap(type.getDescriptor(), map));
        }
        if (constant instanceof Handle) {
            return remapHandle((Handle) constant, map);
        }
        return constant;
    }

    private static String resolveCollision(String candidate, String used, Set<String> reserved) {
        String base = candidate == null || candidate.isEmpty() ? "a" : candidate;
        Set<String> taken = new LinkedHashSet<>();
        if (used != null && !used.isEmpty()) {
            String[] parts = used.split("[;,]");
            for (String part : parts) {
                String trimmed = part.trim();
                if (!trimmed.isEmpty()) {
                    taken.add(trimmed);
                }
            }
        }
        if (reserved != null) {
            taken.addAll(reserved);
        }
        if (!taken.contains(base)) {
            return base;
        }
        int suffix = 1;
        while (true) {
            String next = base + "_" + suffix++;
            if (!taken.contains(next)) {
                return next;
            }
        }
    }
}
