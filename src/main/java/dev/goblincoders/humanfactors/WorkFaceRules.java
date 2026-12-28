package dev.goblincoders.humanfactors;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import dev.goblincoders.humanfactors.MekanismBoundingBlockRule.Definition;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

final class WorkFaceRules {
    private static final Rule DEFAULT = new Rule(Mode.FACES, List.of());
    private static final Rule TOP = new Rule(Mode.FACES, List.of(Face.parse("up")));
    private static final Rule FRONT_TOP = new Rule(Mode.FACES, List.of(Face.parse("front_top")));
    private static final Rule GRINDSTONE = new Rule(Mode.GRINDSTONE,
            List.of(Face.FRONT, Face.parse("up"), Face.parse("back")));
    private static final Rules EMPTY = new Rules(Map.of(), Map.of(), Map.of(), Map.of(), Map.of(), Map.of());
    private static volatile Rules active = EMPTY;

    private record Rules(Map<ResourceLocation, Rule> faces, Map<ResourceLocation, List<Pattern>> menuAccess,
                         Map<ResourceLocation, Definition> mekanismPositions,
                         Map<ResourceLocation, Definition> panelPositions, Map<ResourceLocation, Definition> iePositions,
                         Map<ResourceLocation, List<Pattern>> gtRedirectExclusions) {}

    private WorkFaceRules() {}

    static void clear() {
        active = EMPTY;
    }

    static Rule forBlock(ResourceLocation id) {
        return forBlock(id, false);
    }

    static Rule forBlock(ResourceLocation id, boolean gtIoPart) {
        if (id == null) return DEFAULT;
        Rule override = active.faces.get(id);
        if (override != null) return override;
        if (gtIoPart) return TOP;
        // Script reloads replace only the overrides. Vanilla stations also work without KubeJS.
        if (!"minecraft".equals(id.getNamespace())) return DEFAULT;
        return switch (id.getPath()) {
            case "stonecutter", "anvil", "chipped_anvil", "damaged_anvil" -> TOP;
            case "loom", "lectern" -> FRONT_TOP;
            case "grindstone" -> GRINDSTONE;
            default -> DEFAULT;
        };
    }

    static boolean hasRule(ResourceLocation id) {
        return id != null && active.faces.containsKey(id);
    }

    static boolean allowsMenu(ResourceLocation host, ResourceLocation clicked) {
        List<Pattern> allowed = host == null ? null : active.menuAccess.get(host);
        return allowed == null || (clicked != null && allowed.stream()
                .anyMatch(pattern -> pattern.matcher(clicked.toString()).matches()));
    }

    static boolean blocksGtRedirect(ResourceLocation controller, ResourceLocation clicked) {
        var exclusions = active.gtRedirectExclusions.get(controller);
        return exclusions != null && exclusions.stream().anyMatch(p -> p.matcher(clicked.toString()).matches());
    }

    static Definition mekanismPosition(ResourceLocation host) {
        return host == null ? null : active.mekanismPositions.get(host);
    }

    static Definition panelPosition(ResourceLocation host) {
        return host == null ? null : active.panelPositions.get(host);
    }

    static Definition iePosition(ResourceLocation host) {
        return host == null ? null : active.iePositions.get(host);
    }

    static Pattern blockPattern(String value) {
        if (value == null || !value.matches("[a-z0-9_.*-]+:[a-z0-9_./*-]+")) {
            throw new IllegalArgumentException("Invalid block ID or wildcard: " + value);
        }
        return Pattern.compile(value.replace(".", "\\.").replace("*", ".*"));
    }

    // A top work surface may require standing on a specific side of the machine.
    record OperationFace(Direction face, Direction topFrom, double feetOffsetY) {
        OperationFace(Direction face, Direction topFrom) { this(face, topFrom, 0); }
        OperationFace(Direction face) { this(face, null); }
    }

    private enum Mode { FACES, CLICKED, GRINDSTONE }

