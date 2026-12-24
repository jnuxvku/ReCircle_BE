package com.recircle.guide;

import com.recircle.post.Category;
import com.recircle.post.Material;
import java.io.IOException;
import java.io.InputStream;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.json.JsonMapper;

/** Sorting guide. guide-items.json is SAMPLE data until the Data team's rule table replaces it. */
@RestController
class GuideController {
    record Source(String id, Category cat, Material material, boolean common, Map<String, String> name, Map<String, String> tip) {}

    record Item(String id, Category cat, Material material, String name, String tip) {}

    private final List<Source> items;

    GuideController(JsonMapper json) throws IOException {
        try (InputStream in = new ClassPathResource("guide-items.json").getInputStream()) {
            items = Arrays.asList(json.readValue(in, Source[].class));
        }
    }

    /** Without a query, only the common items. Any language matches; accents are optional ("vo dua"). */
    @GetMapping("/guide/items")
    List<Item> search(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "en") String lang) {
        String needle = plain(q.strip());
        return items.stream()
                .filter(s -> needle.isEmpty() ? s.common()
                        : s.name().values().stream().anyMatch(n -> plain(n).contains(needle)))
                .map(s -> new Item(s.id(), s.cat(), s.material(), text(s.name(), lang), text(s.tip(), lang)))
                .toList();
    }

    private static String text(Map<String, String> byLang, String lang) {
        return byLang.getOrDefault(lang, byLang.get("en"));
    }

    private static String plain(String s) {
        String bare = Normalizer.normalize(s.toLowerCase(), Normalizer.Form.NFD).replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return Normalizer.normalize(bare.replace('đ', 'd'), Normalizer.Form.NFC);
    }
}
