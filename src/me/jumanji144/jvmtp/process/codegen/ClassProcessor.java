package me.jumanji144.jvmtp.process.codegen;

import java.util.List;
import java.util.Objects;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

public class ClassProcessor {

    private ClassProcessor() {
    }

    public static ProcessResult process(ClassNode classNode, List<MethodNode> items, Cache cache, String ownerName) {
        return process(classNode, items, cache, ownerName, false, false);
    }

    public static ProcessResult process(ClassNode classNode, List<MethodNode> items, Cache cache, String ownerName, boolean flag) {
        return process(classNode, items, cache, ownerName, flag, false);
    }

    public static ProcessResult process(ClassNode classNode, List<MethodNode> items, Cache cache, String ownerName, boolean flag, boolean flag2) {
        String owner = ownerName != null ? ownerName : (classNode != null ? classNode.name : "");
        StringBuilder source = new StringBuilder();
        StringBuilder header = new StringBuilder();
        appendHeader(header, classNode, owner, flag);
        if (items != null) {
            for (MethodNode method : items) {
                if (shouldProcess(classNode, method)) {
                    String symbol = symbolFor(owner, method.name);
                    source.append("int64_t ").append(symbol)
                          .append("(int64_t ctx) { return ").append(method.name)
                          .append("; }\n");
                    if (flag2) {
                        source.append("extern int64_t ").append(symbol).append("_dispatch;\n");
                    }
                }
            }
        }
        return new ProcessResult(source.toString(), header.toString());
    }

    public static ProcessResult process(ClassNode classNode, List<MethodNode> items, Cache cache) {
        return process(classNode, items, cache, classNode != null ? classNode.name : "", false, false);
    }

    public static String createHeaderFile(ClassNode classNode, List<MethodNode> items) {
        StringBuilder header = new StringBuilder();
        String owner = classNode != null ? classNode.name : "";
        appendHeader(header, classNode, owner, false);
        if (items != null) {
            for (MethodNode method : items) {
                if (shouldProcess(classNode, method)) {
                    header.append("extern int64_t ").append(symbolFor(owner, method.name)).append("(int64_t ctx);\n");
                }
            }
        }
        return header.toString();
    }

    public static boolean shouldProcess(MethodNode methodNode) {
        if (methodNode == null) {
            return false;
        }
        return (methodNode.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) == 0;
    }

    public static boolean shouldProcess(ClassNode classNode, MethodNode methodNode) {
        if (!shouldProcess(methodNode)) {
            return false;
        }
        if (classNode == null) {
            return true;
        }
        if ((classNode.access & Opcodes.ACC_INTERFACE) != 0) {
            return (methodNode.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE)) != 0;
        }
        return true;
    }

    private static void appendHeader(StringBuilder output, ClassNode classNode, String ownerName, boolean flag) {
        if (output == null) {
            return;
        }
        String owner = ownerName != null ? ownerName : (classNode != null ? classNode.name : "");
        output.append("#include \"jvmtp_clean_support.h\"\n");
        output.append("extern int64_t ").append(symbolFor(owner, "dispatch")).append("(int64_t ctx);\n");
        if (flag) {
            output.append("extern int64_t jvmtp_debug_hook(int64_t ctx);\n");
        }
    }

    private static String symbolFor(String owner, String name) {
        String base = owner != null ? owner : "";
        if (name != null) {
            base = base + "_" + name;
        }
        StringBuilder symbol = new StringBuilder("jvmtp_");
        for (int i = 0; i < base.length(); i++) {
            char ch = base.charAt(i);
            if (Character.isJavaIdentifierPart(ch) && ch < 128) {
                symbol.append(ch);
            } else {
                symbol.append('_');
            }
        }
        return symbol.toString();
    }

    public static final class ProcessResult {
        private final String source;
        private final String header;

        public ProcessResult(String className, String source) {
            this.source = className;
            this.header = source;
        }

        @Override
        public final String toString() {
            return "ProcessResult[source=" + source + ", header=" + header + "]";
        }

        @Override
        public final int hashCode() {
            return Objects.hash(source, header);
        }

        @Override
        public final boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof ProcessResult)) {
                return false;
            }
            ProcessResult that = (ProcessResult) other;
            return Objects.equals(source, that.source) && Objects.equals(header, that.header);
        }

        public String source() {
            return source;
        }

        public String header() {
            return header;
        }
    }
}
