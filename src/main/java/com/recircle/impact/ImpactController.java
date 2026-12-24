package com.recircle.impact;

import com.recircle.common.Numbers;
import com.recircle.pickup.Pickup;
import com.recircle.pickup.PickupRepository;
import com.recircle.user.AppUser;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ImpactController {
    static final int POINTS_PER_ITEM = 12;

    // SAMPLE history of the two demo accounts, the same numbers as the Figma screen
    private static final double BASE_CO2 = 18.4;
    private static final double BASE_KG = 41.2;
    private static final int BASE_ITEMS = 32;
    private static final int BASE_POINTS = 360;
    private static final List<Double> BASE_WEEKLY = List.of(3.1, 5.4, 4.3, 7.6, 6.2, 8.4);
    private static final Map<String, Double> BASE_MATERIAL = Map.of("cardboard", 18.4, "pet", 12.1, "paper", 7.3, "alu", 3.4);

    /**
     * Only weights confirmed at the scrap dealer count. {@code confirmed} is false while some pickups
     * still wait for the scale; {@code confirmedCo2} is the part that came from real drop-offs.
     */
    record Impact(double co2, int items, double kg, int points, boolean confirmed, double confirmedCo2,
            List<Double> weekly, Map<String, Double> byMaterial) {}

    private final PickupRepository pickups;

    ImpactController(PickupRepository pickups) {
        this.pickups = pickups;
    }

    @GetMapping("/impact")
    @Transactional(readOnly = true)
    Impact get(AppUser caller) {
        List<Pickup> completed = pickups.findCompletedInvolving(caller.getId());
        List<Pickup> recycled = completed.stream().filter(p -> p.getRecycledAt() != null).toList();
        double co2 = recycled.stream().mapToDouble(Pickup::getFinalCo2).sum();
        double kg = recycled.stream().mapToDouble(Pickup::getFinalKg).sum();

        List<Double> weekly = new ArrayList<>(BASE_WEEKLY);
        weekly.set(weekly.size() - 1, Numbers.round1(weekly.getLast() + kg));
        Map<String, Double> byMaterial = new LinkedHashMap<>();
        for (String m : List.of("cardboard", "pet", "paper", "alu")) {
            double own = recycled.stream().filter(p -> p.getPost().getMaterial().json().equals(m)).mapToDouble(Pickup::getFinalKg).sum();
            byMaterial.put(m, Numbers.round1(BASE_MATERIAL.get(m) + own));
        }
        return new Impact(
                Numbers.round1(BASE_CO2 + co2), BASE_ITEMS + recycled.size(), Numbers.round1(BASE_KG + kg),
                BASE_POINTS + POINTS_PER_ITEM * recycled.size(),
                !recycled.isEmpty() && recycled.size() == completed.size(), Numbers.round1(co2), weekly, byMaterial);
    }
}
