package me.jumanji144.jvmtp.process.codegen;

import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import me.jumanji144.jvmtp.process.codegen.Cache;
import me.jumanji144.jvmtp.process.codegen.StackTracker;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TryCatchBlockNode;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.Frame;

public class ProcessContext {
    private static final Map<String, String> WELL_KNOWN_CLASSES = createWellKnownClasses();
    private static volatile boolean branchHints;

    private StringBuilder output = new StringBuilder();
    private String indent = "";
    private String baseIndent = "";

    private StackTracker tracker = new StackTracker();
    private MethodNode method;
    private int variable = 0;
    private Frame<BasicValue>[] frames;
    private Cache cache;
    private boolean debugTrace;
    private String ownerClassName;

    private final StringBuilder memoDeclarations = new StringBuilder();
    private final Map<String, String> classVarNames = new LinkedHashMap<String, String>();
    private final Set<String> classAssignedInRegion = new java.util.LinkedHashSet<String>();
    private final Map<String, String> methodVarNames = new LinkedHashMap<String, String>();
    private final Set<String> methodAssignedInRegion = new java.util.LinkedHashSet<String>();
    private final Map<String, String> fieldVarNames = new LinkedHashMap<String, String>();
    private final Set<String> fieldAssignedInRegion = new java.util.LinkedHashSet<String>();
    private int memoVar = 0;
    private final Map<AbstractInsnNode, String> cachedEmissions = new IdentityHashMap<AbstractInsnNode, String>();

    public static void setBranchHints(boolean flag) {
        branchHints = flag;
    }

    public String unlikely() {
        return branchHints ? "unlikely" : "";
    }

    public ProcessContext(MethodNode methodNode, String initialIndent, Frame<BasicValue>[] frameArray, Cache cache) {
        this(methodNode, initialIndent, frameArray, cache, false);
    }

    public ProcessContext(MethodNode methodNode, String initialIndent, Frame<BasicValue>[] frameArray, Cache cache, boolean flag) {
        this.method = methodNode;
        this.indent = initialIndent;
        this.baseIndent = initialIndent;
        this.frames = frameArray;
        this.cache = cache;
        this.debugTrace = flag;
    }

    public ProcessContext(MethodNode methodNode, String initialIndent, Frame<BasicValue>[] frameArray) {
        this(methodNode, initialIndent, frameArray, null, false);
    }

    public boolean isDebugTrace() {
        return this.debugTrace;
    }

    public void setOwnerClassName(String className) {
        this.ownerClassName = className;
    }

    public String callerClass() {
        return this.ownerClassName;
    }

    private String preprocessString(String input) {
        if (input == null) {
            return "";
        }
        StringBuilder result = new StringBuilder(input.length() + 16);
        for (int index = 0; index < input.length(); index++) {
            char character = input.charAt(index);
            switch (character) {
                case '\\':
                    result.append("\\\\");
                    break;
                case '"':
                    result.append("\\\"");
                    break;
                case '\n':
                    result.append("\\n");
                    break;
                case '\r':
                    result.append("\\r");
                    break;
                case '\t':
                    result.append("\\t");
                    break;
                case '\b':
                    result.append("\\b");
                    break;
                case '\f':
                    result.append("\\f");
                    break;
                default:
                    if (character < 0x20 || character > 0x7e) {
                        result.append(String.format("\\u%04x", (int) character));
                    } else {
                        result.append(character);
                    }
                    break;
            }
        }
        return result.toString();
    }

    public void append(String text) {
        if (text != null) {
            this.output.append(this.indent).append(text);
        }
    }

    public void fmt(String format, Object ... args) {
        if (format == null) {
            return;
        }
        String rendered = args == null || args.length == 0 ? format : String.format(format, args);
        this.output.append(this.indent).append(rendered);
    }

    public void raw(String text) {
        if (text != null) {
            this.output.append(text);
        }
    }

    public String push() {
        this.tracker.push();
        return "sp" + this.tracker.sp();
    }

    public String pop() {
        int position = this.tracker.sp();
        this.tracker.pop();
        return "sp" + (position < 0 ? 0 : position);
    }

    public String pushWide() {
        this.tracker.push();
        return "sp" + this.tracker.sp();
    }

    public String popWide() {
        return this.pop();
    }

    public String newVariable() {
        return "v" + this.variable++;
    }

    public void emitNullCheck(AbstractInsnNode instruction, String label) {
        if (label == null) {
            return;
        }
        String target = "Lnull_" + labelFor(instruction);
        this.fmt("if (%s == NULL) goto %s;\n%s:\n", label, target, target);
    }