    record Rule(Mode mode, List<Face> faces) {
        boolean clickedFace() { return mode == Mode.CLICKED; }
        boolean grindstone(BlockState state) {
            return mode == Mode.GRINDSTONE && state.hasProperty(BlockStateProperties.ATTACH_FACE)
                    && state.hasProperty(BlockStateProperties.HORIZONTAL_FACING);
        }
        boolean usesFront() { return faces.isEmpty() || faces.stream().anyMatch(Front.class::isInstance); }
        boolean proneTop() { return faces.size() == 1 && faces.get(0) == Face.PRONE_TOP; }

        List<OperationFace> resolve(BlockState state, Direction nativeFront) {
            List<OperationFace> result = new ArrayList<>(faces.size());
            for (Face face : faces) {
                OperationFace resolved = face.resolve(state, nativeFront);
                if (resolved != null && !result.contains(resolved)) result.add(resolved);
            }
            return result;
        }
    }

    private record Front(double offset) implements Face {
        Front {
            if (!Double.isFinite(offset)) throw new IllegalArgumentException("Expected a finite front height offset");
        }

        @Override
        public OperationFace resolve(BlockState state, Direction front) {
            return new OperationFace(front, null, front.getAxis().isHorizontal() ? offset : 0);
        }
    }

    @FunctionalInterface
    private interface Face {
        OperationFace resolve(BlockState state, Direction nativeFront);

        Face PRONE_TOP = (state, front) -> new OperationFace(Direction.UP);
        Face FRONT = new Front(0);

        static OperationFace topFrom(Direction side) {
            return new OperationFace(Direction.UP, side.getAxis().isHorizontal() ? side : null);
        }

        static Face parse(String name) {
            if ("slab_top".equals(name)) return (state, front) -> new OperationFace(Direction.UP, null,
                    state.hasProperty(BlockStateProperties.SLAB_TYPE)
                            && state.getValue(BlockStateProperties.SLAB_TYPE) == SlabType.BOTTOM ? -0.5 : 0);
            if (name != null && name.startsWith("front:")) {
                return new Front(Double.parseDouble(name.substring("front:".length())));
            }
            if ("front_top".equals(name)) return (state, front) -> topFrom(front);
            if ("back_top".equals(name)) return (state, front) -> topFrom(front.getOpposite());
            if ("back".equals(name)) return (state, front) -> new OperationFace(front.getOpposite());
            if ("left".equals(name)) return (state, front) ->
                    front.getAxis().isHorizontal() ? new OperationFace(front.getCounterClockWise()) : null;
            if ("right".equals(name)) return (state, front) ->
                    front.getAxis().isHorizontal() ? new OperationFace(front.getClockWise()) : null;
            if ("prone_top".equals(name)) return PRONE_TOP;
            if ("front".equals(name)) {
                return FRONT;
            }
            if (name != null && name.matches("property:[a-z0-9_]+")) {
                String propertyName = name.substring("property:".length());
                return (state, nativeFront) -> {
                    var property = state.getBlock().getStateDefinition().getProperty(propertyName);
                    return property != null && state.getValue(property) instanceof Direction direction ? new OperationFace(direction) : null;
                };
            }
            Direction fixed = name == null ? null : Direction.byName(name);
            if (fixed == null) {
                throw new IllegalArgumentException("Unknown work face '" + name
                        + "'. Expected front, front:<offset>, back, left, right, front_top, back_top, slab_top, prone_top, perpendicular_to_front, a direction, or property:<direction_property>.");
            }
            return (state, nativeFront) -> new OperationFace(fixed);
        }
    }

    static final class Builder {
        private final Map<ResourceLocation, List<Pattern>> exactGtExclusions = new HashMap<>();
        private final Map<ResourceLocation, List<Pattern>> wildcardGtExclusions = new HashMap<>();

        void setGtRedirectBlacklist(String controller, String... parts) {
            register(controller, Arrays.stream(parts).map(WorkFaceRules::blockPattern).toList(),
                    exactGtExclusions, wildcardGtExclusions);
        }

