package za.co.neroland.nerocoasters.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import javax.imageio.ImageIO;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocoasters.ride.Family;
import za.co.neroland.nerocoasters.testkit.Resources;

/** Every block and item has all of its files, and every file they name is there. */
class AssetsTest {

    private static final String NS = "nerocoasters";

    /** Every block id. */
    private static final List<String> BLOCKS =
            List.of("track_node", "track_piece", "power_inlet", "ride_generator", "control_desk", "ride_designer",
                    "steel_support", "timber_support", "entrance_gate", "exit_gate", "queue_fence", "ride_sign",
                    "track_sensor", "ride_camera", "photo_booth", "fog_jet", "flame_jet", "confetti_cannon", "show_light",
                    "ride_speaker", "carousel", "sky_wheel", "star_flyer", "drop_tower");

    /** What stands up, lies on its back or hangs: anything bolted to a block from any side. */
    private static final List<String> EFFECTS = List.of("fog_jet", "flame_jet", "confetti_cannon", "show_light", "ride_speaker");

    /** Never crafted: it only ever comes out of a Photo Booth. */
    private static final String PHOTO = "ride_photo";

    /** Every item id: the items of the blocks that have one, then the plain items. */
    private static final List<String> ITEMS = List.of("track_node", "power_inlet", "ride_generator", "control_desk",
            "ride_designer", "steel_support", "timber_support", "track_wrench", "timber_track", "steel_track",
            "alloy_track", "starsteel_track", "mine_train_car", "timber_car", "steel_car", "spinner_car", "inverted_car",
            "wing_car", "single_rail_car", "mag_car", "builder_cart", "entrance_gate", "exit_gate",
            "queue_fence", "ride_sign", "track_sensor", "ride_camera", "photo_booth", "fog_jet", "flame_jet",
            "confetti_cannon", "show_light", "ride_speaker", "carousel", "sky_wheel", "star_flyer", "drop_tower",
            "ride_blueprint", PHOTO);

    private static final Path ASSETS = Resources.assets();
    private static final Path MAIN = ASSETS.getParent().getParent();
    private static final Path NEWER = MAIN.resolveSibling("resources-26.3");

    @Test
    void everyBlockstateLeadsToModelsAndTextures() {
        Set<String> states = names(ASSETS.resolve("blockstates"));
        assertEquals(new HashSet<>(BLOCKS), states, "one blockstate file for each block");
        for (String block : BLOCKS) {
            JsonObject file = Resources.object(ASSETS.resolve("blockstates/" + block + ".json"));
            List<JsonElement> shown = new ArrayList<>();
            if (file.has("multipart")) {
                file.getAsJsonArray("multipart").forEach(part -> shown.add(part.getAsJsonObject().get("apply")));
            } else {
                file.getAsJsonObject("variants").entrySet().forEach(variant -> shown.add(variant.getValue()));
            }
            assertFalse(shown.isEmpty(), block + " shows nothing");
            shown.forEach(model -> checkModel(model.getAsJsonObject().get("model").getAsString(), true));
        }
    }

    @Test
    void machinesTurnToAllFourSides() {
        for (String block : List.of("power_inlet", "ride_generator", "control_desk", "entrance_gate", "exit_gate",
                "track_sensor", "ride_camera")) {
            JsonObject variants =
                    Resources.object(ASSETS.resolve("blockstates/" + block + ".json")).getAsJsonObject("variants");
            assertEquals(8, variants.size(), block + ": four sides, on and off");
            for (String facing : List.of("north", "east", "south", "west")) {
                long count = variants.keySet().stream().filter(k -> k.startsWith("facing=" + facing + ",")).count();
                assertEquals(2, count, block + " facing " + facing);
            }
        }
    }

    @Test
    void effectsPointAllSixWaysAndChangeWithTheirSignal() {
        for (String block : EFFECTS) {
            JsonObject variants =
                    Resources.object(ASSETS.resolve("blockstates/" + block + ".json")).getAsJsonObject("variants");
            assertEquals(block.equals("show_light") ? 6 * 2 * 16 : 6 * 2, variants.size(), block);
            for (String facing : List.of("up", "down", "north", "east", "south", "west")) {
                assertTrue(variants.keySet().stream().anyMatch(k -> k.contains("facing=" + facing + ",powered=true")),
                        block + " facing " + facing);
            }
        }
    }