    public String resolveClass(String internalName) {
        if (internalName == null || internalName.isEmpty()) {
            return "jobject";
        }
        String mapped = WELL_KNOWN_CLASSES.get(internalName);
        if (mapped != null) {
            return mapped;
        }
        if (internalName.startsWith("[")) {
            return "jobject";
        }
        if (internalName.startsWith("L") && internalName.endsWith(";")) {
            return resolveClass(internalName.substring(1, internalName.length() - 1));
        }
        StringBuilder result = new StringBuilder(internalName.length() + 8);
        for (int index = 0; index < internalName.length(); index++) {
            char character = internalName.charAt(index);
            if (Character.isLetterOrDigit(character) || character == '_' || character == '$') {
                result.append(character);
            } else {
                result.append('_');
            }
        }
        return result.toString();
    }

    public String classCache(String internalName) {
        if (internalName == null) {
            internalName = "java/lang/Object";
        }
        String name = this.classVarNames.get(internalName);
        if (name == null) {
            name = "cls_" + this.classVarNames.size();
            this.classVarNames.put(internalName, name);
        }
        if (this.classAssignedInRegion.add(internalName)) {
            this.memoDeclarations.append("jclass ").append(name).append(" = ResolveClass(")
                    .append(resolveClass(internalName)).append(");\n");
        }
        return name;
    }

    public String resolveClassChecked(String internalName, AbstractInsnNode instruction) {
        String variable = this.classCache(internalName);
        if (instruction != null) {
            this.emitNullCheck(instruction, variable);
        }
        return resolveClass(internalName);
    }

    public String resolveMethodId(String ownerName, String methodName, String descriptor, String cacheKey, boolean flag, AbstractInsnNode instruction) {
        this.methodCache(ownerName, methodName, descriptor, cacheKey, flag);
        String identity = cacheKey != null ? cacheKey : ownerName + "." + methodName + descriptor + flag;
        return "jni_" + symbol(identity);
    }

    public String resolveFieldId(String ownerName, String methodName, String descriptor, String cacheKey, boolean flag, AbstractInsnNode instruction) {
        this.fieldCache(ownerName, methodName, descriptor, cacheKey, flag);
        String identity = cacheKey != null ? cacheKey : ownerName + "." + methodName + descriptor + flag;
        return "jni_field_" + symbol(identity);
    }

    public String getMemoDeclarations() {
        return this.memoDeclarations.toString();
    }

    public void resetRegion() {
        this.memoDeclarations.setLength(0);
        this.classAssignedInRegion.clear();
        this.methodAssignedInRegion.clear();
        this.fieldAssignedInRegion.clear();
        this.cachedEmissions.clear();
        this.memoVar = 0;
    }

    public String methodCache(String ownerName, String methodName, String descriptor, String cacheKey, boolean flag) {
        String identity = cacheKey != null ? cacheKey : ownerName + "." + methodName + descriptor + flag;
        String name = this.methodVarNames.get(identity);
        if (name == null) {
            name = "mid_" + this.methodVarNames.size();
            this.methodVarNames.put(identity, name);
        }
        if (this.methodAssignedInRegion.add(identity)) {
            int id = this.cache == null ? this.methodVarNames.size() - 1
                    : this.cache.addMethod(ownerName, methodName, descriptor, flag);
            this.memoDeclarations.append("jmethodID ").append(name).append(" = MethodId(")
                    .append(id).append(");\n");
        }
        return name;
    }

    public String fieldCache(String ownerName, String methodName, String descriptor, String cacheKey, boolean flag) {
        String identity = cacheKey != null ? cacheKey : ownerName + "." + methodName + descriptor + flag;
        String name = this.fieldVarNames.get(identity);
        if (name == null) {
            name = "fid_" + this.fieldVarNames.size();
            this.fieldVarNames.put(identity, name);
        }
        if (this.fieldAssignedInRegion.add(identity)) {
            int id = this.cache == null ? this.fieldVarNames.size() - 1
                    : this.cache.addField(ownerName, methodName, descriptor, flag);
            this.memoDeclarations.append("jfieldID ").append(name).append(" = FieldId(")
                    .append(id).append(");\n");
        }
        return name;
    }

    public String jni(String name, String ... signature) {
        StringBuilder result = new StringBuilder(name == null ? "jni" : name);
        if (signature != null) {
            for (String part : signature) {
                if (part != null) {
                    result.append('_').append(symbol(part));
                }
            }
        }
        return result.toString();
    }

