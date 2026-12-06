package me.jumanji144.jvmtp.repack;

import java.io.File;
import java.io.IOException;
import java.util.List;
import me.jumanji144.jvmtp.integrator.JarContext;
import org.objectweb.asm.tree.ClassNode;

public class Repack {
    public static void repackJar(JarContext context, List<File> items) {
        for (File item : items) {
            try {
                JarContext source = JarContext.fromFile(item);
                for (ClassNode node : source.getClasses()) {
                    context.getClasses().add(node);
                }
                for (JarContext.Resource resource : source.getResources()) {
                    context.getResources().add(resource);
                }
            } catch (IOException e) {
                throw new IllegalStateException("failed to repack " + item, e);
            }
        }
    }
}
