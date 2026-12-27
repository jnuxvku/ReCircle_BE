package com.recircle.classify;

import com.recircle.classify.Classification.Guess;
import com.recircle.post.Category;
import com.recircle.post.Material;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.springframework.core.io.ClassPathResource;

/** ai/items.csv: turns the model's class scores into items, with Da Nang categories and names in three languages. */
final class ItemTable {
    private record Item(Category cat, Material material, double kg, Map<String, String> names, int[] classes) {}

    private final List<Item> items = new ArrayList<>();

    ItemTable(int classCount) throws IOException {
        Set<Integer> seen = new HashSet<>();
        String csv = new ClassPathResource("ai/items.csv").getContentAsString(StandardCharsets.UTF_8);
        for (String line : csv.lines().filter(l -> !l.isBlank() && !l.startsWith("#")).toList()) {
            String[] f = line.split("\\|");
            int[] classes = Stream.of(f[6].trim().split(" ")).mapToInt(Integer::parseInt).toArray();
            for (int c : classes) {
                if (c < 0 || c >= classCount || !seen.add(c)) throw new IllegalStateException("items.csv: class " + c + " is unknown or listed twice");
            }
            items.add(new Item(Category.valueOf(f[0].toUpperCase()), Material.valueOf(f[1].toUpperCase()), Double.parseDouble(f[2]),
                    Map.of("en", f[3], "vi", f[4], "ko", f[5]), classes));
        }
        if (seen.size() != classCount) throw new IllegalStateException("items.csv covers " + seen.size() + " of " + classCount + " classes");
    }

    /** Every item with the summed probability (0-100) of its classes, most likely first. */
    List<Guess> rank(double[] probabilities) {
        record Scored(Item item, double p) {}
        return items.stream().map(i -> {
            double p = 0;
            for (int c : i.classes) p += probabilities[c];
            return new Scored(i, p);
        }).sorted(Comparator.comparingDouble(Scored::p).reversed())
                .map(s -> new Guess(s.item.cat, s.item.material, s.item.kg, (int) Math.round(s.p * 100), s.item.names)).toList();
    }
}
