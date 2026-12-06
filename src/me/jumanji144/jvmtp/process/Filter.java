package me.jumanji144.jvmtp.process;

import java.util.ArrayList;
import java.util.List;
import me.jumanji144.jvmtp.config.Configuration;
import me.jumanji144.jvmtp.integrator.JarContext;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

public class Filter {
    private static final String RUNTIME_BOOTSTRAP_PACKAGE = "me/jumanji144/jvmtp/runtime/";

    public static boolean shouldCompileClass(ClassNode classNode, String className, String annotationDesc) {
        if (classNode == null) {
            return false;
        }
        if (className != null && className.startsWith(RUNTIME_BOOTSTRAP_PACKAGE)) {
            return false;
        }
        if (checkAnnotations(className, annotationDesc, classNode.visibleAnnotations, classNode.invisibleAnnotations)) {
            return true;
        }
        return anyMethodAnnotated(classNode, annotationDesc);
    }

    public static boolean shouldCompileMethod(MethodNode methodNode, String methodName, String annotationDesc) {
        if (methodNode == null) {
            return false;
        }
        if (methodName != null && methodNode.name != null && !methodName.equals(methodNode.name)) {
            return false;
        }
        return checkAnnotations(methodNode.name, annotationDesc, methodNode.visibleAnnotations, methodNode.invisibleAnnotations);
    }