    @Test
    void queuePostsJoinUp() {
        for (String kind : List.of("block", "item")) {
            assertTrue(values(MAIN.resolve("data/minecraft/tags/" + kind + "/fences.json")).contains(NS + ":queue_fence"));
        }
    }

    @Test
    void whatRidesAlongIsSmall() {
        for (String tag : List.of("guests", "passengers")) {
            JsonArray mobs = Resources.object(Resources.data().resolve("tags/entity_type/" + tag + ".json"))
                    .getAsJsonArray("values");
            assertFalse(mobs.isEmpty(), tag);
            for (JsonElement mob : mobs) {
                String id = mob.isJsonObject() ? mob.getAsJsonObject().get("id").getAsString() : mob.getAsString();
                boolean everywhere = id.startsWith("minecraft:") && !id.equals("minecraft:armadillo");
                assertEquals(everywhere, !mob.isJsonObject(), id + " has to be optional where it may be missing");
                assertFalse(List.of("minecraft:horse", "minecraft:iron_golem", "minecraft:warden", "minecraft:wither",
                        "minecraft:ravager", "minecraft:camel").contains(id), id + " does not fit in a car");
            }
        }
    }

    @Test
    void designersAndBasesTurnAndARidesSupportIsNotDrawnAsABlock() {
        JsonObject designer = Resources.object(ASSETS.resolve("blockstates/ride_designer.json")).getAsJsonObject("variants");
        assertEquals(Set.of("facing=north", "facing=east", "facing=south", "facing=west"), designer.keySet());
        for (String base : List.of("carousel", "sky_wheel", "star_flyer", "drop_tower")) {
            assertEquals(designer.keySet(), Resources.object(ASSETS.resolve("blockstates/" + base + ".json"))
                    .getAsJsonObject("variants").keySet(), base);
        }
        for (String post : List.of("steel_support", "timber_support")) {
            JsonObject support = Resources.object(ASSETS.resolve("blockstates/" + post + ".json")).getAsJsonObject("variants");
            assertEquals(Set.of("ride=false", "ride=true"), support.keySet());
            String drawn = support.getAsJsonObject("ride=true").get("model").getAsString();
            assertFalse(Resources.object(ASSETS.resolve("models/" + drawn.substring(NS.length() + 1) + ".json"))
                    .has("elements"), "the ride draws its own supports");
        }
    }

    @Test
    void everyItemHasADefinitionAndAModel() {
        assertEquals(new HashSet<>(ITEMS), names(ASSETS.resolve("items")), "one item definition for each item");
        assertEquals(new HashSet<>(ITEMS), names(ASSETS.resolve("models/item")), "one item model for each item");
        for (String item : ITEMS) {
            JsonObject model = Resources.object(ASSETS.resolve("items/" + item + ".json")).getAsJsonObject("model");
            assertEquals("minecraft:model", model.get("type").getAsString(), item);
            assertEquals(NS + ":item/" + item, model.get("model").getAsString(), item);
            checkModel(NS + ":item/" + item, false);
        }
    }

    @Test
    void everyTextureIsAReadableSquare() throws IOException {
        for (Path png : files(ASSETS.resolve("textures"), ".png")) {
            BufferedImage image = ImageIO.read(png.toFile());
            assertNotNull(image, png + " does not decode");
            // textures/entity holds the sheet that the track and the trains are drawn with.
            int size = png.getParent().endsWith("entity") ? 256 : 16;
            assertEquals(size, image.getWidth(), png.toString());
            assertEquals(size, image.getHeight(), png.toString());
        }
    }

    @Test
    void noTextureIsLeftUnused() throws IOException {
        Set<String> used = new HashSet<>();
        for (Path model : Resources.jsonFiles(ASSETS.resolve("models"))) {
            JsonObject textures = Resources.object(model).getAsJsonObject("textures");
            if (textures != null) {
                textures.entrySet().forEach(e -> used.add(e.getValue().getAsString()));
            }
        }
        Path root = ASSETS.resolve("textures");
        for (Path png : files(root, ".png")) {
            String name = root.relativize(png).toString().replace('\\', '/').replace(".png", "");
            assertTrue(name.equals("entity/ride") || used.contains(NS + ":" + name), name + " is used by no model");
        }
    }

