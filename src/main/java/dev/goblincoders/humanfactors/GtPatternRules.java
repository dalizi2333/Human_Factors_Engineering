package dev.goblincoders.humanfactors;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

// Applied to both the GT builder and its result. Never store per-pattern settings globally.
public interface GtPatternRules {
    List<Pattern> hfe$getExclusions();
    void hfe$setExclusions(List<Pattern> exclusions);

    default GtPatternRules hfeRedirectBlacklist(String... parts) {
        hfe$setExclusions(Arrays.stream(parts).map(WorkFaceRules::blockPattern).toList());
        return this;
    }
}
