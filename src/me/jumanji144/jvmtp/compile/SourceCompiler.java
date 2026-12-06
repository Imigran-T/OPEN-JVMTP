package me.jumanji144.jvmtp.compile;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import me.jumanji144.jvmtp.compile.CompilerException;
import me.jumanji144.jvmtp.config.OptimizationLevel;
import me.jumanji144.jvmtp.util.Platform;

public interface SourceCompiler {
    


    public void compile(Path sourceDir, Path buildDir, Platform platform) throws CompilerException;

    


    public Path download(Path targetDir, String url, Platform platform) throws IOException;

    


    public Path executablePath(Path path2);

    


    public void link(List<Path> items, Path outputPath, Platform platform) throws CompilerException;

    


    default public void compileAndLink(List<Path> items, Path sources, Platform platform) throws CompilerException {
        ArrayList<Path> items2 = new ArrayList<Path>();
        for (Path path2 : items) {
            Path outputPath = sources.getParent().resolve(path2.getFileName().toString().replace(".cpp", ".o"));
            this.compile(path2, outputPath, platform);
            items2.add(outputPath);
        }
        this.link(items2, sources, platform);
    }

    


    public void additionalCompileArgs(List<String> items);

    


    public void addIncludePath(Path path2);

    


    default public void setLinkInputs(List<Path> items) {
    }

    


    public void setStripSymbols(boolean flag);

    


    public void setGenerateMapFile(boolean flag);

    


    public void setExportAllSymbols(boolean flag);

    


    public void setOptimizationLevel(OptimizationLevel level);

    


    public void setAggressiveInline(boolean flag);
}
