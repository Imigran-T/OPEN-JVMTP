package me.jumanji144.jvmtp.process.codegen.insn;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

public class Intrinsics {
    private static final Map<MethodKey, Intrinsic> INTRINSICS = new LinkedHashMap<>();
    private static volatile boolean enabled;
    private static volatile boolean hotspotField;
    private static volatile boolean hotspotFieldEmitted;
    private static volatile boolean hotspotArray;
    private static volatile boolean hotspotArrayEmitted;
    private static volatile boolean hotspotRefs;
    private static volatile boolean hotspotRefsEmitted;
    private static volatile boolean hotspotCast;
    private static volatile boolean hotspotCastEmitted;
    private static volatile boolean hotspotOnly;
    private static final Set<String> usedIncludes = new LinkedHashSet<>();
    private static final Map<MethodKey, NatifiedRef> NATIFIED = new LinkedHashMap<>();

    static {
        initNative();
    }

    private static void register(String owner, String name, String signature, Intrinsic handler) {
        INTRINSICS.put(new MethodKey(owner, name, signature), handler);
    }

    public static void loadMappings(Path mappingsPath) {
        try {
            List<String> lines = Files.readAllLines(mappingsPath, StandardCharsets.UTF_8);
            applyEntries(IntrinsicsConfigLoader.parse(lines), null);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static void loadDefaultMappings() {
        try (InputStream in = Intrinsics.class.getResourceAsStream("/intrinsics_default.cfg")) {
            if (in != null) {
                applyEntries(IntrinsicsConfigLoader.parse(in), null);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void applyEntries(List<IntrinsicsConfigLoader.Entry> items, String intrinsicName) {
        if (items == null) {
            return;
        }
        if (intrinsicName != null && !intrinsicName.isEmpty()) {
            usedIncludes.add(intrinsicName);
        }
        for (IntrinsicsConfigLoader.Entry item : items) {
            if (item != null) {
                register(item.owner(), item.name(), item.desc(), item.intrinsic());
            }
        }
    }

    public static void setEnabled(boolean flag) {
        enabled = flag;
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setHotspotField(boolean flag) {
        hotspotField = flag;
    }

    public static boolean isHotspotField() {
        return hotspotField;
    }

    public static void markHotspotFieldEmitted() {
        hotspotFieldEmitted = true;
    }

    public static boolean isHotspotFieldEmitted() {
        return hotspotFieldEmitted;
    }

    public static void setHotspotArray(boolean flag) {
        hotspotArray = flag;
    }

    public static boolean isHotspotArray() {
        return hotspotArray;
    }

    public static void markHotspotArrayEmitted() {
        hotspotArrayEmitted = true;
    }

    public static boolean isHotspotArrayEmitted() {
        return hotspotArrayEmitted;
    }

    public static void setHotspotRefs(boolean flag) {
        hotspotRefs = flag;
    }

    public static boolean isHotspotRefs() {
        return hotspotRefs;
    }

    public static void markHotspotRefsEmitted() {
        hotspotRefsEmitted = true;
    }

    public static boolean isHotspotRefsEmitted() {
        return hotspotRefsEmitted;
    }

    public static void setHotspotCast(boolean flag) {
        hotspotCast = flag;
    }

    public static boolean isHotspotCast() {
        return hotspotCast;
    }

    public static void markHotspotCastEmitted() {
        hotspotCastEmitted = true;
    }

    public static boolean isHotspotCastEmitted() {
        return hotspotCastEmitted;
    }

    public static void setHotspotOnly(boolean flag) {
        hotspotOnly = flag;
    }

    public static boolean isHotspotOnly() {
        return hotspotOnly;
    }

    public static Intrinsic lookup(String ownerName, String methodName, String descriptor) {
        return INTRINSICS.get(new MethodKey(ownerName, methodName, descriptor));
    }

    public static void markUsed(Intrinsic intrinsic) {
        if (intrinsic != null) {
            List<String> includes = intrinsic.includes();
            if (includes != null) {
                usedIncludes.addAll(includes);
            }
        }
    }

    public static Set<String> getUsedIncludes() {
        return usedIncludes;
    }

    public static void resetUsedIncludes() {
        usedIncludes.clear();
    }

    public static int removeIntrinsicMethods(Iterable<ClassNode> methods) {
        int removed = 0;
        for (ClassNode classNode : methods) {
            Iterator<MethodNode> iterator = classNode.methods.iterator();
            while (iterator.hasNext()) {
                MethodNode method = iterator.next();
                Intrinsic intrinsic = INTRINSICS.get(new MethodKey(classNode.name, method.name, method.desc));
                if (intrinsic != null && intrinsic.remove()) {
                    iterator.remove();
                    removed++;
                }
            }
        }
        return removed;
    }

    public static int removeIntrinsicClasses(Iterable<ClassNode> classes) {
        int removed = 0;
        Iterator<ClassNode> iterator = classes.iterator();
        while (iterator.hasNext()) {
            ClassNode classNode = iterator.next();
            boolean remove = false;
            for (MethodNode method : classNode.methods) {
                Intrinsic intrinsic = INTRINSICS.get(new MethodKey(classNode.name, method.name, method.desc));
                if (intrinsic != null && intrinsic.removeClass()) {
                    remove = true;
                    break;
                }
            }
            if (remove) {
                iterator.remove();
                removed++;
            }
        }
        return removed;
    }

    public static void setNatifiedCandidates(Iterable<NatifiedRef> candidates) {
        NATIFIED.clear();
        for (NatifiedRef candidate : candidates) {
            if (candidate != null) {
                NATIFIED.put(new MethodKey(candidate.owner(), candidate.name(), candidate.desc()), candidate);
            }
        }
    }

    public static NatifiedRef getNatified(String ownerName, String methodName, String descriptor) {
        return NATIFIED.get(new MethodKey(ownerName, methodName, descriptor));
    }

    public static int validateRedirects() {
        int invalid = 0;
        for (Intrinsic intrinsic : INTRINSICS.values()) {
            if (intrinsic.redirect()) {
                String target = intrinsic.cppFunction();
                if (target == null || target.isEmpty()) {
                    invalid++;
                }
            }
        }
        return invalid;
    }

    private static void initNative() {
        INTRINSICS.clear();
        NATIFIED.clear();
        usedIncludes.clear();
        enabled = false;
        hotspotField = false;
        hotspotFieldEmitted = false;
        hotspotArray = false;
        hotspotArrayEmitted = false;
        hotspotRefs = false;
        hotspotRefsEmitted = false;
        hotspotCast = false;
        hotspotCastEmitted = false;
        hotspotOnly = false;
    }

    private static final class MethodKey {
        private final String owner;
        private final String name;
        private final String desc;

        private MethodKey(String ownerName, String methodName, String descriptor) {
            this.owner = ownerName;
            this.name = methodName;
            this.desc = descriptor;
        }

        @Override
        public final String toString() {
            return "MethodKey{owner='" + owner + '\'' + ", name='" + name + '\'' + ", desc='" + desc + '\'' + '}';
        }

        @Override
        public final int hashCode() {
            return Objects.hash(owner, name, desc);
        }

        @Override
        public final boolean equals(Object value) {
            if (this == value) {
                return true;
            }
            if (!(value instanceof MethodKey)) {
                return false;
            }
            MethodKey other = (MethodKey) value;
            return Objects.equals(owner, other.owner)
                    && Objects.equals(name, other.name)
                    && Objects.equals(desc, other.desc);
        }

        public String owner() {
            return owner;
        }

        public String name() {
            return name;
        }

        public String desc() {
            return desc;
        }
    }

    public static final class Intrinsic {
        private final String cppFunction;
        private final List<String> includes;
        private final String castReturn;
        private final boolean needsEnv;
        private final boolean canThrow;
        private final boolean skipReceiver;
        private final boolean passReceiver;
        private final boolean remove;
        private final boolean removeClass;
        private final boolean redirect;

        public Intrinsic(String name, List<String> items, String description, boolean flag, boolean flag2, boolean flag3, boolean flag4, boolean flag5, boolean flag6, boolean flag7) {
            this.cppFunction = name;
            this.includes = items;
            this.castReturn = description;
            this.needsEnv = flag;
            this.canThrow = flag2;
            this.skipReceiver = flag3;
            this.passReceiver = flag4;
            this.remove = flag5;
            this.removeClass = flag6;
            this.redirect = flag7;
        }

        @Override
        public final String toString() {
            return "Intrinsic{cppFunction='" + cppFunction + '\''
                    + ", includes=" + includes
                    + ", castReturn='" + castReturn + '\''
                    + ", needsEnv=" + needsEnv
                    + ", canThrow=" + canThrow
                    + ", skipReceiver=" + skipReceiver
                    + ", passReceiver=" + passReceiver
                    + ", remove=" + remove
                    + ", removeClass=" + removeClass
                    + ", redirect=" + redirect
                    + '}';
        }

        @Override
        public final int hashCode() {
            return Objects.hash(cppFunction, includes, castReturn, needsEnv, canThrow, skipReceiver, passReceiver, remove, removeClass, redirect);
        }

        @Override
        public final boolean equals(Object value) {
            if (this == value) {
                return true;
            }
            if (!(value instanceof Intrinsic)) {
                return false;
            }
            Intrinsic other = (Intrinsic) value;
            return needsEnv == other.needsEnv
                    && canThrow == other.canThrow
                    && skipReceiver == other.skipReceiver
                    && passReceiver == other.passReceiver
                    && remove == other.remove
                    && removeClass == other.removeClass
                    && redirect == other.redirect
                    && Objects.equals(cppFunction, other.cppFunction)
                    && Objects.equals(includes, other.includes)
                    && Objects.equals(castReturn, other.castReturn);
        }

        public String cppFunction() {
            return cppFunction;
        }

        public List<String> includes() {
            return includes;
        }

        public String castReturn() {
            return castReturn;
        }

        public boolean needsEnv() {
            return needsEnv;
        }

        public boolean canThrow() {
            return canThrow;
        }

        public boolean skipReceiver() {
            return skipReceiver;
        }

        public boolean passReceiver() {
            return passReceiver;
        }

        public boolean remove() {
            return remove;
        }

        public boolean removeClass() {
            return removeClass;
        }

        public boolean redirect() {
            return redirect;
        }
    }

    public static final class NatifiedRef {
        private final String owner;
        private final String name;
        private final String desc;
        private final boolean isStatic;

        public NatifiedRef(String ownerName, String methodName, String descriptor, boolean flag) {
            this.owner = ownerName;
            this.name = methodName;
            this.desc = descriptor;
            this.isStatic = flag;
        }

        @Override
        public final String toString() {
            return "NatifiedRef{owner='" + owner + '\''
                    + ", name='" + name + '\''
                    + ", desc='" + desc + '\''
                    + ", isStatic=" + isStatic
                    + '}';
        }

        @Override
        public final int hashCode() {
            return Objects.hash(owner, name, desc, isStatic);
        }

        @Override
        public final boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof NatifiedRef)) {
                return false;
            }
            NatifiedRef that = (NatifiedRef) other;
            return isStatic == that.isStatic
                    && Objects.equals(owner, that.owner)
                    && Objects.equals(name, that.name)
                    && Objects.equals(desc, that.desc);
        }

        public String owner() {
            return owner;
        }

        public String name() {
            return name;
        }

        public String desc() {
            return desc;
        }

        public boolean isStatic() {
            return isStatic;
        }
    }
}
