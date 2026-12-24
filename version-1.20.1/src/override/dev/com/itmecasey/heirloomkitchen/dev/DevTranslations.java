package com.itmecasey.heirloomkitchen.dev;

import java.io.IOException;
import java.util.HashMap;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

/** The mod's words for a test server. */
public final class DevTranslations {
    private DevTranslations() {
    }

    /** A dedicated Forge server reads only the game's own words; this adds the mod's, as a client has them. */
    public static void add() {
        Language before = Language.getInstance();
        if (before.has("food.heirloomkitchen.sliced")) {
            return;
        }
        var mine = new HashMap<String, String>();
        try (var in = DevTranslations.class.getResourceAsStream("/assets/heirloomkitchen/lang/en_us.json")) {
            Language.loadFromJson(in, mine::put);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        Language.inject(new Language() {
            @Override
            public String getOrDefault(String key, String fallback) {
                return mine.containsKey(key) ? mine.get(key) : before.getOrDefault(key, fallback);
            }

            @Override
            public boolean has(String key) {
                return mine.containsKey(key) || before.has(key);
            }

            @Override
            public boolean isDefaultRightToLeft() {
                return before.isDefaultRightToLeft();
            }

            @Override
            public FormattedCharSequence getVisualOrder(FormattedText text) {
                return before.getVisualOrder(text);
            }
        });
    }
}
