package com.recircle.classify;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * The names in ai/items.csv in every language. The app fills in a post's title with one of them, in the
 * giver's language, so a title that is still such a name can be shown to others in theirs.
 */
@Component
public class ItemNames {
    private final Map<String, Map<String, String>> byName = new HashMap<>();

    ItemNames() throws IOException {
        String csv = new ClassPathResource("ai/items.csv").getContentAsString(StandardCharsets.UTF_8);
        csv.lines().filter(l -> !l.isBlank() && !l.startsWith("#")).forEach(line -> {
            String[] f = line.split("\\|");
            Map<String, String> names = Map.of("en", f[3], "vi", f[4], "ko", f[5]);
            names.values().forEach(n -> byName.putIfAbsent(n.toLowerCase(), names));
        });
    }

    /** Null when the giver wrote a title of their own. */
    public Map<String, String> of(String title) {
        return title == null ? null : byName.get(title.strip().toLowerCase());
    }
}
