package dev.goblincoders.humanfactors;

import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.ContextFactory;
import dev.latvian.mods.rhino.ScriptableObject;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

final class RuleScripts {
    private static final Pattern HEADER = Pattern.compile("(?m)^\\s*//\\s*(priority|ignored|requires|packmode)\\s*:");
    // Keep listeners local. Running them after evaluation also supports helpers defined below configure().
    private static final String SETUP = """
            const listeners = []
            const MachineInteractionEvents = {configure: fn => listeners.push(fn)}
            const ServerEvents = {tags: () => {}}
            """;

    static int load(Path scripts, Object event, Object console) throws IOException {
        Path directory = scripts.resolve("human_factors_engineering");
        if (!Files.isDirectory(directory)) throw new IOException("Missing " + directory);
        Context cx = new ContextFactory().enter();
        int count = 0;
        try (var files = Files.walk(scripts)) {
            for (Path path : files.filter(p -> p.toString().endsWith(".js")).sorted().toList()) {
                String source = Files.readString(path);
                if (!path.startsWith(directory)) {
                    if (source.contains("MachineInteractionEvents")) throw new IOException("Use /reload for " + path);
                    continue;
                }
                if (HEADER.matcher(source).find()) throw new IOException("Use /reload for " + path);
                try {
                    var scope = cx.initSafeStandardObjects();
                    ScriptableObject.putProperty(scope, "console", cx.javaToJS(console, scope), cx);
                    ScriptableObject.putProperty(scope, "__hfeEvent", cx.javaToJS(event, scope), cx);
                    cx.evaluateString(scope, SETUP, "hfe-init", 1, null);
                    cx.evaluateString(scope, source, path.toString(), 1, null);
                    cx.evaluateString(scope, "listeners.forEach(fn => fn(__hfeEvent))", "hfe-configure", 1, null);
                    count++;
                } catch (RuntimeException error) {
                    throw new IOException(path + ": " + error.getMessage(), error);
                }
            }
        }
        return count;
    }
}
