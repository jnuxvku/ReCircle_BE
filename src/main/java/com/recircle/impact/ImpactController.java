package com.recircle.impact;

import com.recircle.common.Numbers;
import com.recircle.pickup.Pickup;
import com.recircle.pickup.PickupRepository;
import com.recircle.user.AppUser;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ImpactController {
    static final int POINTS_PER_ITEM = 12;
    static final int WEEKS = 6;

    /**
     * Only weights confirmed at the scrap dealer count. {@code confirmed} is false while some pickups
     * still wait for the scale; {@code confirmedCo2} is the part that came from real drop-offs.
     * {@code weekly} ends with the current week; weeks start on Monday.
     */
    record Impact(double co2, int items, double kg, int points, boolean confirmed, double confirmedCo2,
            List<Double> weekly, Map<String, Double> byMaterial) {}

    private final PickupRepository pickups;
    private final Clock clock;

    ImpactController(PickupRepository pickups, Clock clock) {
        this.pickups = pickups;
        this.clock = clock;
    }

    @GetMapping("/impact")
    @Transactional(readOnly = true)
    Impact get(AppUser caller) {
        List<Pickup> completed = pickups.findCompletedInvolving(caller.getId());
        List<Pickup> recycled = completed.stream().filter(p -> p.getRecycledAt() != null).toList();
        double co2 = recycled.stream().mapToDouble(Pickup::getFinalCo2).sum();
        double kg = recycled.stream().mapToDouble(Pickup::getFinalKg).sum();

        double[] weeks = new double[WEEKS];
        LocalDate thisWeek = weekOf(LocalDate.now(clock));
        for (Pickup p : recycled) {
            long ago = ChronoUnit.WEEKS.between(weekOf(LocalDate.ofInstant(p.getRecycledAt(), clock.getZone())), thisWeek);
            if (ago >= 0 && ago < WEEKS) weeks[WEEKS - 1 - (int) ago] += p.getFinalKg();
        }
        List<Double> weekly = Arrays.stream(weeks).mapToObj(Numbers::round1).toList();
        Map<String, Double> byMaterial = new LinkedHashMap<>();
        for (String m : List.of("cardboard", "pet", "paper", "alu")) {
            double own = recycled.stream().filter(p -> p.getPost().getMaterial().json().equals(m)).mapToDouble(Pickup::getFinalKg).sum();
            byMaterial.put(m, Numbers.round1(own));
        }
        return new Impact(
                Numbers.round1(co2), recycled.size(), Numbers.round1(kg),
                POINTS_PER_ITEM * recycled.size(),
                !recycled.isEmpty() && recycled.size() == completed.size(), Numbers.round1(co2), weekly, byMaterial);
    }

    private static LocalDate weekOf(LocalDate day) {
        return day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }
}
