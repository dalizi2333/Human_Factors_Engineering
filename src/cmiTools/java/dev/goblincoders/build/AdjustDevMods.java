package dev.goblincoders.build;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public final class AdjustDevMods {
    private static final String YUNGS_CONFIG = "yungsapi.mixins.json";
    private static final String BCLIB_ANVIL = "org/betterx/bclib/mixin/client/AnvilScreenMixin.class";

    private static final String CONFIG_VALUE = "net/minecraftforge/common/ForgeConfigSpec$ConfigValue.class";

    private static final String CROSSHAIR_CORE = "META-INF/core/forge1.20.jar";

    public static void main(String[] args) throws IOException {
        Path output = Path.of(args[0]);
        Files.createDirectories(output);
        writeForgeConfigPatch(Path.of(args[1]), output.resolve("classes"));
        for (int index = 2; index < args.length; index++) {
            Path input = Path.of(args[index]);
            try (var original = new ZipFile(input.toFile());
                 var updated = new ZipOutputStream(Files.newOutputStream(output.resolve(input.getFileName())))) {
                var entries = original.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry entry = entries.nextElement();
                    updated.putNextEntry(new ZipEntry(entry.getName()));
                    try (var data = original.getInputStream(entry)) {
                        switch (entry.getName()) {
                            case YUNGS_CONFIG -> updated.write(adjustYungsConfig(data.readAllBytes()));
                            case BCLIB_ANVIL -> updated.write(adjustAnvilMixin(data.readAllBytes()));
                            case CROSSHAIR_CORE -> updated.write(adjustCrosshairCore(data.readAllBytes()));
                            default -> data.transferTo(updated);
                        }
                    }
                    updated.closeEntry();
                }
            }
        }
    }

    private static byte[] adjustYungsConfig(byte[] bytes) {
        // YUNG's enables this mixin only in development. Ksyxis already patches both constants.
        String json = new String(bytes, StandardCharsets.UTF_8);
        return json.replaceFirst("(?m)^\\s*\"MinecraftServerMixin\",\\s*\\R", "")
                .getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] adjustAnvilMixin(byte[] bytes) {
        // InstallerTools does not remap methods with a Mixin @Implements prefix.
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        node.methods.stream()
                .filter(method -> method.name.equals("bcl$m_6375_") && method.desc.equals("(DDI)Z"))
                .forEach(method -> method.name = "bcl$mouseClicked");
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }
    private static byte[] adjustCrosshairCore(byte[] bytes) throws IOException {
        var entries = new LinkedHashMap<String, byte[]>();
        Set<CrosshairMethod> accessors = new HashSet<>();

        try (var original = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            while ((entry = original.getNextEntry()) != null) {
                String name = entry.getName();
                byte[] contents = original.readAllBytes();
                entries.put(name, contents);
                if (name.startsWith("krash220/xbob/mixin/") && name.endsWith(".class")) {
                    ClassNode node = new ClassNode();
                    new ClassReader(contents).accept(node, ClassReader.SKIP_CODE);
                    for (var method : node.methods) {
                        if (method.visibleAnnotations != null && method.visibleAnnotations.stream().anyMatch(
                                annotation -> annotation.desc.equals("Lorg/spongepowered/asm/mixin/gen/Invoker;")
                                        || annotation.desc.equals("Lorg/spongepowered/asm/mixin/gen/Accessor;"))) {
                            accessors.add(new CrosshairMethod(node.name, method.name, method.desc));
                        }
                    }
                }
            }
        }

        var output = new ByteArrayOutputStream();
        try (var updated = new ZipOutputStream(output)) {
            for (var entry : entries.entrySet()) {
                updated.putNextEntry(new ZipEntry(entry.getKey()));
                byte[] data = entry.getValue();
                updated.write(entry.getKey().endsWith(".class") ? adjustCrosshairCalls(data, accessors) : data);
                updated.closeEntry();
            }
        }
        return output.toByteArray();
    }

    private record CrosshairMethod(String owner, String name, String descriptor) {}

    private static byte[] adjustCrosshairCalls(byte[] bytes, Set<CrosshairMethod> accessors) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        // Crosshair's accessors have explicit Mixin targets. Give the generated methods
        // distinct names so they cannot replace a vanilla method with a call to itself.
        for (var method : node.methods) {
            if (accessors.contains(new CrosshairMethod(node.name, method.name, method.desc))) {
                method.name = "xbob$" + method.name;
            }
            for (var instruction : method.instructions) {
                if (instruction instanceof MethodInsnNode call
                        && accessors.contains(new CrosshairMethod(call.owner, call.name, call.desc))) {
                    call.name = "xbob$" + call.name;
                }
            }
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static void writeForgeConfigPatch(Path forge, Path output) throws IOException {
        ClassNode node = new ClassNode();
        try (var jar = new ZipFile(forge.toFile());
             var input = jar.getInputStream(jar.getEntry(CONFIG_VALUE))) {
            new ClassReader(input).accept(node, 0);
        }
        var method = node.methods.stream()
                .filter(candidate -> candidate.name.equals("get") && candidate.desc.equals("()Ljava/lang/Object;"))
                .findFirst().orElseThrow();
        // Use Forge's existing production fallback when a mod reads a config before it loads.
        for (var instruction : method.instructions.toArray()) {
            if (instruction instanceof FieldInsnNode field && field.getOpcode() == Opcodes.GETSTATIC
                    && field.owner.equals("net/minecraftforge/fml/loading/FMLEnvironment")
                    && field.name.equals("production") && field.desc.equals("Z")) {
                method.instructions.set(field, new InsnNode(Opcodes.ICONST_1));
                ClassWriter writer = new ClassWriter(0);
                node.accept(writer);
                Path target = output.resolve(CONFIG_VALUE);
                Files.createDirectories(target.getParent());
                Files.write(target, writer.toByteArray());
                return;
            }
        }
        throw new IOException("Expected Forge ConfigValue.get() development guard");
    }
}
