package me.jumanji144.jvmtp.process.codegen;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class Cache {

    private final LinkedHashMap<String, Integer> classes = new LinkedHashMap<>();

    private final LinkedHashMap<MethodEntry, Integer> methods = new LinkedHashMap<>();

    private final LinkedHashMap<FieldEntry, Integer> fields = new LinkedHashMap<>();

    private final ByteArrayOutputStream stringPoolBuffer = new ByteArrayOutputStream();

    private final LinkedHashMap<String, Integer> stringPool = new LinkedHashMap<>();

    private boolean licenseMode = false;

    private byte[] licensePoolKey;

    private static final LinkedHashMap<String, String> WELL_KNOWN = new LinkedHashMap<>();

    private static final LinkedHashMap<String, String> PRIMITIVE_TYPES = new LinkedHashMap<>();

    static {
        Cache.initNative();
    }

    public void enableLicenseMode(byte[] bytes) {
        this.licensePoolKey = bytes;
        this.licenseMode = true;
    }

    public boolean isLicenseMode() {
        return this.licenseMode;
    }

    public int addString(String literal) {
        return this.stringPool.computeIfAbsent(literal, this::lambda$addString$0);
    }

    public LinkedHashMap<String, Integer> getStringPool() {
        return this.stringPool;
    }

    public int addClass(String internalName) {
        return this.classes.computeIfAbsent(internalName, this::lambda$addClass$1);
    }

    public int addMethod(String ownerName, String methodName, String descriptor, boolean flag) {
        return this.methods.computeIfAbsent(
                new MethodEntry(ownerName, methodName, descriptor, flag), this::lambda$addMethod$2);
    }

    public int addField(String ownerName, String fieldName, String descriptor, boolean flag) {
        return this.fields.computeIfAbsent(
                new FieldEntry(ownerName, fieldName, descriptor, flag), this::lambda$addField$3);
    }

    public Set<String> getClasses() {
        return this.classes.keySet();
    }

    public Set<MethodEntry> getMethods() {
        return this.methods.keySet();
    }

    public Set<FieldEntry> getFields() {
        return this.fields.keySet();
    }

    public String generateCacheSource() {
        return this.generateCacheSource(false);
    }

    public String generateCacheSource(boolean flag) {
        StringBuilder output = new StringBuilder();
        output.append("package me.jumanji144.jvmtp.generated;\n\n");
        output.append("public final class GeneratedCache {\n\n");
        emitStringPool(output);
        output.append("\n    public static final java.util.Map<String, Integer> CLASSES = new java.util.LinkedHashMap<>();\n");
        output.append("    public static final java.util.Map<MethodEntry, Integer> METHODS = new java.util.LinkedHashMap<>();\n");
        output.append("    public static final java.util.Map<FieldEntry, Integer> FIELDS = new java.util.LinkedHashMap<>();\n");
        if (flag || this.licenseMode) {
            output.append("    public static final boolean LICENSE_MODE = true;\n");
        }
        output.append("    static {\n");
        for (Map.Entry<String, Integer> entry : this.classes.entrySet()) {
            output.append("        CLASSES.put(\"").append(escape(entry.getKey())).append("\", ")
                    .append(entry.getValue()).append(");\n");
        }
        for (Map.Entry<MethodEntry, Integer> entry : this.methods.entrySet()) {
            MethodEntry key = entry.getKey();
            output.append("        METHODS.put(\"")
                    .append(escape(key.owner())).append("|")
                    .append(escape(key.name())).append("|")
                    .append(escape(key.desc())).append("|")
                    .append(key.isStatic()).append("\", ").append(entry.getValue()).append(");\n");
        }
        for (Map.Entry<FieldEntry, Integer> entry : this.fields.entrySet()) {
            FieldEntry key = entry.getKey();
            output.append("        FIELDS.put(\"")
                    .append(escape(key.owner())).append("|")
                    .append(escape(key.name())).append("|")
                    .append(escape(key.desc())).append("|")
                    .append(key.isStatic()).append("\", ").append(entry.getValue()).append(");\n");
        }
        output.append("    }\n");
        output.append("    public static final class MethodEntry {\n");
        output.append("        public final String owner;\n");
        output.append("        public final String name;\n");
        output.append("        public final String desc;\n");
        output.append("        public final boolean isStatic;\n");
        output.append("        public MethodEntry(String owner, String name, String desc, boolean isStatic) {\n");
        output.append("            this.owner = owner;\n");
        output.append("            this.name = name;\n");
        output.append("            this.desc = desc;\n");
        output.append("            this.isStatic = isStatic;\n");
        output.append("        }\n");
        output.append("    }\n");
        output.append("    public static final class FieldEntry {\n");
        output.append("        public final String owner;\n");
        output.append("        public final String name;\n");
        output.append("        public final String desc;\n");
        output.append("        public final boolean isStatic;\n");
        output.append("        public FieldEntry(String owner, String name, String desc, boolean isStatic) {\n");
        output.append("            this.owner = owner;\n");
        output.append("            this.name = name;\n");
        output.append("            this.desc = desc;\n");
        output.append("            this.isStatic = isStatic;\n");
        output.append("        }\n");
        output.append("    }\n");
        output.append("}\n");
        return output.toString();
    }

    private void emitStringPool(StringBuilder output) {
        output.append("    public static final String[] STRING_POOL = {\n");
        for (Map.Entry<String, Integer> entry : this.stringPool.entrySet()) {
            output.append("        \"").append(escape(entry.getKey())).append("\",\n");
        }
        output.append("    };\n");
        if (this.stringPoolBuffer.size() != 0) {
            output.append("    public static final String STRING_POOL_RAW = \"")
                    .append(escape(this.stringPoolBuffer.toString(StandardCharsets.UTF_8)))
                    .append("\";\n");
        }
    }

    private Integer lambda$addField$3(FieldEntry entry) {
        return this.fields.size();
    }

    private Integer lambda$addMethod$2(MethodEntry entry) {
        return this.methods.size();
    }

    private Integer lambda$addClass$1(String internalName) {
        return this.classes.size();
    }

    private Integer lambda$addString$0(String literal) {
        int index = this.stringPool.size();
        byte[] data = literal.getBytes(StandardCharsets.UTF_8);
        this.stringPoolBuffer.write(data, 0, data.length);
        this.stringPoolBuffer.write('\n');
        return index;
    }

    private static void initNative() {
        PRIMITIVE_TYPES.put("Z", "boolean");
        PRIMITIVE_TYPES.put("B", "byte");
        PRIMITIVE_TYPES.put("C", "char");
        PRIMITIVE_TYPES.put("S", "short");
        PRIMITIVE_TYPES.put("I", "int");
        PRIMITIVE_TYPES.put("J", "long");
        PRIMITIVE_TYPES.put("F", "float");
        PRIMITIVE_TYPES.put("D", "double");
        PRIMITIVE_TYPES.put("V", "void");
        WELL_KNOWN.put("java/lang/Object", "Object");
        WELL_KNOWN.put("java/lang/String", "String");
        WELL_KNOWN.put("java/lang/Class", "Class");
        WELL_KNOWN.put("java/lang/Integer", "Integer");
        WELL_KNOWN.put("java/lang/Long", "Long");
        WELL_KNOWN.put("java/lang/Boolean", "Boolean");
        WELL_KNOWN.put("java/util/List", "List");
        WELL_KNOWN.put("java/util/Map", "Map");
        WELL_KNOWN.put("java/util/Set", "Set");
    }

    private static String escape(String value) {
        StringBuilder result = new StringBuilder(value.length() + 16);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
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
                default:
                    result.append(c);
            }
        }
        return result.toString();
    }

    public static final class MethodEntry {
        private final String owner;
        private final String name;
        private final String desc;
        private final boolean isStatic;

        public MethodEntry(String ownerName, String methodName, String descriptor, boolean flag) {
            this.owner = ownerName;
            this.name = methodName;
            this.desc = descriptor;
            this.isStatic = flag;
        }

        @Override
        public final String toString() {
            return "MethodEntry[owner=" + this.owner + ", name=" + this.name
                    + ", desc=" + this.desc + ", isStatic=" + this.isStatic + "]";
        }

        @Override
        public final int hashCode() {
            return Objects.hash(this.owner, this.name, this.desc, this.isStatic);
        }

        @Override
        public final boolean equals(Object value) {
            if (this == value) {
                return true;
            }
            if (!(value instanceof MethodEntry)) {
                return false;
            }
            MethodEntry other = (MethodEntry) value;
            return this.isStatic == other.isStatic
                    && Objects.equals(this.owner, other.owner)
                    && Objects.equals(this.name, other.name)
                    && Objects.equals(this.desc, other.desc);
        }

        public String owner() {
            return this.owner;
        }

        public String name() {
            return this.name;
        }

        public String desc() {
            return this.desc;
        }

        public boolean isStatic() {
            return this.isStatic;
        }
    }

    public static final class FieldEntry {
        private final String owner;
        private final String name;
        private final String desc;
        private final boolean isStatic;

        public FieldEntry(String ownerName, String fieldName, String descriptor, boolean flag) {
            this.owner = ownerName;
            this.name = fieldName;
            this.desc = descriptor;
            this.isStatic = flag;
        }

        @Override
        public final String toString() {
            return "FieldEntry[owner=" + this.owner + ", name=" + this.name
                    + ", desc=" + this.desc + ", isStatic=" + this.isStatic + "]";
        }

        @Override
        public final int hashCode() {
            return Objects.hash(this.owner, this.name, this.desc, this.isStatic);
        }

        @Override
        public final boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof FieldEntry)) {
                return false;
            }
            FieldEntry that = (FieldEntry) other;
            return this.isStatic == that.isStatic
                    && Objects.equals(this.owner, that.owner)
                    && Objects.equals(this.name, that.name)
                    && Objects.equals(this.desc, that.desc);
        }

        public String owner() {
            return this.owner;
        }

        public String name() {
            return this.name;
        }

        public String desc() {
            return this.desc;
        }

        public boolean isStatic() {
            return this.isStatic;
        }
    }
}
