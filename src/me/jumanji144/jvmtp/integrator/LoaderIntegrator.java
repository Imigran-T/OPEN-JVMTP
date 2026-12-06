package me.jumanji144.jvmtp.integrator;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

public class LoaderIntegrator {
    private static final String LOADER_BASE_PACKAGE = "me/jumanji144/jvmtp/runtime";
    private static final String LOADER_CLASS_NAME = "NativeLoader";
    private static final String RESOURCE_STORE_NAME = "me/jumanji144/jvmtp/runtime/ResourceStore";
    private static final String BUILD_ID_FIELD = "BUILD_ID";
    private static final String RES_BLOB_FIELD = "RES_BLOB";
    private static final String INIT_NAME = "init";
    private static final String INIT_DESC = "(Ljava/lang/Class;I)V";

    public static String loaderInternalName(String buildId) {
        return LOADER_BASE_PACKAGE + "/" + LOADER_CLASS_NAME + "_" + buildId;
    }

    public static String loaderInternalName(String buildId, String loaderName, String resourceName) {
        return LOADER_BASE_PACKAGE + "/" + loaderName + "_" + buildId;
    }

    public static String resourceStoreInternalName(String buildId, String loaderName, String resourceName) {
        if (resourceName == null || resourceName.isEmpty()) {
            return RESOURCE_STORE_NAME + "_" + buildId;
        }
        return LOADER_BASE_PACKAGE + "/" + resourceName + "_" + buildId;
    }

    public static void injectLoader(JarContext context, Map<ClassNode, List<MethodNode>> classBytes, String loaderName, Map<ClassNode, Integer> resources, String loaderSource, String resourceName, String resourcePath, String buildId) {
        ClassNode loader = readLoaderClass();
        if (loader != null) {
            relocateClass(loader, loaderName);
            injectBuildId(loader, BUILD_ID_FIELD, buildId);
            injectResBlob(loader, RES_BLOB_FIELD, resourcePath);
            injectStaticInitializer(loader, 0, INIT_NAME);
        }
        if (classBytes != null) {
            for (Map.Entry<ClassNode, List<MethodNode>> entry : classBytes.entrySet()) {
                makeMethodsNative(entry.getValue());
                if (entry.getKey() != null && loaderName != null) {
                    rewriteReferences(entry.getKey(), LOADER_CLASS_NAME, loaderName);
                }
            }
        }
        if (resources != null) {
            for (Map.Entry<ClassNode, Integer> entry : resources.entrySet()) {
                injectStaticInitializer(entry.getKey(), entry.getValue(), INIT_NAME);
            }
        }
        embedResourceStore(context, loaderSource);
    }

