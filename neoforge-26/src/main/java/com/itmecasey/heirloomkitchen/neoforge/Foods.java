package com.itmecasey.heirloomkitchen.neoforge;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.heirloomkitchen.ModInfo;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/** The default food values in {@code foods.json}, which scripts/gen_data.py writes from docs/RECIPES.md. */
public final class Foods {
    public record Food(boolean drink, int hunger, double saturation, double minutes, String buffs, boolean alcohol, String container) {
    }

    private static Map<String, Food> foods;

    private Foods() {
    }

    public static synchronized Map<String, Food> all() {
        if (foods == null) {
            Map<String, Food> read = new LinkedHashMap<>();
            String path = "/assets/" + ModInfo.ID + "/foods.json";
            try (InputStream in = Foods.class.getResourceAsStream(path);
                    Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                for (var entry : JsonParser.parseReader(reader).getAsJsonObject().entrySet()) {
                    JsonObject food = entry.getValue().getAsJsonObject();
                    read.put(entry.getKey(), new Food(food.get("drink").getAsBoolean(), food.get("hunger").getAsInt(),
                            food.get("saturation").getAsDouble(), food.get("minutes").getAsDouble(), food.get("buffs").getAsString(),
                            food.get("alcohol").getAsBoolean(), food.has("container") ? food.get("container").getAsString() : null));
                }
            } catch (IOException | NullPointerException e) {
                throw new IllegalStateException("cannot read " + path, e);
            }
            foods = read;
        }
        return foods;
    }
}