    private static boolean anyMethodAnnotated(ClassNode classNode, String annotationDesc) {
        if (classNode == null || classNode.methods == null) {
            return false;
        }
        for (MethodNode methodNode : classNode.methods) {
            if (hasAnnotation(annotationDesc, methodNode.visibleAnnotations, methodNode.invisibleAnnotations)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasAnnotation(String annotationDesc, List<AnnotationNode> items, List<AnnotationNode> items2) {
        return matchesAny(items, annotationDesc) || matchesAny(items2, annotationDesc);
    }

    private static boolean matchesAny(List<AnnotationNode> items, String value) {
        if (items == null || value == null) {
            return false;
        }
        for (AnnotationNode annotation : items) {
            if (annotation != null && value.equals(annotation.desc)) {
                return true;
            }
        }
        return false;
    }

    private static boolean checkAnnotations(String ownerName, String annotationDesc, List<AnnotationNode> items, List<AnnotationNode> items2) {
        if (annotationDesc == null) {
            return false;
        }
        if (annotationDesc.equals(ownerName)) {
            return true;
        }
        return hasAnnotation(annotationDesc, items, items2);
    }

    public static List<ClassNode> filter(JarContext context, Configuration config) {
        List<ClassNode> result = new ArrayList<>();
        if (context == null || config == null) {
            return result;
        }
        for (ClassNode classNode : context.getClasses()) {
            if (!lambda$filter$0(classNode) || !lambda$filter$2(config, classNode)) {
                continue;
            }
            if (lambda$filter$1(classNode)) {
                result.add(classNode);
            }
        }
        return result;
    }

    public static List<MethodNode> filter(ClassNode classNode, Configuration config) {
        List<MethodNode> result = new ArrayList<>();
        if (classNode == null || config == null || classNode.methods == null) {
            return result;
        }
        String className = classNode.name == null ? "" : classNode.name;
        for (MethodNode methodNode : classNode.methods) {
            if (lambda$filter$3(className, methodNode) && lambda$filter$4(className, config, methodNode)) {
                result.add(methodNode);
            }
        }
        return result;
    }

    public static void stripNativeAnnotation(JarContext context, Configuration config) {
        if (context == null || config == null || !config.stripNativeAnnotation()) {
            return;
        }
        String annotationDesc = annotationInternalName(config.nativeAnnotation());
        for (ClassNode classNode : context.getClasses()) {
            if (classNode == null) {
                continue;
            }
            if (lambda$stripNativeAnnotation$5(annotationDesc, classNode)) {
                removeAnnotation(classNode.visibleAnnotations, annotationDesc);
                removeAnnotation(classNode.invisibleAnnotations, annotationDesc);
            }
            if (classNode.methods == null) {
                continue;
            }
            for (MethodNode methodNode : classNode.methods) {
                if (methodNode == null) {
                    continue;
                }
                removeAnnotation(methodNode.visibleAnnotations, annotationDesc);
                removeAnnotation(methodNode.invisibleAnnotations, annotationDesc);
                removeParameterAnnotations(methodNode.visibleParameterAnnotations, annotationDesc);
                removeParameterAnnotations(methodNode.invisibleParameterAnnotations, annotationDesc);
            }
        }
    }

    private static String annotationInternalName(String className) {
        if (className == null || className.isEmpty()) {
            return null;
        }
        if (className.startsWith("L") && className.endsWith(";")) {
            return className;
        }
        if (className.startsWith("[")) {
            return className;
        }
        return "L" + className.replace('.', '/') + ";";
    }

    private static <T extends AnnotationNode> void removeAnnotation(List<T> items, String annotationDesc) {
        if (items == null) {
            return;
        }
        items.removeIf(annotation -> lambda$removeAnnotation$6(annotationDesc, annotation));
    }

    private static void removeParameterAnnotations(List<AnnotationNode>[] items, String annotationDesc) {
        if (items == null) {
            return;
        }
        for (List<AnnotationNode> annotations : items) {
            removeAnnotation(annotations, annotationDesc);
        }
    }

    private static boolean lambda$removeAnnotation$6(String annotationDesc, AnnotationNode annotation) {
        return annotation != null && annotation.desc != null && annotation.desc.equals(annotationDesc);
    }

    private static boolean lambda$stripNativeAnnotation$5(String annotationDesc, ClassNode classNode) {
        return classNode != null && hasAnnotation(annotationDesc, classNode.visibleAnnotations, classNode.invisibleAnnotations);
    }

    private static boolean lambda$filter$4(String className, Configuration config, MethodNode methodNode) {
        if (methodNode == null) {
            return false;
        }
        String annotationDesc = annotationInternalName(config.nativeAnnotation());
        boolean annotated = shouldCompileMethod(methodNode, className, annotationDesc);
        boolean include = "include".equalsIgnoreCase(config.direction());
        return annotated == include;
    }

    private static boolean lambda$filter$3(String className, MethodNode methodNode) {
        if (methodNode == null || methodNode.name == null || methodNode.name.isEmpty()) {
            return false;
        }
        String simpleName = className.substring(className.lastIndexOf('/') + 1);
        return !methodNode.name.equals(simpleName) && !methodNode.name.equals("<clinit>");
    }

    private static boolean lambda$filter$2(Configuration config, ClassNode classNode) {
        return classNode != null && classNode.name != null && config.acceptsClass(classNode.name);
    }

    private static boolean lambda$filter$1(ClassNode classNode) {
        if (classNode == null) {
            return false;
        }
        boolean classAnnotated = (classNode.visibleAnnotations != null && !classNode.visibleAnnotations.isEmpty())
                || (classNode.invisibleAnnotations != null && !classNode.invisibleAnnotations.isEmpty());
        if (classAnnotated) {
            return true;
        }
        if (classNode.methods == null) {
            return false;
        }
        for (MethodNode methodNode : classNode.methods) {
            if (methodNode != null
                    && ((methodNode.visibleAnnotations != null && !methodNode.visibleAnnotations.isEmpty())
                    || (methodNode.invisibleAnnotations != null && !methodNode.invisibleAnnotations.isEmpty()))) {
                return true;
            }
        }
        return false;
    }

    private static boolean lambda$filter$0(ClassNode classNode) {
        return classNode != null && classNode.name != null && !classNode.name.startsWith(RUNTIME_BOOTSTRAP_PACKAGE);
    }
}
