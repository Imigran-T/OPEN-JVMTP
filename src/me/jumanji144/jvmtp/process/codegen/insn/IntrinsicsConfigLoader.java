package me.jumanji144.jvmtp.process.codegen.insn;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class IntrinsicsConfigLoader {

    public static List<Entry> parse(Path input) throws IOException {
        return parse(Files.readAllLines(input, StandardCharsets.UTF_8));
    }

    public static List<Entry> parse(InputStream input) throws IOException {
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }
        }
        return parse(lines);
    }

    public static List<Entry> parse(List<String> input) {
        List<Entry> entries = new ArrayList<>();
        if (input == null) {
            return entries;
        }
        for (String line : input) {
            if (line == null) {
                continue;
            }
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            Entry entry = parseLine(trimmed);
            if (entry != null) {
                entries.add(entry);
            }
        }
        return entries;
    }

    private static Entry parseLine(String line) {
        String[] parts = line.split("\\|", -1);
        if (parts.length < 4) {
            return null;
        }
        String owner = parts[0].trim();
        String name = parts[1].trim();
        String descriptor = parts[2].trim();
        String cppFunction = parts[3].trim();
        if (owner.isEmpty() || name.isEmpty() || descriptor.isEmpty() || cppFunction.isEmpty()) {
            return null;
        }
        List<String> includes = new ArrayList<>();
        String castReturn = "";
        boolean needsEnv = false;
        boolean canThrow = false;
        boolean skipReceiver = false;
        boolean passReceiver = false;
        boolean remove = false;
        boolean removeClass = false;
        boolean redirect = false;
        for (int i = 4; i < parts.length; i++) {
            String option = parts[i].trim();
            if (option.isEmpty()) {
                continue;
            }
            if (option.startsWith("include=")) {
                includes.add(option.substring(8));
            } else if (option.startsWith("cast=")) {
                castReturn = option.substring(5);
            } else if (option.equals("needsEnv")) {
                needsEnv = true;
            } else if (option.equals("canThrow")) {
                canThrow = true;
            } else if (option.equals("skipReceiver")) {
                skipReceiver = true;
            } else if (option.equals("passReceiver")) {
                passReceiver = true;
            } else if (option.equals("remove")) {
                remove = true;
            } else if (option.equals("removeClass")) {
                removeClass = true;
            } else if (option.equals("redirect")) {
                redirect = true;
            }
        }
        Intrinsics.Intrinsic intrinsic = new Intrinsics.Intrinsic(cppFunction, includes, castReturn,
                needsEnv, canThrow, skipReceiver, passReceiver, remove, removeClass, redirect);
        return new Entry(owner, name, descriptor, intrinsic);
    }

    public static final class Entry {
        private final String owner;
        private final String name;
        private final String desc;
        private final Intrinsics.Intrinsic intrinsic;

        public Entry(String ownerName, String methodName, String descriptor, Intrinsics.Intrinsic intrinsic) {
            this.owner = ownerName;
            this.name = methodName;
            this.desc = descriptor;
            this.intrinsic = intrinsic;
        }

        @Override
        public final String toString() {
            StringBuilder result = new StringBuilder();
            result.append(owner).append('.').append(name).append(desc);
            result.append(" | ").append(intrinsic);
            return result.toString();
        }

        @Override
        public final int hashCode() {
            int hash = 17;
            hash = 31 * hash + Objects.hashCode(owner);
            hash = 31 * hash + Objects.hashCode(name);
            hash = 31 * hash + Objects.hashCode(desc);
            hash = 31 * hash + Objects.hashCode(intrinsic);
            return hash;
        }

        @Override
        public final boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof Entry)) {
                return false;
            }
            Entry that = (Entry) other;
            return Objects.equals(owner, that.owner)
                    && Objects.equals(name, that.name)
                    && Objects.equals(desc, that.desc)
                    && Objects.equals(intrinsic, that.intrinsic);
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

        public Intrinsics.Intrinsic intrinsic() {
            return intrinsic;
        }
    }
}
