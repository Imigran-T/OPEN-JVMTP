package me.jumanji144.jvmtp.compile;

import java.nio.file.Path;

public class CompilerException
extends RuntimeException {
    private final Path sourcePath;
    private final String arguments;

    


    public CompilerException(Path sourcePath, String message, Throwable throwable) {
        super("Failed to compile " + String.valueOf(sourcePath) + " with arguments: " + message, throwable);
        this.sourcePath = sourcePath;
        this.arguments = message;
    }
}