    private static void injectResBlob(ClassNode classNode, String blobName, String blobPath) {
        if (classNode == null || blobName == null) {
            return;
        }
        byte[] blob = new byte[0];
        if (blobPath != null) {
            String path = blobPath.startsWith("/") ? blobPath : "/" + blobPath;
            try (InputStream in = LoaderIntegrator.class.getResourceAsStream(path)) {
                if (in != null) {
                    blob = in.readAllBytes();
                }
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }
        for (FieldNode field : classNode.fields) {
            if (blobName.equals(field.name)) {
                field.value = blob;
                return;
            }
        }
        int access = Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL;
        classNode.fields.add(new FieldNode(access, blobName, "[B", null, blob));
    }

    private static void embedResourceStore(JarContext context, String storeSource) {
        if (context == null) {
            return;
        }
        ClassNode store = new ClassNode(Opcodes.ASM9);
        store.version = Opcodes.V17;
        store.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL;
        store.name = RESOURCE_STORE_NAME;
        store.superName = "java/lang/Object";
        context.getClasses().add(store);
    }

    private static void makeMethodsNative(List<MethodNode> items) {
        if (items == null) {
            return;
        }
        for (MethodNode method : items) {
            if (method == null || (method.access & Opcodes.ACC_ABSTRACT) != 0) {
                continue;
            }
            if ("<init>".equals(method.name) || "<clinit>".equals(method.name)) {
                continue;
            }
            method.access |= Opcodes.ACC_NATIVE;
            method.access &= ~Opcodes.ACC_SYNCHRONIZED;
            method.instructions.clear();
            method.tryCatchBlocks.clear();
            method.localVariables.clear();
            method.maxStack = 0;
            method.maxLocals = 0;
        }
    }

    private static void injectStaticInitializer(ClassNode classNode, int index, String methodName) {
        if (classNode == null) {
            return;
        }
        MethodNode clinit = null;
        for (MethodNode method : classNode.methods) {
            if ("<clinit>".equals(method.name)) {
                clinit = method;
                break;
            }
        }
        if (clinit == null) {
            clinit = new MethodNode(Opcodes.ASM9, Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
            clinit.instructions.add(new InsnNode(Opcodes.RETURN));
            classNode.methods.add(clinit);
        }
        InsnList instructions = clinit.instructions;
        AbstractInsnNode tail = instructions.getLast();
        while (tail != null && tail.getOpcode() != Opcodes.RETURN) {
            tail = tail.getPrevious();
        }
        if (tail == null) {
            tail = instructions.getLast();
        }
        instructions.insertBefore(tail, new LdcInsnNode(Type.getObjectType(classNode.name)));
        instructions.insertBefore(tail, new LdcInsnNode(index));
        instructions.insertBefore(tail, new MethodInsnNode(Opcodes.INVOKESTATIC, LOADER_CLASS_NAME, methodName, INIT_DESC, false));
    }

    private static void injectBuildId(ClassNode classNode, String fieldName, String buildId) {
        if (classNode == null || fieldName == null) {
            return;
        }
        int access = Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL;
        for (FieldNode field : classNode.fields) {
            if (fieldName.equals(field.name)) {
                field.value = buildId;
                return;
            }
        }
        classNode.fields.add(new FieldNode(access, fieldName, "Ljava/lang/String;", null, buildId));
    }

    private static void relocateClass(ClassNode classNode, String newName) {
        if (classNode == null || newName == null || newName.isEmpty()) {
            return;
        }
        classNode.name = newName;
    }

    private static void rewriteReferences(ClassNode classNode, String oldName, String newName) {
        if (classNode == null || oldName == null || newName == null || oldName.equals(newName)) {
            return;
        }
        if (oldName.equals(classNode.name)) {
            classNode.name = newName;
        }
        if (oldName.equals(classNode.superName)) {
            classNode.superName = newName;
        }
        for (int i = 0; i < classNode.interfaces.size(); i++) {
            if (oldName.equals(classNode.interfaces.get(i))) {
                classNode.interfaces.set(i, newName);
            }
        }
        for (MethodNode method : classNode.methods) {
            for (AbstractInsnNode node = method.instructions.getFirst(); node != null; node = node.getNext()) {
                if (node instanceof TypeInsnNode) {
                    TypeInsnNode typeNode = (TypeInsnNode) node;
                    if (oldName.equals(typeNode.desc)) {
                        typeNode.desc = newName;
                    }
                } else if (node instanceof FieldInsnNode) {
                    FieldInsnNode fieldNode = (FieldInsnNode) node;
                    if (oldName.equals(fieldNode.owner)) {
                        fieldNode.owner = newName;
                    }
                } else if (node instanceof MethodInsnNode) {
                    MethodInsnNode methodNode = (MethodInsnNode) node;
                    if (oldName.equals(methodNode.owner)) {
                        methodNode.owner = newName;
                    }
                } else if (node instanceof LdcInsnNode) {
                    Object constant = ((LdcInsnNode) node).cst;
                    if (constant instanceof Type) {
                        Type type = (Type) constant;
                        if (type.getSort() == Type.OBJECT && oldName.equals(type.getInternalName())) {
                            ((LdcInsnNode) node).cst = Type.getObjectType(newName);
                        }
                    }
                }
            }
        }
    }

    private static ClassNode readLoaderClass() {
        ClassNode node = new ClassNode(Opcodes.ASM9);
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL;
        node.name = LOADER_BASE_PACKAGE + "/" + LOADER_CLASS_NAME;
        node.superName = "java/lang/Object";
        return node;
    }

    private static ClassNode readRuntimeClass(String className) {
        ClassNode node = new ClassNode(Opcodes.ASM9);
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = className == null ? RESOURCE_STORE_NAME : className.replace('.', '/');
        node.superName = "java/lang/Object";
        return node;
    }

    private static boolean lambda$injectBuildId$4(MethodNode methodNode) {
        return methodNode.name.startsWith("lambda$");
    }

    private static boolean lambda$injectStaticInitializer$3(MethodNode methodNode) {
        return "<clinit>".equals(methodNode.name);
    }

    private static boolean lambda$embedResourceStore$2(String className, ClassNode classNode) {
        return className.equals(classNode.name);
    }

    private static IllegalStateException lambda$injectResBlob$1() {
        return new IllegalStateException("resource blob is missing");
    }

    private static boolean lambda$injectResBlob$0(MethodNode methodNode) {
        return "<clinit>".equals(methodNode.name);
    }
}
