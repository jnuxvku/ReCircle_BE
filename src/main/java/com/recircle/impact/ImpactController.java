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
     * Every completed pickup counts at once with its estimated weight, and with the scale's weight once
     * the load was weighed. {@code confirmed} is true when all of it was weighed; {@code confirmedCo2} is
     * the weighed part. {@code weekly} ends with the current week; weeks start on Monday.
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
        List<Pickup> weighed = completed.stream().filter(p -> Boolean.TRUE.equals(p.getMeasured())).toList();

        double[] weeks = new double[WEEKS];
        LocalDate thisWeek = weekOf(LocalDate.now(clock));
        for (Pickup p : completed) {
            long ago = ChronoUnit.WEEKS.between(weekOf(LocalDate.ofInstant(p.getCompletedAt(), clock.getZone())), thisWeek);
            if (ago >= 0 && ago < WEEKS) weeks[WEEKS - 1 - (int) ago] += p.bestKg();
        }
        List<Double> weekly = Arrays.stream(weeks).mapToObj(Numbers::roundKg).toList();
        Map<String, Double> byMaterial = new LinkedHashMap<>();
        for (String m : List.of("cardboard", "pet", "paper", "alu")) {
            double own = completed.stream().filter(p -> p.getPost().getMaterial().json().equals(m)).mapToDouble(Pickup::bestKg).sum();
            byMaterial.put(m, Numbers.roundKg(own));
        }
        return new Impact(
                Numbers.roundKg(completed.stream().mapToDouble(Pickup::bestCo2).sum()), completed.size(),
                Numbers.roundKg(completed.stream().mapToDouble(Pickup::bestKg).sum()),
                POINTS_PER_ITEM * completed.size(),
                !completed.isEmpty() && weighed.size() == completed.size(),
                Numbers.roundKg(weighed.stream().mapToDouble(Pickup::bestCo2).sum()), weekly, byMaterial);
    }

    private static LocalDate weekOf(LocalDate day) {
        return day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }
}
