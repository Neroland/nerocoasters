package za.co.neroland.nerocoasters.colony;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.testkit.Resources;

/**
 * The Fairground for NeroColonies keeps that mod's rules for buildings of other mods, and places nothing that runs a
 * ride. {@code tools/gen_colony_blueprints.py --check} looks closer at its shape.
 */
class ColonyBlueprintsTest {

    private static final Path DATA = Resources.data().resolve("nerocolonies");
    private static final String OWN = "nerocoasters:";
    /** Blocks without an owner, a block entity or a task. */
    private static final Set<String> SAFE = Set.of("nerocoasters:steel_support", "nerocoasters:timber_support",
            "nerocoasters:queue_fence", "nerocoasters:show_light");
    private static final Set<String> CORE = Set.of("nerolandcore:nero_alloy_block", "nerolandcore:starsteel_block",
            "nerolandcore:plasma_glass_block", "nerolandcore:void_crystal_block", "nerolandcore:ferronickel_block",
            "nerolandcore:iridium_block");
    private static final String AIR = "minecraft:air";

    private static JsonObject level(int level) {
        return Resources.object(DATA.resolve("blueprints/fairground_" + level + ".json"));
    }

    private static String id(String state) {
        return state.contains("[") ? state.substring(0, state.indexOf('[')) : state;
    }

    @Test
    void onlySafeBlocks() {
        assertEquals(3, Resources.jsonFiles(DATA.resolve("blueprints")).size());
        for (int level = 1; level <= 3; level++) {
            for (Map.Entry<String, JsonElement> entry : level(level).getAsJsonObject("palette").entrySet()) {
                String state = entry.getValue().getAsString();
                String block = id(state);
                assertTrue(block.equals(AIR) || SAFE.contains(block) || CORE.contains(block), block);
                assertFalse(state.contains("ride=true") || state.contains("powered=true"), state);
            }
        }
    }

    @Test
    void theBillNamesItemsAndRises() {
        int before = 0;
        for (int level = 1; level <= 3; level++) {
            int sum = 0;
            boolean own = false;
            for (JsonElement e : level(level).getAsJsonArray("materials")) {
                String item = e.getAsJsonObject().get("item").getAsString();
                assertTrue(SAFE.contains(item) || CORE.contains(item), item);
                if (item.startsWith(OWN)) {
                    own = true;
                    assertTrue(Files.isRegularFile(Resources.assets().resolve("items/" + item.substring(OWN.length())
                            + ".json")), item);
                }
                sum += e.getAsJsonObject().get("count").getAsInt();
            }
            assertTrue(own && sum > before, "level " + level);
            before = sum;
        }
    }

    @Test
    void shapeAndNames() {
        JsonObject lang = Resources.lang();
        int width = 0;
        for (int level = 1; level <= 3; level++) {
            JsonObject json = level(level);
            assertTrue(lang.has(json.get("name").getAsString()));
            assertEquals(level, json.get("level").getAsInt());
            assertEquals(List.of("settled", "growing", "thriving").get(level - 1), json.get("stage").getAsString());
            assertEquals("[\"social\"]", json.get("roles").toString());
            assertEquals(level < 3 ? OWN + "fairground_" + (level + 1) : null,
                    json.has("upgrade_to") ? json.get("upgrade_to").getAsString() : null);
            JsonArray layers = json.getAsJsonArray("layers");
            JsonArray floor = layers.get(0).getAsJsonArray();
            int across = floor.get(0).getAsString().length();
            assertTrue(across > width && across <= 32 && floor.size() <= 32 && layers.size() <= 40);
            width = across;
            Map<Character, String> palette = new HashMap<>();
            json.getAsJsonObject("palette").entrySet()
                    .forEach(e -> palette.put(e.getKey().charAt(0), e.getValue().getAsString()));
            for (JsonElement layer : layers) {
                assertEquals(floor.size(), layer.getAsJsonArray().size());
                for (JsonElement row : layer.getAsJsonArray()) {
                    assertEquals(across, row.getAsString().length());
                    assertTrue(row.getAsString().chars().allMatch(c -> c == '.' || palette.containsKey((char) c)));
                }
            }
            for (JsonElement row : floor) {
                assertTrue(row.getAsString().chars().noneMatch(c -> c == '.' || AIR.equals(palette.get((char) c))));
            }
        }
    }

    @Test
    void everyLevelRaisesMorale() {
        JsonArray buildings = Resources.object(DATA.resolve("morale/fairground.json")).getAsJsonArray("buildings");
        assertEquals(3, buildings.size());
        for (int i = 0; i < 3; i++) {
            JsonObject entry = buildings.get(i).getAsJsonObject();
            assertEquals(OWN + "fairground_" + (i + 1), entry.get("building").getAsString());
            assertEquals(i + 2, entry.get("bonus").getAsInt());
        }
    }
}
