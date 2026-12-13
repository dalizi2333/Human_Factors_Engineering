package dev.goblincoders.build;

import org.badiff.MemoryDiffs;
import org.badiff.imp.MemoryDiff;
import org.badiff.io.DefaultSerialization;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.ClassNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

public final class ApplyHotaiPatches {
    private static final String PATCH_ROOT = "overrides/hotai/";
    private static final String PATCH_EXTENSION = ".badiff";

    public static void main(String[] args) throws IOException {
        Path output = Path.of(args[1]);
        Files.createDirectories(output.getParent());

        try (ZipFile pack = new ZipFile(args[0])) {
            var patches = pack.stream()
                    .filter(entry -> entry.getName().startsWith(PATCH_ROOT)
                            && entry.getName().endsWith(PATCH_EXTENSION))
                    .toList();
            Map<String, byte[]> originals = new HashMap<>();
            for (int index = 2; index < args.length; index++) {
                try (ZipFile jar = new ZipFile(args[index])) {
                    for (ZipEntry patch : patches) {
                        String name = classEntry(patch);
                        ZipEntry original = jar.getEntry(name);
                        if (original != null) {
                            try (var input = jar.getInputStream(original)) {
                                if (originals.putIfAbsent(name, input.readAllBytes()) != null) {
                                    throw new IOException("Duplicate Hotai target " + name);
                                }
                            }
                        }
                    }
                }
            }

            try (var jar = new ZipOutputStream(Files.newOutputStream(output))) {
                for (ZipEntry patch : patches) {
                    String name = classEntry(patch);
                    byte[] original = originals.get(name);
                    if (original == null) {
                        throw new IOException("Missing Hotai target " + name);
                    }

                    MemoryDiff diff = new MemoryDiff();
                    try (var input = pack.getInputStream(patch)) {
                        diff.deserialize(DefaultSerialization.newInstance(), input);
                    }
                    // Match Hotai's ClassNode to ClassWriter serialization before applying the delta.
                    ClassNode node = new ClassNode();
                    new ClassReader(original).accept(node, 0);
                    ClassWriter writer = new ClassWriter(0);
                    node.accept(writer);
                    byte[] patched = MemoryDiffs.apply(writer.toByteArray(), diff);
                    ClassNode verification = new ClassNode();
                    new ClassReader(patched).accept(verification, 0);
                    if (!name.equals(verification.name + ".class")) {
                        throw new IOException("Unexpected Hotai patch result for " + name);
                    }
                    jar.putNextEntry(new ZipEntry(name));
                    jar.write(patched);
                    jar.closeEntry();
                    System.out.println("Applied Hotai patch for " + verification.name);
                }
            }
        }
    }

    private static String classEntry(ZipEntry patch) {
        String path = patch.getName();
        return path.substring(PATCH_ROOT.length(), path.length() - PATCH_EXTENSION.length()) + ".class";
    }
}
