package me.jumanji144.jvmtp;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class JvmTP {

    private static final String USAGE = "Usage: jvmtp [options] <jar-file> <config-file>\n\nOptions:\n  --gui [config]   launch the graphical configuration editor (optionally on <config>) and exit\n  --log <file>     mirror stdout and stderr to <file> (parent dirs created as needed)\n  --log-append     append to the log file instead of truncating it\n  -h, --help       print this help and exit";

    static void main(String[] values) throws IOException {
        List<String> arguments = new ArrayList<>();
        if (values != null) {
            for (String value : values) {
                if (value != null) {
                    arguments.add(value);
                }
            }
        }
        if (arguments.contains("--whoami")) {
            printWhoami();
            return;
        }
        if (arguments.contains("-h") || arguments.contains("--help")) {
            System.out.println(USAGE);
            return;
        }

        String logFile = null;
        boolean append = false;
        boolean gui = false;
        String guiConfig = null;
        List<String> positional = new ArrayList<>();
        for (int i = 0; i < arguments.size(); i++) {
            String argument = arguments.get(i);
            if ("--log".equals(argument) && i + 1 < arguments.size()) {
                logFile = arguments.get(++i);
            } else if ("--log-append".equals(argument)) {
                append = true;
            } else if ("--gui".equals(argument)) {
                gui = true;
                if (i + 1 < arguments.size() && !arguments.get(i + 1).startsWith("--")) {
                    guiConfig = arguments.get(++i);
                }
            } else {
                positional.add(argument);
            }
        }

        if (logFile != null && !logFile.isEmpty()) {
            installLogFile(Path.of(logFile), append);
        }
        printWatermark();

        if (gui) {
            try {
                Class<?> guiClass = Class.forName("me.jumanji144.jvmtp.gui.ConfigGui");
                guiClass.getMethod("launch", String.class).invoke(null, guiConfig);
            } catch (ReflectiveOperationException exception) {
                throw new IOException(exception);
            }
            return;
        }

        if (positional.size() < 2) {
            System.out.println(USAGE);
            return;
        }

        Path jarPath = Path.of(positional.get(0));
        Path configPath = Path.of(positional.get(1));
        extractLicenseInfo();
        me.jumanji144.jvmtp.config.Configuration configuration =
            me.jumanji144.jvmtp.config.Configuration.load(configPath.toFile());
        me.jumanji144.jvmtp.integrator.JarContext context =
            me.jumanji144.jvmtp.integrator.JarContext.fromFile(jarPath.toFile());
        me.jumanji144.jvmtp.process.JarProcessor.processJar(context, configuration);

        String jarName = jarPath.getFileName().toString();
        String outputName = jarName.endsWith(".jar")
            ? jarName.substring(0, jarName.length() - 4) + "-protected.jar"
            : jarName + "-protected.jar";
        Path output = jarPath.resolveSibling(outputName);
        try (OutputStream stream = Files.newOutputStream(output)) {
            context.write(stream);
        }
    }

    private static void printWatermark() {
        System.out.println("jvmtp - java virtual machine transpiler");
    }

    private static void printWhoami() {
        System.out.println("idk vro");
    }

    private static String convertUtcToLocal(String timestamp) {
        if (timestamp == null || timestamp.isBlank()) {
            return timestamp;
        }
        String normalized = timestamp.trim();
        if (normalized.endsWith("Z")) {
            normalized = normalized.substring(0, normalized.length() - 1) + "+00:00";
        }
        try {
            OffsetDateTime utc = OffsetDateTime.parse(normalized);
            return utc.atZoneSameInstant(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        } catch (DateTimeParseException exception) {
            return timestamp;
        }
    }

    private static LicenseExtract extractLicenseInfo() {
        return null;
    }

    private static void installLogFile(Path path2, boolean flag) throws IOException {
        Path parent = path2.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        FileOutputStream outputStream = new FileOutputStream(path2.toFile(), flag);
        OutputStream stdout = System.out;
        OutputStream stderr = System.err;
        TeeOutputStream outTee = new TeeOutputStream(stdout, outputStream);
        TeeOutputStream errTee = new TeeOutputStream(stderr, outputStream);
        System.setOut(new PrintStream(outTee, true));
        System.setErr(new PrintStream(errTee, true));
        Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
            @Override
            public void run() {
                lambda$installLogFile$0(outputStream);
            }
        }));
    }

    private static void lambda$installLogFile$0(FileOutputStream outputStream) {
        try {
            outputStream.flush();
        } catch (IOException ignored) {
        }
        try {
            outputStream.close();
        } catch (IOException ignored) {
        }
    }

    private static class LicenseExtract {
        final String uid;
        final String issue;
        final String expiry;
        final String metadata;

        LicenseExtract(String uid, String issue, String expiry, String metadata) {
            this.uid = uid;
            this.issue = issue;
            this.expiry = expiry;
            this.metadata = metadata;
        }
    }

    private static final class TeeOutputStream
    extends OutputStream {
        private final OutputStream primaryStream;
        private final OutputStream secondaryStream;

        TeeOutputStream(OutputStream outputStream, OutputStream outputStream2) {
            this.primaryStream = outputStream;
            this.secondaryStream = outputStream2;
        }

        @Override
        public void write(int output) throws IOException {
            primaryStream.write(output);
            secondaryStream.write(output);
        }

        @Override
        public void write(byte[] output, int index, int index2) throws IOException {
            primaryStream.write(output, index, index2);
            secondaryStream.write(output, index, index2);
        }

        @Override
        public void flush() throws IOException {
            IOException failure = null;
            try {
                primaryStream.flush();
            } catch (IOException exception) {
                failure = exception;
            }
            try {
                secondaryStream.flush();
            } catch (IOException exception) {
                if (failure == null) {
                    failure = exception;
                }
            }
            if (failure != null) {
                throw failure;
            }
        }

        @Override
        public void close() throws IOException {
            IOException failure = null;
            try {
                flush();
            } catch (IOException exception) {
                failure = exception;
            }
            try {
                primaryStream.close();
            } catch (IOException exception) {
                if (failure == null) {
                    failure = exception;
                }
            }
            try {
                secondaryStream.close();
            } catch (IOException exception) {
                if (failure == null) {
                    failure = exception;
                }
            }
            if (failure != null) {
                throw failure;
            }
        }
    }
}
