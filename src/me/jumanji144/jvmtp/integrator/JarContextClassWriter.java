package me.jumanji144.jvmtp.integrator;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

public class JarContextClassWriter
extends ClassWriter {
    private final Map<String, ClassNode> classMap;

    public JarContextClassWriter(int index, Set<ClassNode> knownClasses) {
        super(index);
        this.classMap = new ConcurrentHashMap<String, ClassNode>();
        for (ClassNode classNode : knownClasses) {
            this.classMap.put(classNode.name, classNode);
        }
    }

    public JarContextClassWriter(int index, Map<String, ClassNode> knownClasses) {
        super(index);
        this.classMap = knownClasses;
    }

    protected String getCommonSuperClass(String type1, String type2) {
        if (this.isAssignableFrom(type1, type2)) {
            return type1;
        }
        if (this.isAssignableFrom(type2, type1)) {
            return type2;
        }
        if (this.isInterface(type1) || this.isInterface(type2)) {
            return "java/lang/Object";
        }
        String type = type1;
        do {
            type = this.getSuperName(type);
            if (type == null) {
                return "java/lang/Object";
            }
        } while (!this.isAssignableFrom(type, type2));
        return type;
    }

    private boolean isAssignableFrom(String parentType, String childType) {
        if (parentType == null || childType == null) {
            return false;
        }
        if (parentType.equals(childType)) {
            return true;
        }
        ClassNode child = this.classMap.get(childType);
        if (child == null) {
            return false;
        }
        if (this.isAssignableFrom(parentType, child.superName)) {
            return true;
        }
        if (child.interfaces != null) {
            for (String iface : child.interfaces) {
                if (this.isAssignableFrom(parentType, iface)) {
                    return true;
                }
            }
        }
        return false;
    }

    private String getSuperName(String typeName) {
        ClassNode node = this.classMap.get(typeName);
        return node == null ? null : node.superName;
    }

    private boolean isInterface(String typeName) {
        ClassNode node = this.classMap.get(typeName);
        return node != null && (node.access & Opcodes.ACC_INTERFACE) != 0;
    }
}