    @Test
    void everyBlockHasALootTableInBothFormats() {
        for (Path root : List.of(MAIN, NEWER)) {
            Path tables = root.resolve("data/" + NS + "/loot_table/blocks");
            assertEquals(new HashSet<>(BLOCKS), names(tables), "loot tables under " + root.getFileName());
            for (String block : BLOCKS) {
                JsonObject table = Resources.object(tables.resolve(block + ".json"));
                assertEquals("minecraft:block", table.get("type").getAsString());
                JsonObject pool = table.getAsJsonArray("pools").get(0).getAsJsonObject();
                assertEquals(root == NEWER, pool.has("condition"), block + ": the newer format has one condition");
                assertEquals(root == MAIN, pool.has("conditions"), block + ": the older format has a list");
                String drop = pool.getAsJsonArray("entries").get(0).getAsJsonObject().get("name").getAsString();
                String expected = block.equals("track_piece") ? "steel_track" : block;
                assertEquals(NS + ":" + expected, drop, block);
            }
        }
    }

    @Test
    void everyItemHasARecipeAndItsUnlock() {
        Path recipes = Resources.data().resolve("recipe");
        List<String> crafted = ITEMS.stream().filter(item -> !item.equals(PHOTO)).toList();
        assertEquals(new HashSet<>(crafted), names(recipes), "one recipe for each item but the photo");
        Set<String> unlocked = new HashSet<>();
        for (Path file : Resources.jsonFiles(Resources.data().resolve("advancement/recipes"))) {
            JsonArray rewards = Resources.object(file).getAsJsonObject("rewards").getAsJsonArray("recipes");
            rewards.forEach(r -> unlocked.add(r.getAsString()));
        }
        for (String item : crafted) {
            JsonObject recipe = Resources.object(recipes.resolve(item + ".json"));
            assertEquals(NS + ":" + item, recipe.getAsJsonObject("result").get("id").getAsString());
            Set<Character> used = new HashSet<>();
            recipe.getAsJsonArray("pattern").forEach(row -> row.getAsString().chars().forEach(c -> used.add((char) c)));
            used.remove(' ');
            for (char symbol : used) {
                assertTrue(recipe.getAsJsonObject("key").has(String.valueOf(symbol)), item + " key " + symbol);
            }
            assertTrue(unlocked.contains(NS + ":" + item), item + " is never unlocked in the recipe book");
        }
    }

    @Test
    void aFirstRideIsCheap() {
        JsonObject recipe = Resources.object(Resources.data().resolve("recipe/steel_track.json"));
        int iron = 0;
        for (JsonElement row : recipe.getAsJsonArray("pattern")) {
            iron += (int) row.getAsString().chars().filter(c -> c == 'I').count();
        }
        assertEquals("minecraft:iron_ingot", recipe.getAsJsonObject("key").get("I").getAsString());
        int count = recipe.getAsJsonObject("result").get("count").getAsInt();
        assertTrue(count >= iron * 4, "at least four Steel Track for an iron ingot");
    }

    @Test
    void everyFamilyHasItsTrackCarAndSupport() {
        for (Family family : Family.values()) {
            String car = family.id() + "_car";
            String track = family.material().id() + "_track";
            assertTrue(ITEMS.contains(car) && ITEMS.contains(track), family.id());
            JsonObject lang = Resources.lang();
            for (String item : List.of(car, track)) {
                assertTrue(lang.has("item." + NS + "." + item + ".tooltip"), item + " says nothing about itself");
            }
        }
    }

    @Test
    void theFirstFamiliesAndTheParkTakeVanillaMaterials() {
        for (String item : List.of("steel_track", "timber_track", "steel_support", "timber_support", "steel_car",
                "mine_train_car", "timber_car", "spinner_car", "entrance_gate", "exit_gate", "queue_fence", "ride_sign",
                "track_sensor", "ride_camera", "photo_booth", "fog_jet", "flame_jet", "confetti_cannon", "show_light",
                "ride_speaker", "ride_blueprint")) {
            JsonObject key = Resources.object(Resources.data().resolve("recipe/" + item + ".json")).getAsJsonObject("key");
            key.entrySet().forEach(e -> assertTrue(e.getValue().getAsString().replace("#", "").startsWith("minecraft:"),
                    item + " needs " + e.getValue()));
        }
    }

