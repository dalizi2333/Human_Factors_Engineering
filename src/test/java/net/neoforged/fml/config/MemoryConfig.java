package net.neoforged.fml.config;

import com.electronwill.nightconfig.core.CommentedConfig;

// NeoForge seals ILoadedConfig and keeps the constructor package-private.
// This helper lives only on the plain JUnit classpath.
public final class MemoryConfig {
    public static IConfigSpec.ILoadedConfig of(CommentedConfig data) {
        return new LoadedConfig(data, null, null);
    }
}
