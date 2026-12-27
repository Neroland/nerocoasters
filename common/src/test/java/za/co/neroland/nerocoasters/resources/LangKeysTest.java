package za.co.neroland.nerocoasters.resources;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.design.Part;
import za.co.neroland.nerocoasters.design.Presets;
import za.co.neroland.nerocoasters.design.Problem;
import za.co.neroland.nerocoasters.ride.Dispatch;

/** Every complete lang key written in the sources is in {@code en_us.json}. */
class LangKeysTest {

    private static final Pattern LITERAL = Pattern.compile(
            "\"((?:screen|tooltip|block|item|itemGroup)\\.nerocoasters[a-z0-9_.]*[a-z0-9_]|nerocoasters\\.[a-z0-9_.]*[a-z0-9_])\"");
    /** A screen's own prefix, and the short keys it adds to it with {@code say("...")}. */
    private static final Pattern PREFIX = Pattern.compile("String [A-Za-z]+ = \"(nerocoasters\\.[a-z0-9_.]+\\.)\"");
    private static final Pattern SAY = Pattern.compile("(?<![.\\w])say\\(\"([a-z0-9_.]*[a-z0-9_])\"[,)]");
    private static final Pattern JSON_KEY = Pattern.compile("^\\s*\"([^\"]+)\"\\s*:", Pattern.MULTILINE);

    private static Path root() {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null && !Files.isDirectory(dir.resolve("common/src/main/resources"))) {
            dir = dir.getParent();
        }
        if (dir == null) {
            throw new IllegalStateException("repository root not found");
        }
        return dir;
    }

    private static Set<String> langKeys(Path root) throws IOException {
        String json = Files.readString(root.resolve("common/src/main/resources/assets/nerocoasters/lang/en_us.json"),
                StandardCharsets.UTF_8);
        Set<String> keys = new HashSet<>();
        Matcher m = JSON_KEY.matcher(json);
        while (m.find()) {
            keys.add(m.group(1));
        }
        return keys;
    }

    @Test
    void everyKeyInTheSourcesIsTranslated() throws IOException {
        Path root = root();
        Set<String> keys = langKeys(root);
        Set<String> missing = new TreeSet<>();
        try (Stream<Path> files = Files.walk(root.resolve("common/src/main/java"))) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                Matcher m = LITERAL.matcher(Files.readString(file, StandardCharsets.UTF_8));
                while (m.find()) {
                    if (!keys.contains(m.group(1))) {
                        missing.add(m.group(1));
                    }
                }
            }
        }
        assertTrue(missing.isEmpty(), "missing lang keys: " + missing);
    }

    @Test
    void everyShortKeyOfAScreenIsTranslated() throws IOException {
        Path root = root();
        Set<String> keys = langKeys(root);
        Set<String> missing = new TreeSet<>();
        try (Stream<Path> files = Files.walk(root.resolve("common/src/main/java"))) {
            for (Path file : files.filter(p -> p.toString().endsWith("Screen.java")).toList()) {
                String source = Files.readString(file, StandardCharsets.UTF_8);
                Set<String> prefixes = new HashSet<>();
                PREFIX.matcher(source).results().forEach(r -> prefixes.add(r.group(1)));
                SAY.matcher(source).results().map(r -> r.group(1))
                        .filter(k -> prefixes.stream().noneMatch(p -> keys.contains(p + k)))
                        .forEach(k -> missing.add(file.getFileName() + ": " + k));
            }
        }
        assertTrue(missing.isEmpty(), "missing lang keys: " + missing);
    }

    @Test
    void everyWayToSendATrainIsTranslated() throws IOException {
        Set<String> wanted = new TreeSet<>();
        for (Dispatch dispatch : Dispatch.values()) {
            wanted.add("nerocoasters.dispatch." + dispatch.id());
        }
        wanted.removeAll(langKeys(root()));
        assertTrue(wanted.isEmpty(), "missing lang keys: " + wanted);
    }

    @Test
    void everythingADesignerNamesIsTranslated() throws IOException {
        Set<String> wanted = new TreeSet<>();
        for (Part part : Part.values()) {
            wanted.add("nerocoasters.part." + part.id());
            wanted.add("nerocoasters.part." + part.id() + ".hint");
        }
        for (Problem problem : Problem.values()) {
            wanted.add("nerocoasters.problem." + problem.id());
        }
        for (String preset : Presets.IDS) {
            wanted.add("nerocoasters.preset." + preset);
            wanted.add("nerocoasters.preset." + preset + ".hint");
        }
        wanted.removeAll(langKeys(root()));
        assertTrue(wanted.isEmpty(), "missing lang keys: " + wanted);
    }
}