    public String stringPool(String literal) {
        if (literal == null) {
            literal = "\"\"";
        }
        if (this.cache == null) {
            return literal;
        }
        int index = this.cache.addString(literal);
        return "STRING_POOL[" + index + "]";
    }

    public void emitCached(AbstractInsnNode instruction, Consumer<String> emitter) {
        if (instruction == null || emitter == null) {
            return;
        }
        String name = this.cachedEmissions.get(instruction);
        if (name == null) {
            name = "memo" + this.memoVar++;
            this.cachedEmissions.put(instruction, name);
            emitter.accept(name);
        }
    }

    public void insertExceptionCheck(AbstractInsnNode instruction, boolean flag) {
        if (this.method == null || this.method.tryCatchBlocks == null || instruction == null) {
            return;
        }
        for (TryCatchBlockNode block : this.method.tryCatchBlocks) {
            if (lambda$insertExceptionCheck$0(instruction, block)) {
                this.fmt("if (ExceptionCheck(env)) goto %s;\n", "L" + labelFor(block.handler));
                if (flag) {
                    this.fmt("ExceptionClear(env);\n");
                }
                return;
            }
        }
    }

    public int sp() {
        return this.tracker.sp();
    }

    public MethodNode method() {
        return this.method;
    }

    public void syncStackFromFrame(AbstractInsnNode instruction) {
        if (this.frames == null || this.method == null || instruction == null) {
            return;
        }
        int index = this.method.instructions.indexOf(instruction);
        if (index < 0 || index >= this.frames.length) {
            return;
        }
        Frame<BasicValue> frame = this.frames[index];
        if (frame != null) {
            this.tracker.setSp(frame.getStackSize());
        }
    }

    public void indent() {
        this.indent = this.indent + "    ";
    }

    public void dedent() {
        if (this.indent.length() > this.baseIndent.length()) {
            this.indent = this.indent.substring(0, this.indent.length() - 4);
        }
    }

    public String toString() {
        return this.output.toString();
    }

    private boolean lambda$insertExceptionCheck$0(AbstractInsnNode instruction, TryCatchBlockNode tryCatchBlock) {
        if (instruction == null || tryCatchBlock == null || tryCatchBlock.start == null) {
            return false;
        }
        boolean inside = false;
        AbstractInsnNode current = tryCatchBlock.start;
        while (current != null) {
            if (current == tryCatchBlock.end) {
                break;
            }
            if (current == instruction) {
                inside = true;
                break;
            }
            current = current.getNext();
        }
        return inside;
    }

    private static void initNative() {
        WELL_KNOWN_CLASSES.clear();
        WELL_KNOWN_CLASSES.putAll(createWellKnownClasses());
    }

    private static Map<String, String> createWellKnownClasses() {
        Map<String, String> classes = new LinkedHashMap<String, String>();
        classes.put("Z", "jboolean");
        classes.put("B", "jbyte");
        classes.put("C", "jchar");
        classes.put("S", "jshort");
        classes.put("I", "jint");
        classes.put("J", "jlong");
        classes.put("F", "jfloat");
        classes.put("D", "jdouble");
        classes.put("V", "void");
        classes.put("java/lang/Object", "jobject");
        classes.put("java/lang/String", "jstring");
        classes.put("java/lang/Class", "jclass");
        classes.put("java/lang/Throwable", "jobject");
        classes.put("java/lang/Exception", "jobject");
        classes.put("java/lang/RuntimeException", "jobject");
        classes.put("java/lang/Integer", "jobject");
        classes.put("java/lang/Long", "jobject");
        classes.put("java/lang/Boolean", "jobject");
        classes.put("java/lang/Byte", "jobject");
        classes.put("java/lang/Short", "jobject");
        classes.put("java/lang/Character", "jobject");
        classes.put("java/lang/Float", "jobject");
        classes.put("java/lang/Double", "jobject");
        classes.put("java/lang/Number", "jobject");
        classes.put("java/util/List", "jobject");
        classes.put("java/util/Map", "jobject");
        classes.put("java/util/Set", "jobject");
        return classes;
    }

    private static String symbol(String value) {
        StringBuilder result = new StringBuilder(value.length());
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            if (Character.isLetterOrDigit(character) || character == '_' || character == '$') {
                result.append(character);
            } else {
                result.append('_');
            }
        }
        return result.toString();
    }

    private static String labelFor(AbstractInsnNode instruction) {
        if (instruction == null) {
            return "0";
        }
        return Integer.toString(Math.abs(System.identityHashCode(instruction)));
    }
}