        private final Map<ResourceLocation, Rule> exact = new HashMap<>();
        private final Map<ResourceLocation, Rule> wildcards = new HashMap<>();
        private final Map<ResourceLocation, List<Pattern>> exactMenuAccess = new HashMap<>();
        private final Map<ResourceLocation, List<Pattern>> wildcardMenuAccess = new HashMap<>();
        private final Map<ResourceLocation, Definition> exactMekanismPositions = new HashMap<>();
        private final Map<ResourceLocation, Definition> wildcardMekanismPositions = new HashMap<>();

        private final Map<ResourceLocation, Definition> exactPanels = new HashMap<>();
        private final Map<ResourceLocation, Definition> wildcardPanels = new HashMap<>();
        private final Map<ResourceLocation, Definition> exactIE = new HashMap<>();
        private final Map<ResourceLocation, Definition> wildcardIE = new HashMap<>();

        void setPanelPosition(String host, Definition definition) {
            register(host, definition, exactPanels, wildcardPanels);
        }

        void setIEPosition(String host, Definition definition) {
            register(host, definition, exactIE, wildcardIE);
        }

        void set(String pattern, String... faces) {
            if (faces == null || faces.length == 0) {
                throw new IllegalArgumentException("Specify at least one work face for " + pattern);
            }
            if (faces.length > 1 && Arrays.asList(faces).contains("prone_top")) {
                throw new IllegalArgumentException("prone_top must be the only work face");
            }
            List<Face> selectors = new ArrayList<>();
            for (String name : faces) {
                if ("perpendicular_to_front".equals(name)) {
                    // Resolve against the live axis, including machines installed vertically.
                    for (Direction side : Direction.values()) {
                        selectors.add((state, front) -> side.getAxis() != front.getAxis() ? new OperationFace(side) : null);
                    }
                } else {
                    selectors.add(Face.parse(name));
                }
            }
            register(pattern, new Rule(Mode.FACES, List.copyOf(selectors)), exact, wildcards);
        }

        void setFrontHeightOffsets(String pattern, double... offsets) {
            if (offsets.length == 0 || !Arrays.stream(offsets).allMatch(Double::isFinite)) {
                throw new IllegalArgumentException("Expected finite front height offsets for " + pattern);
            }
            register(pattern, new Rule(Mode.FACES, Arrays.stream(offsets).distinct().<Face>mapToObj(Front::new).toList()),
                    exact, wildcards);
        }

        void useGrindstone(String pattern) {
            register(pattern, GRINDSTONE, exact, wildcards);
        }

        void useClickedFace(String pattern) {
            register(pattern, new Rule(Mode.CLICKED, List.of()), exact, wildcards);
        }

        void setMenuAccess(String host, String... clickedBlocks) {
            register(host, Arrays.stream(clickedBlocks).map(WorkFaceRules::blockPattern).toList(),
                    exactMenuAccess, wildcardMenuAccess);
        }

        void setMekanismPosition(String host, Definition position) {
            register(host, position, exactMekanismPositions, wildcardMekanismPositions);
        }

        private static <T> void register(String pattern, T rule, Map<ResourceLocation, T> exact,
                                         Map<ResourceLocation, T> wildcards) {
            Pattern glob = blockPattern(pattern);
            if (!pattern.contains("*")) {
                exact.put(ResourceLocation.parse(pattern), rule);
                return;
            }
            // Expand globs on reload so interaction and arrival checks only need a map lookup.
            for (ResourceLocation id : BuiltInRegistries.BLOCK.keySet()) {
                if (glob.matcher(id.toString()).matches()) {
                    wildcards.put(id, rule);
                }
            }
        }

        void publish() {
            active = new Rules(merge(wildcards, exact), merge(wildcardMenuAccess, exactMenuAccess),
                    merge(wildcardMekanismPositions, exactMekanismPositions),
                    merge(wildcardPanels, exactPanels), merge(wildcardIE, exactIE),
                    merge(wildcardGtExclusions, exactGtExclusions));
        }

        private static <T> Map<ResourceLocation, T> merge(Map<ResourceLocation, T> wildcards,
                                                         Map<ResourceLocation, T> exact) {
            Map<ResourceLocation, T> rules = new HashMap<>(wildcards);
            rules.putAll(exact);
            return Map.copyOf(rules);
        }
    }
}