    @Test
    void everySoundIsVanillasAndHasASubtitle() {
        JsonObject sounds = Resources.object(ASSETS.resolve("sounds.json"));
        for (String id : List.of("rolling_steel", "rolling_wood", "rolling_mag", "lift_chain", "brake_hiss", "ride_wind",
                "launch_whoosh", "cable_hum", "booster_wheels", "block_clunk", "track_drops", "track_motor", "gate_open",
                "camera_flash", "confetti", "fog", "flame", "tune_0", "tune_1", "tune_2", "tune_3", "tune_4", "tune_5",
                "tune_6", "tune_7", "flat_hum", "flat_clank", "flat_drop", "flat_catch", "flat_bars", "organ",
                "organ_bass")) {
            JsonObject sound = sounds.getAsJsonObject(id);
            assertNotNull(sound, id);
            assertTrue(Resources.lang().has(sound.get("subtitle").getAsString()), id + " has no subtitle");
            JsonObject played = sound.getAsJsonArray("sounds").get(0).getAsJsonObject();
            assertTrue(played.get("name").getAsString().startsWith("minecraft:"), id);
            assertEquals("event", played.get("type").getAsString(), id);
        }
    }

    @Test
    void everyIdHasAName() {
        JsonObject lang = Resources.lang();
        for (String block : BLOCKS) {
            assertTrue(lang.has("block." + NS + "." + block), "no name for block " + block);
        }
        for (String item : ITEMS) {
            assertTrue(lang.has("item." + NS + "." + item) || lang.has("block." + NS + "." + item),
                    "no name for item " + item);
        }
    }

    @Test
    void tagsNameOnlyKnownIds() {
        Path data = MAIN.resolve("data");
        for (String block : BLOCKS) {
            String tool = block.equals("timber_support") ? "axe" : "pickaxe";
            assertTrue(values(data.resolve("minecraft/tags/block/mineable/" + tool + ".json")).contains(NS + ":" + block),
                    block + " is not mined with " + tool);
        }
        Set<String> highlighted = new HashSet<>();
        for (Path file : Resources.jsonFiles(data.resolve("neroland/tags/item/highlight"))) {
            for (String id : values(file)) {
                assertTrue(highlighted.add(id), id + " is in two highlight groups");
            }
        }
        Set<String> items = new HashSet<>();
        ITEMS.forEach(item -> items.add(NS + ":" + item));
        assertEquals(items, highlighted, "every item is in one highlight group");
    }

    /** Follows a model and its parents within this mod, and checks every texture it names. */
    private static void checkModel(String id, boolean block) {
        if (!id.startsWith(NS + ":")) {
            return;
        }
        Path file = ASSETS.resolve("models/" + id.substring(NS.length() + 1) + ".json");
        assertTrue(Files.isRegularFile(file), "missing model " + id);
        JsonObject model = Resources.object(file);
        JsonObject textures = model.getAsJsonObject("textures");
        Set<String> keys = new HashSet<>();
        if (textures != null) {
            for (Map.Entry<String, JsonElement> texture : textures.entrySet()) {
                keys.add(texture.getKey());
                String name = texture.getValue().getAsString();
                assertTrue(name.startsWith(NS + ":"), id + " names a texture of another mod: " + name);
                Path png = ASSETS.resolve("textures/" + name.substring(NS.length() + 1) + ".png");
                assertTrue(Files.isRegularFile(png), id + " names the missing texture " + name);
            }
        }
        if (block) {
            assertTrue(keys.contains("particle"), id + " has no particle texture");
        }
        if (model.has("elements")) {
            for (JsonElement element : model.getAsJsonArray("elements")) {
                for (Map.Entry<String, JsonElement> face : element.getAsJsonObject().getAsJsonObject("faces").entrySet()) {
                    String key = face.getValue().getAsJsonObject().get("texture").getAsString();
                    assertTrue(key.startsWith("#") && keys.contains(key.substring(1)), id + " uses the unknown " + key);
                }
            }
        }
        if (model.has("parent")) {
            checkModel(model.get("parent").getAsString(), false);
        }
    }

    private static Set<String> values(Path tag) {
        Set<String> out = new HashSet<>();
        Resources.object(tag).getAsJsonArray("values").forEach(v -> out.add(v.getAsString()));
        return out;
    }

    private static Set<String> names(Path dir) {
        Set<String> out = new HashSet<>();
        for (Path file : Resources.jsonFiles(dir)) {
            out.add(file.getFileName().toString().replace(".json", ""));
        }
        return out;
    }

    private static List<Path> files(Path dir, String suffix) throws IOException {
        try (Stream<Path> walk = Files.walk(dir)) {
            return walk.filter(p -> p.toString().endsWith(suffix)).sorted().toList();
        }
    }
}
